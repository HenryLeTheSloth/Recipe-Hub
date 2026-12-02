package com.recipehub.bowl;

import com.recipehub.bowl.ai.AiCallResult;
import com.recipehub.bowl.ai.AiFormatException;
import com.recipehub.bowl.ai.AiReviewResult;
import com.recipehub.bowl.ai.AiReviewResult.Suggestion;
import com.recipehub.bowl.ai.AiReviewResult.SuggestionAction;
import com.recipehub.bowl.ai.BowlPromptLine;
import com.recipehub.bowl.ai.BowlReviewer;
import com.recipehub.catalog.Ingredient;
import com.recipehub.catalog.IngredientGroup;
import com.recipehub.catalog.IngredientRepository;
import com.recipehub.catalog.IngredientStatus;
import com.recipehub.catalog.Unit;
import com.recipehub.common.ApiException;
import com.recipehub.common.ErrorCode;
import com.recipehub.user.AppUserDetails;
import com.recipehub.user.User;
import com.recipehub.user.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BowlReviewServiceTest {

    static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    static final Clock CLOCK = Clock.fixed(OffsetDateTime.parse("2026-11-25T10:00+07:00").toInstant(), VN);

    @Mock BowlService bowlService;
    @Mock BowlRepository bowls;
    @Mock AiReviewRepository reviews;
    @Mock IngredientRepository ingredients;
    @Mock UserRepository users;
    @Mock BowlReviewer reviewer;

    final AppUserDetails actor = new AppUserDetails(7L, "o@x.com", "HASH", true, false, Set.of("AI_BOWL_USE"));
    final List<BowlPromptLine> lines = List.of(new BowlPromptLine("Cà chua", new BigDecimal("200"), Unit.G));
    final User owner = new User("o@x.com", "owner", "HASH", "Owner");
    final Bowl bowl = new Bowl(owner, "Bát");

    BowlReviewService service(String apiKey, Duration timeout) {
        return new BowlReviewService(bowlService, bowls, reviews, ingredients, users, reviewer, CLOCK, apiKey, 20, timeout);
    }

    BowlReviewService service() {
        return service("sk-test", Duration.ofSeconds(5));
    }

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(owner, "id", 7L);
        ReflectionTestUtils.setField(bowl, "id", 1L);
    }

    void ready() {
        when(bowlService.promptLines(7L, 1L)).thenReturn(lines);
        when(reviews.countByUser_IdAndCreatedAtGreaterThanEqual(eq(7L), any())).thenReturn(0L);
        when(bowls.getReferenceById(1L)).thenReturn(bowl);
        when(users.getReferenceById(7L)).thenReturn(owner);
    }

    static AiReviewResult result(Suggestion... suggestions) {
        return new AiReviewResult(70, "Ổn", List.of(), List.of(suggestions), List.of());
    }

    @Test
    void emptyBowlRejected() {
        when(bowlService.promptLines(7L, 1L)).thenReturn(List.of());
        assertThatThrownBy(() -> service().review(actor, 1L))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.BOWL_EMPTY));
        verifyNoInteractions(reviewer);
    }

    @Test
    void notConfiguredIs503WithoutSaving() {
        when(bowlService.promptLines(7L, 1L)).thenReturn(lines);
        for (String key : new String[] {"not-set", "", "  "}) {
            assertThatThrownBy(() -> service(key, Duration.ofSeconds(5)).review(actor, 1L))
                    .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.AI_NOT_CONFIGURED));
        }
        verify(reviews, never()).save(any());
        verifyNoInteractions(reviewer);
    }

    @Test
    void quotaExceededSkipsAi() {
        when(bowlService.promptLines(7L, 1L)).thenReturn(lines);
        when(reviews.countByUser_IdAndCreatedAtGreaterThanEqual(eq(7L), any())).thenReturn(20L);
        assertThatThrownBy(() -> service().review(actor, 1L)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.code()).isEqualTo(ErrorCode.AI_QUOTA_EXCEEDED));
        verifyNoInteractions(reviewer);
        verify(reviews, never()).save(any());
    }

    @Test
    void quotaCountsFromVietnamMidnight() {
        when(reviews.countByUser_IdAndCreatedAtGreaterThanEqual(eq(7L), any())).thenReturn(3L);
        assertThat(service().quota(actor)).isEqualTo(new com.recipehub.bowl.dto.AiQuota(3, 20));
        verify(reviews).countByUser_IdAndCreatedAtGreaterThanEqual(7L, Instant.parse("2026-11-24T17:00:00Z"));
    }

    @Test
    void successIsSavedWithMappedIngredientIds() {
        ready();
        Ingredient tomato = new Ingredient("Cà chua", "ca-chua", IngredientGroup.VEGETABLE, "🍅", IngredientStatus.APPROVED, null);
        ReflectionTestUtils.setField(tomato, "id", 3L);
        var r = result(new Suggestion(SuggestionAction.ADJUST, "ca chua", new BigDecimal("150"), Unit.G, "Bớt chua"),
                new Suggestion(SuggestionAction.ADD, "Nấm truffle", new BigDecimal("5"), Unit.G, "Sang"));
        when(reviewer.review(lines)).thenReturn(new AiCallResult(r, "gpt-oss-120b", 100, 50));
        when(reviews.save(any())).then(returnsFirstArg());
        when(ingredients.findAllBySlugInAndStatus(Set.of("ca-chua", "nam-truffle"), IngredientStatus.APPROVED))
                .thenReturn(List.of(tomato));

        var view = service().review(actor, 1L);

        assertThat(view.status()).isEqualTo(AiReviewStatus.SUCCESS);
        assertThat(view.score()).isEqualTo(70);
        assertThat(view.suggestions()).extracting(s -> s.ingredientId()).containsExactly(3L, null);
        assertThat(view.suggestions().getFirst().emoji()).isEqualTo("🍅");
        var saved = ArgumentCaptor.forClass(AiReview.class);
        verify(reviews).save(saved.capture());
        assertThat(saved.getValue().getResult()).isEqualTo(r);
        assertThat(saved.getValue().getPromptTokens()).isEqualTo(100);
    }

    @Test
    void formatFailureSavesFailedAndThrows502() {
        ready();
        when(reviewer.review(lines)).thenThrow(new AiFormatException("oops"));
        assertThatThrownBy(() -> service().review(actor, 1L)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.code()).isEqualTo(ErrorCode.AI_UNAVAILABLE));
        var saved = ArgumentCaptor.forClass(AiReview.class);
        verify(reviews).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(AiReviewStatus.FAILED);
    }

    @Test
    void providerErrorSavesFailedAndThrows502() {
        ready();
        when(reviewer.review(lines)).thenThrow(new IllegalStateException("429 Too Many Requests"));
        assertThatThrownBy(() -> service().review(actor, 1L)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.code()).isEqualTo(ErrorCode.AI_UNAVAILABLE));
        verify(reviews).save(any());
    }

    @Test
    void timeoutSavesFailedAndThrows502() {
        ready();
        when(reviewer.review(lines)).then(inv -> {
            Thread.sleep(2_000);
            return null;
        });
        long start = System.nanoTime();
        assertThatThrownBy(() -> service("sk-test", Duration.ofMillis(100)).review(actor, 1L))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.AI_UNAVAILABLE));
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(1));
        var saved = ArgumentCaptor.forClass(AiReview.class);
        verify(reviews).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(AiReviewStatus.FAILED);
    }

    @Test
    void parallelReviewBySameUserIsRejectedSoQuotaCannotBeBypassed() throws Exception {
        ready();
        var inCall = new java.util.concurrent.CountDownLatch(1);
        var release = new java.util.concurrent.CountDownLatch(1);
        when(reviewer.review(lines)).then(inv -> {
            inCall.countDown();
            release.await();
            return new AiCallResult(result(), "m", 1, 1);
        });
        when(reviews.save(any())).then(returnsFirstArg());
        var svc = service();
        var first = java.util.concurrent.CompletableFuture.supplyAsync(() -> svc.review(actor, 1L));
        inCall.await();

        assertThatThrownBy(() -> svc.review(actor, 1L)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.code()).isEqualTo(ErrorCode.AI_BUSY));

        release.countDown();
        assertThat(first.get().status()).isEqualTo(AiReviewStatus.SUCCESS);
        assertThat(svc.review(actor, 1L).status()).isEqualTo(AiReviewStatus.SUCCESS); // khóa đã nhả
    }

    @Test
    void othersBowlIsNotFound() {
        when(bowlService.promptLines(7L, 1L)).thenThrow(new ApiException(ErrorCode.NOT_FOUND, "x"));
        when(bowlService.requireOwned(7L, 1L)).thenThrow(new ApiException(ErrorCode.NOT_FOUND, "x"));
        assertThatThrownBy(() -> service().review(actor, 1L))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.NOT_FOUND));
        assertThatThrownBy(() -> service().history(actor, 1L))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.NOT_FOUND));
        verifyNoInteractions(reviewer);
        verify(reviews, never()).findTop20ByBowl_IdOrderByCreatedAtDescIdDesc(anyLong());
        verify(ingredients, never()).findAllBySlugInAndStatus(anyCollection(), any());
    }
}
