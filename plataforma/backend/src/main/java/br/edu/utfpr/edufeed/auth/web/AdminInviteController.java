package br.edu.utfpr.edufeed.auth.web;

import java.util.List;

import br.edu.utfpr.edufeed.auth.service.AuthenticatedUser;
import br.edu.utfpr.edufeed.auth.service.InviteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/invites")
public class AdminInviteController {

    private final InviteService inviteService;

    public AdminInviteController(InviteService inviteService) {
        this.inviteService = inviteService;
    }

    @PostMapping
    public ResponseEntity<InviteDto> createTeacherInvite(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inviteService.createTeacherInvite(currentUser.id()));
    }

    @GetMapping
    public List<InviteDto> listTeacherInvites() {
        return inviteService.listTeacherInvites();
    }
}
