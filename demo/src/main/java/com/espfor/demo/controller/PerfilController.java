package com.espfor.demo.controller;

import com.espfor.demo.dto.usuario.AlterarSenhaRequest;
import com.espfor.demo.dto.usuario.AtualizarPerfilRequest;
import com.espfor.demo.dto.usuario.UsuarioResponse;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.PerfilService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/perfil")
@RequiredArgsConstructor
@Tag(name = "Perfil", description = "Consulta e atualizacao de dados pessoais e credenciais do usuario logado")
public class PerfilController {

    private final PerfilService perfilService;

    @GetMapping
    @Operation(summary = "Consultar dados do perfil do usuario autenticado")
    public ResponseEntity<UsuarioResponse> buscarMeuPerfil() {
        Long usuarioId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(perfilService.buscarMeuPerfil(usuarioId));
    }

    @PutMapping
    @Operation(summary = "Atualizar dados cadastrais do perfil proprio (HUpr-04, HUpa07)")
    public ResponseEntity<UsuarioResponse> atualizarMeuPerfil(@Valid @RequestBody AtualizarPerfilRequest request) {
        Long usuarioId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(perfilService.atualizarMeuPerfil(usuarioId, request));
    }

    @PatchMapping("/senha")
    @Operation(summary = "Alterar senha do usuario autenticado (HUpr-04, HUpa07)")
    public ResponseEntity<Void> alterarMinhaSenha(@Valid @RequestBody AlterarSenhaRequest request) {
        Long usuarioId = SecurityUtils.getCurrentUser().getId();
        perfilService.alterarMinhaSenha(usuarioId, request);
        return ResponseEntity.noContent().build();
    }
}
