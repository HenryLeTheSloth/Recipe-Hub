package com.recipehub.bowl.ai;

import java.util.List;

public interface BowlReviewer {

    /** Lỗi định dạng sau 1 lần thử lại → AiFormatException; lỗi nhà cung cấp → RuntimeException bất kỳ. */
    AiCallResult review(List<BowlPromptLine> lines);
}
