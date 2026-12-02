package com.recipehub.bowl;

import com.recipehub.bowl.dto.BowlNameRequest;
import com.recipehub.bowl.dto.BowlRequest;
import com.recipehub.bowl.dto.BowlSummary;
import com.recipehub.bowl.dto.BowlView;
import com.recipehub.user.AppUserDetails;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bowls")
@PreAuthorize("hasAuthority('AI_BOWL_USE')")
public class BowlController {

    private final BowlService service;

    public BowlController(BowlService service) {
        this.service = service;
    }

    @GetMapping
    public List<BowlSummary> list(@AuthenticationPrincipal AppUserDetails actor) {
        return service.listMine(actor);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BowlView create(@AuthenticationPrincipal AppUserDetails actor, @Valid @RequestBody BowlNameRequest r) {
        return service.create(actor, r.name());
    }

    @GetMapping("/{id}")
    public BowlView get(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id) {
        return service.get(actor, id);
    }

    @PutMapping("/{id}")
    public BowlView update(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id,
                           @Valid @RequestBody BowlRequest r) {
        return service.update(actor, id, r);
    }

    @PostMapping("/{id}/recipe")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('AI_BOWL_USE') and hasAuthority('RECIPE_WRITE')")
    public BowlService.RecipeRef toRecipe(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id) {
        return service.toRecipe(actor, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id) {
        service.delete(actor, id);
    }
}
