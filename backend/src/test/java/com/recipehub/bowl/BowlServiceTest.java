package com.recipehub.bowl;

import com.recipehub.bowl.dto.BowlItemRequest;
import com.recipehub.bowl.dto.BowlRequest;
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
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BowlServiceTest {

    @Mock BowlRepository bowls;
    @Mock AiReviewRepository reviews;
    @Mock IngredientRepository ingredients;
    @Mock UserRepository users;
    BowlService service;

    final User owner = new User("o@x.com", "owner", "HASH", "Owner");
    final AppUserDetails actor = new AppUserDetails(7L, "o@x.com", "HASH", true, false, Set.of("AI_BOWL_USE"));
    final Bowl bowl = new Bowl(owner, "Bát sáng");
    final Ingredient tomato = ingredient(3L, "Cà chua", IngredientStatus.APPROVED);

    static Ingredient ingredient(long id, String name, IngredientStatus status) {
        Ingredient i = new Ingredient(name, "slug-" + id, IngredientGroup.VEGETABLE, "🍅", status, null);
        ReflectionTestUtils.setField(i, "id", id);
        return i;
    }

    static BowlRequest request(Long... ingredientIds) {
        return new BowlRequest("Bát sáng", java.util.Arrays.stream(ingredientIds)
                .map(id -> new BowlItemRequest(id, new BigDecimal("200"), Unit.G)).toList());
    }

    @BeforeEach
    void setUp() {
        service = new BowlService(bowls, reviews, ingredients, users, null);
        ReflectionTestUtils.setField(owner, "id", 7L);
        ReflectionTestUtils.setField(bowl, "id", 1L);
    }

    @Test
    void othersBowlIsNotFound() {
        when(bowls.findByIdAndUser_Id(1L, 7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get(actor, 1L))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.NOT_FOUND));
    }

    @Test
    void duplicateIngredientRejected() {
        when(bowls.findByIdAndUser_Id(1L, 7L)).thenReturn(Optional.of(bowl));
        assertThatThrownBy(() -> service.update(actor, 1L, request(3L, 3L))).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.code()).isEqualTo(ErrorCode.DUPLICATE_INGREDIENT));
    }

    @Test
    void pendingIngredientRejected() {
        when(bowls.findByIdAndUser_Id(1L, 7L)).thenReturn(Optional.of(bowl));
        when(ingredients.findAllById(List.of(3L, 4L)))
                .thenReturn(List.of(tomato, ingredient(4L, "Nấm lạ", IngredientStatus.PENDING)));
        assertThatThrownBy(() -> service.update(actor, 1L, request(3L, 4L))).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.code()).isEqualTo(ErrorCode.VALIDATION_ERROR));
        assertThat(bowl.getItems()).isEmpty();
    }

    @Test
    void emptyBowlCanBeSaved() {
        bowl.addItem(tomato, BigDecimal.ONE, Unit.G);
        when(bowls.findByIdAndUser_Id(1L, 7L)).thenReturn(Optional.of(bowl));
        when(ingredients.findAllById(List.of())).thenReturn(List.of());
        when(bowls.saveAndFlush(any())).then(returnsFirstArg());
        var view = service.update(actor, 1L, new BowlRequest("  Bát rỗng ", List.of()));
        assertThat(view.items()).isEmpty();
        assertThat(view.name()).isEqualTo("Bát rỗng");
    }

    @Test
    void updateReplacesItemsInOrder() {
        when(bowls.findByIdAndUser_Id(1L, 7L)).thenReturn(Optional.of(bowl));
        Ingredient egg = ingredient(5L, "Trứng gà", IngredientStatus.APPROVED);
        when(ingredients.findAllById(List.of(5L, 3L))).thenReturn(List.of(tomato, egg));
        when(bowls.saveAndFlush(any())).then(returnsFirstArg());
        var view = service.update(actor, 1L, request(5L, 3L));
        assertThat(view.items()).extracting(com.recipehub.bowl.dto.BowlView.BowlLine::name).containsExactly("Trứng gà", "Cà chua");
    }
}
