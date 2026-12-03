package com.espfor.demo.controller;

import com.espfor.demo.dto.documento.ModeloDocumentoRequest;
import com.espfor.demo.dto.documento.ModeloDocumentoResponse;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.service.ModeloDocumentoService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/modelos-documento")
@PreAuthorize("hasRole('SECRETARIA')")
@RequiredArgsConstructor
public class ModeloDocumentoController {
    private final ModeloDocumentoService service;

    @GetMapping
    public List<ModeloDocumentoResponse> listar() {
        return service.listar();
    }

    @PostMapping
    public ModeloDocumentoResponse criar(@RequestBody @Valid ModeloDocumentoRequest req, @AuthenticationPrincipal Usuario u) {
        return service.criar(req, u);
    }

    @PutMapping("/{id}")
    public ModeloDocumentoResponse atualizar(@PathVariable Long id, @RequestBody @Valid ModeloDocumentoRequest req) {
        return service.atualizar(id, req);
    }

    @DeleteMapping("/{id}")
    public void excluir(@PathVariable Long id) {
        service.excluir(id);
    }
}