package com.recipehub.bowl.ai;

public record AiCallResult(AiReviewResult result, String model, Integer promptTokens, Integer completionTokens) {
}
