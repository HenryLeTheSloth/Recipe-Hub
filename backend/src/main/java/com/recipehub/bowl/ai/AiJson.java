package com.recipehub.bowl.ai;

import com.recipehub.bowl.ai.AiReviewResult.SuggestionAction;
import java.math.BigDecimal;
import java.util.List;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** Bóc JSON khỏi câu trả lời của model (fence ```json, chữ thừa trước/sau) rồi parse + kiểm tra. */
public final class AiJson {

    private static final JsonMapper MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES) // thiếu "score" là lỗi, không phải 0
            .build();

    private AiJson() {
    }

    public static AiReviewResult parse(String text) {
        if (text == null) throw new AiFormatException("Câu trả lời rỗng");
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end < start) throw new AiFormatException("Không có đối tượng JSON");
        AiReviewResult r;
        try {
            r = MAPPER.readValue(text.substring(start, end + 1), AiReviewResult.class);
        } catch (JacksonException e) {
            throw new AiFormatException("JSON không hợp lệ: " + e.getOriginalMessage(), e);
        }
        r = new AiReviewResult(r.score(), r.summary(), orEmpty(r.issues()), orEmpty(r.suggestions()),
                orEmpty(r.dishIdeas()));
        validate(r);
        return r;
    }

    private static void validate(AiReviewResult r) {
        require(r.score() >= 0 && r.score() <= 100, "score ngoài 0–100");
        require(!blank(r.summary()), "thiếu summary");
        for (var i : r.issues()) require(i != null && i.type() != null && !blank(i.message()), "issue không hợp lệ");
        for (var d : r.dishIdeas()) require(d != null && !blank(d.name()), "dishIdea không hợp lệ");
        for (var s : r.suggestions()) {
            require(s != null && s.action() != null && !blank(s.ingredient()), "suggestion thiếu action/ingredient");
            if (s.action() != SuggestionAction.REMOVE) {
                require(s.unit() != null && s.quantity() != null && s.quantity().compareTo(BigDecimal.ZERO) > 0,
                        s.action() + " thiếu quantity > 0 hoặc unit");
            }
        }
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AiFormatException(message);
    }
}
