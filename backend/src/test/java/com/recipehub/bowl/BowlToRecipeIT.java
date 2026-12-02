package com.recipehub.bowl;

import com.recipehub.TestcontainersConfiguration;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {"app.admin.email=root@test.local", "app.admin.password=RootPass123"})
@Import(TestcontainersConfiguration.class)
class BowlToRecipeIT {

    @Autowired BowlService service;
    @Autowired BowlRepository bowls;
    @Autowired IngredientRepository ingredients;
    @Autowired UserRepository users;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean MailService mail;

    String x;
    User owner;
    AppUserDetails actor;
    Ingredient egg;
    Ingredient tomato;

    @BeforeEach
    void data() {
        x = UUID.randomUUID().toString().substring(0, 8);
        owner = users.save(new User("bt" + x + "@x.com", "bt" + x, "{noop}x", "Cook"));
        actor = new AppUserDetails(owner.getId(), owner.getEmail(), "x", true, false, Set.of("AI_BOWL_USE", "RECIPE_WRITE"));
        egg = ingredients.save(new Ingredient("Trứng gà " + x, "trung-ga-" + x, IngredientGroup.EGG_DAIRY, "🥚",
                IngredientStatus.APPROVED, null));
        tomato = ingredients.save(new Ingredient("Cà chua " + x, "ca-chua-bt-" + x, IngredientGroup.VEGETABLE, "🍅",
                IngredientStatus.APPROVED, null));
    }

    Bowl bowl(String name, boolean filled) {
        Bowl b = new Bowl(owner, name);
        if (filled) {
            b.addItem(egg, new BigDecimal("3"), Unit.PIECE);
            b.addItem(tomato, new BigDecimal("200"), Unit.G);
        }
        return bowls.save(b);
    }

    @Test
    void createsDraftWithBowlIngredients() {
        var ref = service.toRecipe(actor, bowl("Trứng sốt cà", true).getId());

        assertThat(jdbc.queryForMap("select title, status, author_id, servings from recipes where id = ?", ref.id()))
                .containsEntry("title", "Trứng sốt cà").containsEntry("status", "DRAFT")
                .containsEntry("author_id", owner.getId()).containsEntry("servings", 2);
        assertThat(jdbc.queryForList("""
                select ingredient_id, quantity, unit from recipe_ingredients where recipe_id = ? order by position""",
                ref.id())).extracting(r -> r.get("ingredient_id"), r -> ((BigDecimal) r.get("quantity")).stripTrailingZeros(),
                r -> r.get("unit"))
                .containsExactly(org.assertj.core.groups.Tuple.tuple(egg.getId(), new BigDecimal("3"), "PIECE"),
                        org.assertj.core.groups.Tuple.tuple(tomato.getId(), new BigDecimal("2E+2"), "G"));
        assertThat(ref.slug()).startsWith("trung-sot-ca");
    }

    @Test
    void shortBowlNameIsPrefixed() {
        var ref = service.toRecipe(actor, bowl("Bé", true).getId());
        assertThat(jdbc.queryForObject("select title from recipes where id = ?", String.class, ref.id()))
                .isEqualTo("Món từ Bé");
    }

    @Test
    void emptyBowlRejected() {
        Long id = bowl("Rỗng", false).getId();
        assertThatThrownBy(() -> service.toRecipe(actor, id)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.code()).isEqualTo(ErrorCode.BOWL_EMPTY));
    }

    @Test
    void othersBowlIsNotFound() {
        Long id = bowl("Của tôi", true).getId();
        var other = new AppUserDetails(owner.getId() + 100_000, "o@x.com", "x", true, false, Set.of("RECIPE_WRITE"));
        assertThatThrownBy(() -> service.toRecipe(other, id)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.code()).isEqualTo(ErrorCode.NOT_FOUND));
    }
}
