package com.espfor.demo.controller;

import com.espfor.demo.dto.auxiliar.AlterarAtivoRequest;
import com.espfor.demo.dto.auxiliar.CategoriaProfissionalRequest;
import com.espfor.demo.dto.auxiliar.CategoriaProfissionalResponse;
import com.espfor.demo.dto.auxiliar.TipoAvaliacaoRequest;
import com.espfor.demo.dto.auxiliar.TipoAvaliacaoResponse;
import com.espfor.demo.dto.auxiliar.UnidadeSaudeRequest;
import com.espfor.demo.dto.auxiliar.UnidadeSaudeResponse;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.security.AuthenticatedUser;
import com.espfor.demo.service.TabelaAuxiliarService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auxiliares")
@RequiredArgsConstructor
@Tag(name = "Tabelas Auxiliares", description = "Gestao de Unidades de Saude/Setores, Categorias Profissionais e Tipos de Avaliacao (HUadm-05)")
public class TabelaAuxiliarController {

    private final TabelaAuxiliarService service;

    // --- Unidades de Saude / Setores ---

    @GetMapping("/unidades-saude")
    @Operation(summary = "Listar unidades de saude e setores")
    public ResponseEntity<List<UnidadeSaudeResponse>> listarUnidadesSaude(
            @RequestParam(defaultValue = "false") boolean incluirInativos
    ) {
        validarPermissaoInativos(incluirInativos);
        return ResponseEntity.ok(service.listarUnidadesSaude(incluirInativos));
    }

    @PostMapping("/unidades-saude")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cadastrar unidade de saude/setor (HUadm-05)")
    public ResponseEntity<UnidadeSaudeResponse> criarUnidadeSaude(@Valid @RequestBody UnidadeSaudeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criarUnidadeSaude(request));
    }

    @PutMapping("/unidades-saude/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Atualizar unidade de saude/setor (HUadm-05)")
    public ResponseEntity<UnidadeSaudeResponse> atualizarUnidadeSaude(
            @PathVariable Long id,
            @Valid @RequestBody UnidadeSaudeRequest request
    ) {
        return ResponseEntity.ok(service.atualizarUnidadeSaude(id, request));
    }

    @PatchMapping("/unidades-saude/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ativar ou inativar unidade de saude/setor")
    public ResponseEntity<UnidadeSaudeResponse> alterarStatusUnidadeSaude(
            @PathVariable Long id,
            @Valid @RequestBody AlterarAtivoRequest request
    ) {
        return ResponseEntity.ok(service.alterarStatusUnidadeSaude(id, request.ativo()));
    }

    @DeleteMapping("/unidades-saude/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Excluir unidade de saude/setor sem vinculos")
    public ResponseEntity<Void> excluirUnidadeSaude(@PathVariable Long id) {
        service.excluirUnidadeSaude(id);
        return ResponseEntity.noContent().build();
    }

    // --- Categorias Profissionais ---

    @GetMapping("/categorias-profissionais")
    @Operation(summary = "Listar categorias profissionais")
    public ResponseEntity<List<CategoriaProfissionalResponse>> listarCategoriasProfissionais(
            @RequestParam(defaultValue = "false") boolean incluirInativos
    ) {
        validarPermissaoInativos(incluirInativos);
        return ResponseEntity.ok(service.listarCategoriasProfissionais(incluirInativos));
    }

    @PostMapping("/categorias-profissionais")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cadastrar categoria profissional (HUadm-05)")
    public ResponseEntity<CategoriaProfissionalResponse> criarCategoriaProfissional(
            @Valid @RequestBody CategoriaProfissionalRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criarCategoriaProfissional(request));
    }

    @PutMapping("/categorias-profissionais/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Atualizar categoria profissional (HUadm-05)")
    public ResponseEntity<CategoriaProfissionalResponse> atualizarCategoriaProfissional(
            @PathVariable Long id,
            @Valid @RequestBody CategoriaProfissionalRequest request
    ) {
        return ResponseEntity.ok(service.atualizarCategoriaProfissional(id, request));
    }

    @PatchMapping("/categorias-profissionais/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ativar ou inativar categoria profissional")
    public ResponseEntity<CategoriaProfissionalResponse> alterarStatusCategoriaProfissional(
            @PathVariable Long id,
            @Valid @RequestBody AlterarAtivoRequest request
    ) {
        return ResponseEntity.ok(service.alterarStatusCategoriaProfissional(id, request.ativo()));
    }

    @DeleteMapping("/categorias-profissionais/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Excluir categoria profissional sem vinculos")
    public ResponseEntity<Void> excluirCategoriaProfissional(@PathVariable Long id) {
        service.excluirCategoriaProfissional(id);
        return ResponseEntity.noContent().build();
    }

    // --- Tipos de Avaliacao ---

    @GetMapping("/tipos-avaliacao")
    @Operation(summary = "Listar tipos de avaliacao")
    public ResponseEntity<List<TipoAvaliacaoResponse>> listarTiposAvaliacao(
            @RequestParam(defaultValue = "false") boolean incluirInativos
    ) {
        validarPermissaoInativos(incluirInativos);
        return ResponseEntity.ok(service.listarTiposAvaliacao(incluirInativos));
    }

    @PostMapping("/tipos-avaliacao")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cadastrar tipo de avaliacao (HUadm-05)")
    public ResponseEntity<TipoAvaliacaoResponse> criarTipoAvaliacao(@Valid @RequestBody TipoAvaliacaoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criarTipoAvaliacao(request));
    }

    @PutMapping("/tipos-avaliacao/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Atualizar tipo de avaliacao (HUadm-05)")
    public ResponseEntity<TipoAvaliacaoResponse> atualizarTipoAvaliacao(
            @PathVariable Long id,
            @Valid @RequestBody TipoAvaliacaoRequest request
    ) {
        return ResponseEntity.ok(service.atualizarTipoAvaliacao(id, request));
    }

    @PatchMapping("/tipos-avaliacao/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ativar ou inativar tipo de avaliacao")
    public ResponseEntity<TipoAvaliacaoResponse> alterarStatusTipoAvaliacao(
            @PathVariable Long id,
            @Valid @RequestBody AlterarAtivoRequest request
    ) {
        return ResponseEntity.ok(service.alterarStatusTipoAvaliacao(id, request.ativo()));
    }

    @DeleteMapping("/tipos-avaliacao/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Excluir tipo de avaliacao sem vinculos")
    public ResponseEntity<Void> excluirTipoAvaliacao(@PathVariable Long id) {
        service.excluirTipoAvaliacao(id);
        return ResponseEntity.noContent().build();
    }

    private void validarPermissaoInativos(boolean incluirInativos) {
        if (!incluirInativos) {
            return;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth != null
                && auth.getPrincipal() instanceof AuthenticatedUser user
                && user.getPerfil() == PerfilUsuario.ADMIN;
        if (!isAdmin) {
            throw new ForbiddenOperationException("Apenas administradores podem consultar registros inativos.");
        }
    }
}
