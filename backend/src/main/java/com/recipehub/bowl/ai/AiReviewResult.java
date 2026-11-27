package com.recipehub.bowl.ai;

import com.recipehub.catalog.Unit;
import java.math.BigDecimal;
import java.util.List;

/** Kết quả AI đã qua AiJson.parse; lưu nguyên vào cột JSONB ai_reviews.result. */
public record AiReviewResult(int score, String summary, List<Issue> issues, List<Suggestion> suggestions,
                             List<DishIdea> dishIdeas) {

    public enum IssueType { PROPORTION, CONFLICT, MISSING }

    public enum SuggestionAction { ADD, REMOVE, ADJUST }

    public record Issue(IssueType type, String message) {
    }

    public record Suggestion(SuggestionAction action, String ingredient, BigDecimal quantity, Unit unit,
                             String reason) {
    }

    public record DishIdea(String name, String description) {
    }
}
