package br.edu.utfpr.edufeed.auth.web;

import br.edu.utfpr.edufeed.auth.service.AuthService;
import br.edu.utfpr.edufeed.auth.service.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class MeController {

    private final AuthService authService;

    public MeController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return authService.getMe(currentUser.id());
    }
}
