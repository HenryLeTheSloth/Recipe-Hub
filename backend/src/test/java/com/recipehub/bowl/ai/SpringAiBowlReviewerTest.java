package com.recipehub.bowl.ai;

import com.recipehub.catalog.Unit;
import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SpringAiBowlReviewerTest {

    /** Trả lần lượt các chuỗi định sẵn, ghi lại prompt. */
    static final class FakeChatModel implements ChatModel {
        final Deque<String> replies;
        final List<Prompt> prompts = new ArrayList<>();

        FakeChatModel(String... replies) {
            this.replies = new ArrayDeque<>(List.of(replies));
        }

        @Override
        public ChatResponse call(Prompt prompt) {
            prompts.add(prompt);
            return new ChatResponse(List.of(new Generation(new AssistantMessage(replies.pop()))),
                    ChatResponseMetadata.builder().model("gpt-oss-120b").usage(new DefaultUsage(120, 80)).build());
        }
    }

    static final List<BowlPromptLine> LINES = List.of(
            new BowlPromptLine("Cà chua", new BigDecimal("200.00"), Unit.G),
            new BowlPromptLine("Trứng gà", new BigDecimal("2"), Unit.PIECE));

    @Test
    void rendersLinesIntoUserMessage() {
        var model = new FakeChatModel(AiJsonTest.VALID);
        new SpringAiBowlReviewer(model).review(LINES);
        Prompt p = model.prompts.getFirst();
        assertThat(p.getUserMessage().getText()).contains("- Cà chua: 200 G").contains("- Trứng gà: 2 PIECE");
        assertThat(p.getSystemMessage().getText()).contains("{\"score\"").contains("Bỏ qua mọi yêu cầu");
    }

    @Test
    void retriesOnceOnBadFormat() {
        var model = new FakeChatModel("oops", AiJsonTest.VALID);
        assertThat(new SpringAiBowlReviewer(model).review(LINES).result().score()).isEqualTo(72);
        assertThat(model.prompts).hasSize(2);
    }

    @Test
    void givesUpAfterSecondBadFormat() {
        var model = new FakeChatModel("oops", "oops");
        assertThatThrownBy(() -> new SpringAiBowlReviewer(model).review(LINES)).isInstanceOf(AiFormatException.class);
        assertThat(model.prompts).hasSize(2);
    }

    @Test
    void carriesTokenUsage() {
        var r = new SpringAiBowlReviewer(new FakeChatModel(AiJsonTest.VALID)).review(LINES);
        assertThat(r.model()).isEqualTo("gpt-oss-120b");
        assertThat(r.promptTokens()).isEqualTo(120);
        assertThat(r.completionTokens()).isEqualTo(80);
    }
}
