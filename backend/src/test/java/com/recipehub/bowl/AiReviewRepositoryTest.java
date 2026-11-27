package com.recipehub.bowl;

import com.recipehub.TestcontainersConfiguration;
import com.recipehub.bowl.ai.AiReviewResult;
import com.recipehub.bowl.ai.AiReviewResult.DishIdea;
import com.recipehub.bowl.ai.AiReviewResult.Issue;
import com.recipehub.bowl.ai.AiReviewResult.IssueType;
import com.recipehub.bowl.ai.AiReviewResult.Suggestion;
import com.recipehub.bowl.ai.AiReviewResult.SuggestionAction;
import com.recipehub.catalog.Unit;
import com.recipehub.user.User;
import com.recipehub.user.UserRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class AiReviewRepositoryTest {

    @Autowired AiReviewRepository reviews;
    @Autowired BowlRepository bowls;
    @Autowired UserRepository users;
    @Autowired EntityManager em;

    Bowl bowl(User u) {
        return bowls.save(new Bowl(u, "Bát"));
    }

    User user(String n) {
        return users.save(new User(n + "@x.com", n, "{noop}x", n));
    }

    @Test
    void jsonbRoundTrips() {
        User u = user("j1");
        var result = new AiReviewResult(80, "Ngon", List.of(new Issue(IssueType.MISSING, "Thiếu muối")),
                List.of(new Suggestion(SuggestionAction.ADD, "Muối", new BigDecimal("2"), Unit.G, "Đậm"),
                        new Suggestion(SuggestionAction.REMOVE, "Đường", null, null, "Ngọt")),
                List.of(new DishIdea("Canh cà", "Nấu canh")));
        Long id = reviews.saveAndFlush(AiReview.success(bowl(u), u, result, "m", 1, 2)).getId();
        em.clear();
        assertThat(reviews.findById(id).orElseThrow().getResult()).isEqualTo(result);
    }

    @Test
    void countSinceExcludesYesterday() {
        User u = user("q1");
        Bowl b = bowl(u);
        Long yesterday = reviews.save(AiReview.failed(b, u)).getId();
        Long today = reviews.saveAndFlush(AiReview.failed(b, u)).getId();
        setCreatedAt(yesterday, "2026-11-24T23:59:00+07:00");
        setCreatedAt(today, "2026-11-25T00:01:00+07:00");
        Instant midnight = OffsetDateTime.parse("2026-11-25T00:00:00+07:00").toInstant();
        assertThat(reviews.countByUser_IdAndCreatedAtGreaterThanEqual(u.getId(), midnight)).isEqualTo(1);
    }

    @Test
    void lastScoreIsLatestSuccess() {
        User u = user("s1");
        Bowl b = bowl(u);
        var older = reviews.save(AiReview.success(b, u, new AiReviewResult(40, "x", List.of(), List.of(), List.of()), "m", null, null));
        var newer = reviews.save(AiReview.success(b, u, new AiReviewResult(90, "y", List.of(), List.of(), List.of()), "m", null, null));
        var failed = reviews.saveAndFlush(AiReview.failed(b, u));
        setCreatedAt(older.getId(), "2026-11-25T08:00:00+07:00");
        setCreatedAt(newer.getId(), "2026-11-25T09:00:00+07:00");
        setCreatedAt(failed.getId(), "2026-11-25T10:00:00+07:00");
        assertThat(reviews.lastScores(List.of(b.getId()))).singleElement()
                .satisfies(row -> assertThat(row).containsExactly(b.getId(), 90));
    }

    void setCreatedAt(Long id, String at) {
        em.createNativeQuery("update ai_reviews set created_at = ?1 where id = ?2")
                .setParameter(1, OffsetDateTime.parse(at)).setParameter(2, id).executeUpdate();
        em.clear();
    }
}
