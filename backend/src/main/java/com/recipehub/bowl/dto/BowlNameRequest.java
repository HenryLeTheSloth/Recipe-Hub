package com.recipehub.bowl.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BowlNameRequest(@NotBlank @Size(max = 60) String name) {
}
