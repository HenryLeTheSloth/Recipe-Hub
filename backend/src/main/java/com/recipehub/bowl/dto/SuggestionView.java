package com.recipehub.bowl.dto;

import com.recipehub.bowl.ai.AiReviewResult.SuggestionAction;
import com.recipehub.catalog.Unit;
import java.math.BigDecimal;

/** ingredientId null = không có trong danh mục → frontend tắt nút "Áp dụng". */
public record SuggestionView(SuggestionAction action, String ingredient, Long ingredientId, String emoji,
                             BigDecimal quantity, Unit unit, String reason) {
}
