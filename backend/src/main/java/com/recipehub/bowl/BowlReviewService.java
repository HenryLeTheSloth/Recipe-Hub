package com.recipehub.bowl;

import com.recipehub.bowl.ai.AiCallResult;
import com.recipehub.bowl.ai.AiReviewResult;
import com.recipehub.bowl.ai.BowlPromptLine;
import com.recipehub.bowl.ai.BowlReviewer;
import com.recipehub.bowl.dto.AiQuota;
import com.recipehub.bowl.dto.AiReviewView;
import com.recipehub.bowl.dto.SuggestionView;
import com.recipehub.catalog.Ingredient;
import com.recipehub.catalog.IngredientRepository;
import com.recipehub.catalog.IngredientStatus;
import com.recipehub.common.ApiException;
import com.recipehub.common.ErrorCode;
import com.recipehub.common.Slugs;
import com.recipehub.user.AppUserDetails;
import com.recipehub.user.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** review() KHÔNG @Transactional: không giữ kết nối DB khi chờ AI, và bản ghi FAILED không bị rollback. */
@Service
public class BowlReviewService {

    private static final Logger log = LoggerFactory.getLogger(BowlReviewService.class);
    // Một executor sống suốt app: close() của executor tạo mỗi lần sẽ chờ lời gọi AI chạy xong, vô hiệu hóa timeout.
    private static final ExecutorService AI_CALLS = Executors.newVirtualThreadPerTaskExecutor();

    private final Set<Long> inFlight = ConcurrentHashMap.newKeySet();
    private final BowlService bowlService;
    private final BowlRepository bowls;
    private final AiReviewRepository reviews;
    private final IngredientRepository ingredients;
    private final UserRepository users;
    private final BowlReviewer reviewer;
    private final Clock clock;
    private final String apiKey;
    private final int dailyLimit;
    private final Duration timeout;

    public BowlReviewService(BowlService bowlService, BowlRepository bowls, AiReviewRepository reviews,
                             IngredientRepository ingredients, UserRepository users, BowlReviewer reviewer, Clock clock,
                             @Value("${spring.ai.openai.api-key:not-set}") String apiKey,
                             @Value("${app.ai.daily-limit:20}") int dailyLimit,
                             @Value("${app.ai.timeout:30s}") Duration timeout) {
        this.bowlService = bowlService;
        this.bowls = bowls;
        this.reviews = reviews;
        this.ingredients = ingredients;
        this.users = users;
        this.reviewer = reviewer;
        this.clock = clock;
        this.apiKey = apiKey;
        this.dailyLimit = dailyLimit;
        this.timeout = timeout;
    }

    public AiReviewView review(AppUserDetails actor, Long bowlId) {
        List<BowlPromptLine> lines = bowlService.promptLines(actor.id(), bowlId);
        if (lines.isEmpty()) throw new ApiException(ErrorCode.BOWL_EMPTY, "Bát chưa có nguyên liệu nào");
        if (apiKey == null || apiKey.isBlank() || apiKey.equals("not-set")) {
            throw new ApiException(ErrorCode.AI_NOT_CONFIGURED, "Tính năng AI chưa được cấu hình");
        }
        // Đếm rồi mới lưu nên phải chặn gọi song song, không thì bắn N request cùng lúc vượt hạn mức N lần.
        // ponytail: khóa trong bộ nhớ, chỉ đúng khi chạy 1 instance; nhiều instance thì khóa theo user ở DB.
        if (!inFlight.add(actor.id())) {
            throw new ApiException(ErrorCode.AI_BUSY, "AI đang nhận xét một bát của bạn, đợi xong rồi thử lại");
        }
        try {
            if (used(actor.id()) >= dailyLimit) {
                throw new ApiException(ErrorCode.AI_QUOTA_EXCEEDED, "Bạn đã dùng hết " + dailyLimit + " lượt AI hôm nay");
            }
            return callAndSave(actor, bowlId, lines);
        } finally {
            inFlight.remove(actor.id());
        }
    }

    private AiReviewView callAndSave(AppUserDetails actor, Long bowlId, List<BowlPromptLine> lines) {
        AiCallResult call;
        try {
            call = CompletableFuture.supplyAsync(() -> reviewer.review(lines), AI_CALLS)
                    .get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException | ExecutionException e) {
            log.warn("AI review failed for bowl {}", bowlId, e instanceof ExecutionException ? e.getCause() : e);
            reviews.save(AiReview.failed(bowls.getReferenceById(bowlId), users.getReferenceById(actor.id())));
            throw new ApiException(ErrorCode.AI_UNAVAILABLE, "AI đang bận hoặc trả lời không hợp lệ, thử lại sau");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(ErrorCode.AI_UNAVAILABLE, "Yêu cầu AI bị gián đoạn");
        }
        AiReview saved = reviews.save(AiReview.success(bowls.getReferenceById(bowlId),
                users.getReferenceById(actor.id()), call.result(), call.model(), call.promptTokens(),
                call.completionTokens()));
        return views(List.of(saved)).getFirst();
    }

    @Transactional(readOnly = true)
    public List<AiReviewView> history(AppUserDetails actor, Long bowlId) {
        bowlService.requireOwned(actor.id(), bowlId);
        return views(reviews.findTop20ByBowl_IdOrderByCreatedAtDescIdDesc(bowlId));
    }

    public AiQuota quota(AppUserDetails actor) {
        return new AiQuota((int) used(actor.id()), dailyLimit);
    }

    private long used(Long userId) {
        Instant since = LocalDate.now(clock).atStartOfDay(clock.getZone()).toInstant();
        return reviews.countByUser_IdAndCreatedAtGreaterThanEqual(userId, since);
    }

    /** Gắn ingredientId lúc đọc (một truy vấn cho cả danh sách) để kết quả cũ theo kịp các lần gộp nguyên liệu. */
    private List<AiReviewView> views(List<AiReview> list) {
        Map<String, Ingredient> bySlug = catalog(list.stream()
                .filter(r -> r.getResult() != null)
                .flatMap(r -> r.getResult().suggestions().stream())
                .map(s -> Slugs.slugify(s.ingredient()))
                .collect(Collectors.toSet()));
        return list.stream().map(r -> view(r, bySlug)).toList();
    }

    private Map<String, Ingredient> catalog(Collection<String> slugs) {
        if (slugs.isEmpty()) return Map.of();
        return ingredients.findAllBySlugInAndStatus(slugs, IngredientStatus.APPROVED).stream()
                .collect(Collectors.toMap(Ingredient::getSlug, Function.identity()));
    }

    private static AiReviewView view(AiReview r, Map<String, Ingredient> bySlug) {
        AiReviewResult res = r.getResult();
        if (res == null) {
            return new AiReviewView(r.getId(), r.getStatus(), null, null, List.of(), List.of(), List.of(), r.getModel(),
                    r.getCreatedAt());
        }
        List<SuggestionView> suggestions = res.suggestions().stream().map(s -> {
            Ingredient i = bySlug.get(Slugs.slugify(s.ingredient()));
            return new SuggestionView(s.action(), s.ingredient(), i == null ? null : i.getId(),
                    i == null ? null : i.getEmoji(), s.quantity(), s.unit(), s.reason());
        }).toList();
        return new AiReviewView(r.getId(), r.getStatus(), r.getScore(), r.getSummary(), res.issues(), suggestions,
                res.dishIdeas(), r.getModel(), r.getCreatedAt());
    }
}
