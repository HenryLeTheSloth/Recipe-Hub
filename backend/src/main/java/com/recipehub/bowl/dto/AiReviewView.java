package com.recipehub.bowl.dto;

import com.recipehub.bowl.AiReviewStatus;
import com.recipehub.bowl.ai.AiReviewResult.DishIdea;
import com.recipehub.bowl.ai.AiReviewResult.Issue;
import java.time.Instant;
import java.util.List;

public record AiReviewView(Long id, AiReviewStatus status, Integer score, String summary, List<Issue> issues,
                           List<SuggestionView> suggestions, List<DishIdea> dishIdeas, String model,
                           Instant createdAt) {
}
