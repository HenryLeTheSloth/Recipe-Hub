package com.recipehub.bowl.ai;

import com.recipehub.catalog.Unit;
import java.math.BigDecimal;

public record BowlPromptLine(String name, BigDecimal quantity, Unit unit) {
}
