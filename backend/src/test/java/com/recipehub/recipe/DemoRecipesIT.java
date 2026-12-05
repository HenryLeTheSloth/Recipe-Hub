package com.recipehub.recipe;

import com.recipehub.TestcontainersConfiguration;
import com.recipehub.recipe.dto.RecipeSearch;
import com.recipehub.user.MailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;

/** Script db/demo chạy được trên schema hiện tại và cho ra công thức xem/tìm được như công thức thật. */
@SpringBootTest(properties = "spring.flyway.locations=classpath:db/migration,classpath:db/demo")
@Import(TestcontainersConfiguration.class)
class DemoRecipesIT {

    @Autowired RecipeQueryService service;
    @MockitoBean MailService mail;

    @Test
    void demoRecipesArePublishedComplete() {
        var all = service.search(new RecipeSearch(null, null, null, null, null), PageRequest.of(0, 50));
        assertThat(all.getTotalElements()).isEqualTo(6);

        var d = service.getBySlug("thit-kho-trung", null);
        assertThat(d.status()).isEqualTo(RecipeStatus.PUBLISHED);
        assertThat(d.author().displayName()).isEqualTo("Bếp Recipe Hub");
        assertThat(d.ingredients()).hasSize(7);
        assertThat(d.steps()).hasSize(4);
        assertThat(d.category()).isNotNull();

        assertThat(service.search(new RecipeSearch("canh chua", null, null, null, null), PageRequest.of(0, 10))
                .getContent()).extracting(c -> c.slug()).containsExactly("canh-chua-ca-basa");
    }
}
