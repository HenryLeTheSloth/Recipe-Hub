package com.recipehub.bowl.dto;

import java.time.Instant;

public record BowlSummary(Long id, String name, int itemCount, Integer lastScore, Instant updatedAt) {
}
