package com.recipehub.bowl;

import com.recipehub.common.ApiException;
import com.recipehub.common.ErrorCode;
import com.recipehub.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@WebMvcTest(AiReviewController.class)
@Import(SecurityConfig.class)
class AiReviewControllerTest {

    @Autowired MockMvcTester mvc;
    @MockitoBean BowlReviewService service;

    @Test
    @WithMockUser(authorities = "AI_BOWL_USE")
    void quotaErrorIs429() {
        when(service.review(any(), eq(1L))).thenThrow(new ApiException(ErrorCode.AI_QUOTA_EXCEEDED, "hết lượt"));
        assertThat(mvc.post().uri("/api/bowls/1/reviews").with(csrf()).exchange()).hasStatus(429)
                .bodyJson().extractingPath("$.code").isEqualTo("AI_QUOTA_EXCEEDED");
    }

    @Test
    @WithMockUser(authorities = "AI_BOWL_USE")
    void providerErrorIs502WithBody() {
        when(service.review(any(), eq(1L))).thenThrow(new ApiException(ErrorCode.AI_UNAVAILABLE, "bận"));
        assertThat(mvc.post().uri("/api/bowls/1/reviews").with(csrf()).exchange()).hasStatus(502)
                .bodyJson().extractingPath("$.code").isEqualTo("AI_UNAVAILABLE");
    }

    @Test
    @WithMockUser(authorities = "RECIPE_WRITE")
    void requiresAiBowlUse() {
        assertThat(mvc.post().uri("/api/bowls/1/reviews").with(csrf()).exchange()).hasStatus(403);
        assertThat(mvc.get().uri("/api/me/ai-quota").exchange()).hasStatus(403);
    }
}
