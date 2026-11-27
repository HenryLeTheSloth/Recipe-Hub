package com.recipehub.bowl;

import com.recipehub.TestcontainersConfiguration;
import com.recipehub.bowl.ai.AiFormatException;
import com.recipehub.bowl.ai.BowlReviewer;
import com.recipehub.catalog.Ingredient;
import com.recipehub.catalog.IngredientGroup;
import com.recipehub.catalog.IngredientRepository;
import com.recipehub.catalog.IngredientStatus;
import com.recipehub.catalog.Unit;
import com.recipehub.common.ApiException;
import com.recipehub.common.ErrorCode;
import com.recipehub.user.AppUserDetails;
import com.recipehub.user.MailService;
import com.recipehub.user.User;
import com.recipehub.user.UserRepository;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Không @Transactional: lượt FAILED phải được commit thật dù request lỗi. */
@SpringBootTest(properties = {"app.admin.email=root@test.local", "app.admin.password=RootPass123",
        "spring.ai.openai.api-key=sk-test"})
@Import(TestcontainersConfiguration.class)
class BowlReviewIT {

    @Autowired BowlReviewService service;
    @Autowired BowlRepository bowls;
    @Autowired IngredientRepository ingredients;
    @Autowired UserRepository users;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean BowlReviewer reviewer;
    @MockitoBean MailService mail;

    @Test
    void failedCallIsPersistedAndCountsTowardQuota() {
        String x = UUID.randomUUID().toString().substring(0, 8);
        User u = users.save(new User("br" + x + "@x.com", "br" + x, "{noop}x", "Cook"));
        Ingredient salt = ingredients.save(new Ingredient("Muối " + x, "muoi-br-" + x, IngredientGroup.SPICE, null,
                IngredientStatus.APPROVED, null));
        Bowl b = new Bowl(u, "Bát");
        b.addItem(salt, new BigDecimal("2"), Unit.G);
        bowls.save(b);
        when(reviewer.review(any())).thenThrow(new AiFormatException("bad"));
        var actor = new AppUserDetails(u.getId(), u.getEmail(), "x", true, false, Set.of("AI_BOWL_USE"));

        assertThatThrownBy(() -> service.review(actor, b.getId())).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.code()).isEqualTo(ErrorCode.AI_UNAVAILABLE));

        assertThat(jdbc.queryForObject("select status from ai_reviews where bowl_id = ?", String.class, b.getId()))
                .isEqualTo("FAILED");
        assertThat(service.quota(actor).used()).isEqualTo(1);
    }
}
