package com.cssim.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cssim.exception.ForbiddenException;
import com.cssim.model.Role;
import com.cssim.service.AppUserPrincipal;
import com.cssim.service.ProgressService;
import com.cssim.web.dto.ProgressDto;

@RestController
@RequestMapping("/api/users")
public class UserProgressController {

    private final ProgressService progressService;

    public UserProgressController(ProgressService progressService) {
        this.progressService = progressService;
    }

    /** FR-11. A user may only read their own progress; administrators may read anyone's. */
    @GetMapping("/{id}/progress")
    public ProgressDto progress(@PathVariable String id, @AuthenticationPrincipal AppUserPrincipal principal) {
        if (principal.getRole() != Role.ADMIN && !principal.getUserId().equals(id)) {
            throw new ForbiddenException("You can only view your own progress.");
        }
        return progressService.progressFor(id);
    }

    /** Convenience alias so the dashboard does not need to know its own user id. */
    @GetMapping("/me/progress")
    public ProgressDto myProgress(@AuthenticationPrincipal AppUserPrincipal principal) {
        return progressService.progressFor(principal.getUserId());
    }
}
