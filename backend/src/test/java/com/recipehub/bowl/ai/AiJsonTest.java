package com.recipehub.bowl.ai;

import com.recipehub.bowl.ai.AiReviewResult.SuggestionAction;
import com.recipehub.catalog.Unit;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiJsonTest {

    static final String VALID = """
            {"score": 72, "summary": "Khá ổn.",
             "issues": [{"type": "MISSING", "message": "Thiếu gia vị"}],
             "suggestions": [{"action": "ADD", "ingredient": "Nước mắm", "quantity": 1, "unit": "TBSP", "reason": "Đậm đà"},
                             {"action": "REMOVE", "ingredient": "Đường", "reason": "Ngọt quá"}],
             "dishIdeas": [{"name": "Trứng sốt cà", "description": "Nhanh gọn"}]}""";

    @Test
    void parsesPlainJson() {
        var r = AiJson.parse(VALID);
        assertThat(r.score()).isEqualTo(72);
        assertThat(r.suggestions()).hasSize(2);
        assertThat(r.suggestions().getFirst().action()).isEqualTo(SuggestionAction.ADD);
        assertThat(r.suggestions().getFirst().unit()).isEqualTo(Unit.TBSP);
        assertThat(r.suggestions().get(1).quantity()).isNull();
    }

    @Test
    void stripsJsonFence() {
        assertThat(AiJson.parse("```json\n" + VALID + "\n```").score()).isEqualTo(72);
        assertThat(AiJson.parse("Đây là kết quả:\n```\n" + VALID + "\n```").score()).isEqualTo(72);
    }

    @Test
    void missingListsBecomeEmpty() {
        var r = AiJson.parse("{\"score\": 50, \"summary\": \"Tạm\"}");
        assertThat(r.issues()).isEmpty();
        assertThat(r.suggestions()).isEmpty();
        assertThat(r.dishIdeas()).isEmpty();
    }

    @Test
    void scoreOutOfRangeFails() {
        assertThatThrownBy(() -> AiJson.parse("{\"score\": 150, \"summary\": \"x\"}")).isInstanceOf(AiFormatException.class);
    }

    @Test
    void missingScoreOrSummaryFails() {
        assertThatThrownBy(() -> AiJson.parse("{\"summary\": \"x\"}")).isInstanceOf(AiFormatException.class);
        assertThatThrownBy(() -> AiJson.parse("{\"score\": 10, \"summary\": \" \"}")).isInstanceOf(AiFormatException.class);
    }

    @Test
    void adjustWithoutQuantityFails() {
        assertThatThrownBy(() -> AiJson.parse("""
                {"score": 10, "summary": "x", "suggestions": [{"action": "ADJUST", "ingredient": "Muối", "unit": "G"}]}"""))
                .isInstanceOf(AiFormatException.class);
        assertThatThrownBy(() -> AiJson.parse("""
                {"score": 10, "summary": "x", "suggestions": [{"action": "ADD", "ingredient": "Muối", "quantity": 0, "unit": "G"}]}"""))
                .isInstanceOf(AiFormatException.class);
    }

    @Test
    void removeWithoutIngredientFails() {
        assertThatThrownBy(() -> AiJson.parse("""
                {"score": 10, "summary": "x", "suggestions": [{"action": "REMOVE"}]}"""))
                .isInstanceOf(AiFormatException.class);
    }

    @Test
    void unknownUnitFails() {
        assertThatThrownBy(() -> AiJson.parse("""
                {"score": 10, "summary": "x", "suggestions": [{"action": "ADD", "ingredient": "Muối", "quantity": 1, "unit": "BOWL"}]}"""))
                .isInstanceOf(AiFormatException.class);
    }

    @Test
    void proseFails() {
        assertThatThrownBy(() -> AiJson.parse("Món này ngon!")).isInstanceOf(AiFormatException.class);
        assertThatThrownBy(() -> AiJson.parse("{không phải json}")).isInstanceOf(AiFormatException.class);
    }
}
