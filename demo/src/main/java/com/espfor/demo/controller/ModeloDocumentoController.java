package com.espfor.demo.controller;

import com.espfor.demo.dto.documento.ModeloDocumentoRequest;
import com.espfor.demo.dto.documento.ModeloDocumentoResponse;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.repository.UsuarioRepository;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.ModeloDocumentoService;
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
@RequestMapping("/api/modelos-documento")
@PreAuthorize("hasRole('SECRETARIA')")
@RequiredArgsConstructor
@Tag(name = "Modelos de Documento", description = "Cadastro e gestao de templates HTML de declaracoes e certificados oficiais (HUse-05)")
public class ModeloDocumentoController {

    private final ModeloDocumentoService service;
    private final UsuarioRepository usuarioRepository;

    @GetMapping
    @Operation(summary = "Listar modelos de documentos oficiais cadastrados (HUse-05)")
    public ResponseEntity<List<ModeloDocumentoResponse>> listar() {
        return ResponseEntity.ok(service.listar());
    }

    @PostMapping
    @Operation(summary = "Cadastrar novo modelo de declaracao ou certificado (HUse-05)")
    public ResponseEntity<ModeloDocumentoResponse> criar(@RequestBody @Valid ModeloDocumentoRequest req) {
        Usuario autor = carregarUsuarioAutenticado();
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(req, autor));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar modelo de documento oficial (HUse-05)")
    public ResponseEntity<ModeloDocumentoResponse> atualizar(
            @PathVariable Long id,
            @RequestBody @Valid ModeloDocumentoRequest req
    ) {
        return ResponseEntity.ok(service.atualizar(id, req));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir modelo de documento oficial (HUse-05)")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }

    private Usuario carregarUsuarioAutenticado() {
        Long userId = SecurityUtils.getCurrentUser().getId();
        return usuarioRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
    }
}
