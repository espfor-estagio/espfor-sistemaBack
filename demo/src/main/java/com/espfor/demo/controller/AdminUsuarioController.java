package com.espfor.demo.controller;

import com.espfor.demo.dto.usuario.AdminAtualizarUsuarioRequest;
import com.espfor.demo.dto.usuario.AdminCriarUsuarioRequest;
import com.espfor.demo.dto.usuario.AlterarPerfilUsuarioRequest;
import com.espfor.demo.dto.usuario.AlterarStatusUsuarioRequest;
import com.espfor.demo.dto.usuario.RedefinirSenhaRequest;
import com.espfor.demo.dto.usuario.UsuarioResponse;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusUsuario;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.AdminUsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/usuarios")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Administracao de Usuarios", description = "Gestao de contas administrativas, status, perfis e redefinicao de senha")
public class AdminUsuarioController {

    private final AdminUsuarioService adminUsuarioService;

    @GetMapping
    @Operation(summary = "Listar contas cadastradas com filtros opcionais por perfil e status")
    public ResponseEntity<List<UsuarioResponse>> listar(
            @RequestParam(required = false) PerfilUsuario perfil,
            @RequestParam(required = false) StatusUsuario status
    ) {
        return ResponseEntity.ok(adminUsuarioService.listarUsuarios(perfil, status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalhar uma conta de usuario pelo ID")
    public ResponseEntity<UsuarioResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(adminUsuarioService.buscarPorId(id));
    }

    @PostMapping
    @Operation(summary = "Criar conta administrativa ou pedagogica ja ativa (HUadm-02)")
    public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody AdminCriarUsuarioRequest request) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminUsuarioService.criarConta(adminId, request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar dados cadastrais de uma conta (HUadm-02)")
    public ResponseEntity<UsuarioResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody AdminAtualizarUsuarioRequest request
    ) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(adminUsuarioService.atualizarConta(adminId, id, request));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Ativar ou bloquear conta de usuario (HUadm-03)")
    public ResponseEntity<UsuarioResponse> alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody AlterarStatusUsuarioRequest request
    ) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(adminUsuarioService.alterarStatus(adminId, id, request));
    }

    @PatchMapping("/{id}/perfil")
    @Operation(summary = "Redefinir perfil de acesso de um usuario (HUadm-03)")
    public ResponseEntity<UsuarioResponse> alterarPerfil(
            @PathVariable Long id,
            @Valid @RequestBody AlterarPerfilUsuarioRequest request
    ) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(adminUsuarioService.alterarPerfil(adminId, id, request));
    }

    @PatchMapping("/{id}/redefinir-senha")
    @Operation(summary = "Redefinir senha de qualquer usuario cadastrado (HUadm-03)")
    public ResponseEntity<Void> redefinirSenha(
            @PathVariable Long id,
            @Valid @RequestBody RedefinirSenhaRequest request
    ) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        adminUsuarioService.redefinirSenha(adminId, id, request);
        return ResponseEntity.noContent().build();
    }
}
