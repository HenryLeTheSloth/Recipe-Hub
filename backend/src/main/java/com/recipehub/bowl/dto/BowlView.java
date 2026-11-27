package com.recipehub.bowl.dto;

import com.recipehub.catalog.IngredientGroup;
import com.recipehub.catalog.Unit;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record BowlView(Long id, String name, List<BowlLine> items, Instant updatedAt) {

    public record BowlLine(Long ingredientId, String name, String emoji, IngredientGroup group, BigDecimal quantity,
                           Unit unit) {
    }
}
