package com.recipehub.bowl.dto;

import com.recipehub.catalog.Unit;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** @Digits khớp numeric(10,2) như RecipeIngredientRequest. */
public record BowlItemRequest(
        @NotNull Long ingredientId,
        @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("100000") @Digits(integer = 6, fraction = 2)
        BigDecimal quantity,
        @NotNull Unit unit) {
}
