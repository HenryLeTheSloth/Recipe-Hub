package com.recipehub.bowl;

import com.recipehub.bowl.dto.BowlView;
import com.recipehub.config.SecurityConfig;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@WebMvcTest(BowlController.class)
@Import(SecurityConfig.class)
class BowlControllerTest {

    @Autowired MockMvcTester mvc;
    @MockitoBean BowlService service;

    static String items(int n) {
        return IntStream.rangeClosed(1, n)
                .mapToObj(i -> "{\"ingredientId\":" + i + ",\"quantity\":1,\"unit\":\"G\"}")
                .collect(Collectors.joining(",", "[", "]"));
    }

    @Test
    @WithMockUser(authorities = "AI_BOWL_USE")
    void toRecipeAlsoRequiresRecipeWrite() {
        assertThat(mvc.post().uri("/api/bowls/1/recipe").with(csrf()).exchange()).hasStatus(403);
    }

    @Test
    void anonymousIs401() {
        assertThat(mvc.get().uri("/api/bowls").exchange()).hasStatus(401);
    }

    @Test
    @WithMockUser(authorities = "RECIPE_WRITE")
    void requiresAiBowlUse() {
        assertThat(mvc.get().uri("/api/bowls").exchange()).hasStatus(403);
        assertThat(mvc.post().uri("/api/bowls").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"x\"}").exchange()).hasStatus(403);
    }

    @Test
    @WithMockUser(authorities = "AI_BOWL_USE")
    void moreThan20ItemsIs400() {
        when(service.update(any(), eq(1L), any())).thenReturn(new BowlView(1L, "x", List.of(), Instant.EPOCH));
        assertThat(mvc.put().uri("/api/bowls/1").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"x\",\"items\":" + items(21) + "}").exchange()).hasStatus(400);
        assertThat(mvc.put().uri("/api/bowls/1").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"x\",\"items\":" + items(20) + "}").exchange()).hasStatusOk();
    }

    @Test
    @WithMockUser(authorities = "AI_BOWL_USE")
    void validatesNameAndQuantity() {
        assertThat(mvc.post().uri("/api/bowls").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"  \"}").exchange()).hasStatus(400);
        assertThat(mvc.post().uri("/api/bowls").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + "a".repeat(61) + "\"}").exchange()).hasStatus(400);
        assertThat(mvc.put().uri("/api/bowls/1").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"x\",\"items\":[{\"ingredientId\":1,\"quantity\":0,\"unit\":\"G\"}]}").exchange())
                .hasStatus(400);
        assertThat(mvc.put().uri("/api/bowls/1").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"x\",\"items\":[{\"ingredientId\":1,\"quantity\":100001,\"unit\":\"G\"}]}").exchange())
                .hasStatus(400);
    }
}
