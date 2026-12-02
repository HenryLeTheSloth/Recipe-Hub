package com.recipehub.bowl;

import com.recipehub.bowl.dto.AiQuota;
import com.recipehub.bowl.dto.AiReviewView;
import com.recipehub.user.AppUserDetails;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize("hasAuthority('AI_BOWL_USE')")
public class AiReviewController {

    private final BowlReviewService service;

    public AiReviewController(BowlReviewService service) {
        this.service = service;
    }

    @PostMapping("/api/bowls/{id}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public AiReviewView review(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id) {
        return service.review(actor, id);
    }

    @GetMapping("/api/bowls/{id}/reviews")
    public List<AiReviewView> history(@AuthenticationPrincipal AppUserDetails actor, @PathVariable Long id) {
        return service.history(actor, id);
    }

    @GetMapping("/api/me/ai-quota")
    public AiQuota quota(@AuthenticationPrincipal AppUserDetails actor) {
        return service.quota(actor);
    }
}
