package br.edu.utfpr.edufeed.auth.web;

public record AuthResponse(
        String token,
        MeResponse user
) {
}
