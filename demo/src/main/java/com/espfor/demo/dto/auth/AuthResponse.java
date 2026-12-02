package com.espfor.demo.dto.auth;

import com.espfor.demo.dto.usuario.UsuarioResponse;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UsuarioResponse usuario
) {
}
