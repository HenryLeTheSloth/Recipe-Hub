package com.recipehub.bowl.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record BowlRequest(
        @NotBlank @Size(max = 60) String name,
        @NotNull @Size(max = 20, message = "Bát tối đa {max} nguyên liệu") List<@NotNull @Valid BowlItemRequest> items) {
}
