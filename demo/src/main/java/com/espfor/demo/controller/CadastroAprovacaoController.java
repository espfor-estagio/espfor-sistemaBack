package com.espfor.demo.controller;

import com.espfor.demo.dto.usuario.RecusarCadastroRequest;
import com.espfor.demo.dto.usuario.UsuarioResponse;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.security.AuthenticatedUser;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.CadastroAprovacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cadastros")
@PreAuthorize("hasAnyRole('COORDENADOR', 'SECRETARIA', 'ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Aprovacao de Cadastros", description = "Fluxo de analise, aprovacao e recusa de solicitacoes de acesso")
public class CadastroAprovacaoController {

    private final CadastroAprovacaoService cadastroAprovacaoService;

    @GetMapping("/pendentes")
    @Operation(summary = "Listar solicitacoes pendentes conforme permissao do perfil autenticado (HUco-09, HUal-01)")
    public ResponseEntity<List<UsuarioResponse>> listarPendentes(
            @RequestParam(required = false) PerfilUsuario perfil
    ) {
        AuthenticatedUser ator = SecurityUtils.getCurrentUser();
        return ResponseEntity.ok(cadastroAprovacaoService.listarPendentes(ator, perfil));
    }

    @PatchMapping("/{id}/aprovar")
    @Operation(summary = "Aprovar cadastro pendente e liberar acesso ao sistema (HUco-09, HUal-01)")
    public ResponseEntity<UsuarioResponse> aprovar(@PathVariable Long id) {
        AuthenticatedUser ator = SecurityUtils.getCurrentUser();
        return ResponseEntity.ok(cadastroAprovacaoService.aprovar(ator, id));
    }

    @PatchMapping("/{id}/recusar")
    @Operation(summary = "Recusar cadastro pendente com justificativa opcional (HUco-09)")
    public ResponseEntity<UsuarioResponse> recusar(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) RecusarCadastroRequest request
    ) {
        AuthenticatedUser ator = SecurityUtils.getCurrentUser();
        return ResponseEntity.ok(cadastroAprovacaoService.recusar(ator, id, request));
    }
}
