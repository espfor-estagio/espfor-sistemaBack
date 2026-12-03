package com.espfor.demo.controller;

import com.espfor.demo.dto.documento.AprovarSolicitacaoDocumentoRequest;
import com.espfor.demo.dto.documento.CriarSolicitacaoDocumentoRequest;
import com.espfor.demo.dto.documento.RecusarSolicitacaoDocumentoRequest;
import com.espfor.demo.dto.documento.SolicitacaoDocumentoResponse;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.SolicitacaoDocumento;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.repository.UsuarioRepository;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.FileStorageService;
import com.espfor.demo.service.SolicitacaoDocumentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Solicitacoes de Documentos de Cursos", description = "Solicitacao pelo aluno e analise/emissao de declaracoes e certificados em PDF pela secretaria (HUal-06, HUse-06)")
public class SolicitacaoDocumentoController {

    private final SolicitacaoDocumentoService service;
    private final FileStorageService storage;
    private final UsuarioRepository usuarioRepository;

    @PostMapping("/alunos/me/solicitacoes-documentos")
    @PreAuthorize("hasRole('ALUNO')")
    @Operation(summary = "Solicitar declaracao ou certificado de curso (HUal-06)")
    public ResponseEntity<SolicitacaoDocumentoResponse> solicitar(
            @RequestBody @Valid CriarSolicitacaoDocumentoRequest req
    ) {
        Usuario aluno = carregarUsuarioAutenticado();
        return ResponseEntity.status(HttpStatus.CREATED).body(service.solicitar(req, aluno));
    }

    @GetMapping("/alunos/me/solicitacoes-documentos")
    @PreAuthorize("hasRole('ALUNO')")
    @Operation(summary = "Listar minhas solicitacoes de declaracoes e certificados (HUal-06)")
    public ResponseEntity<List<SolicitacaoDocumentoResponse>> minhas() {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(service.listarDoAluno(alunoId));
    }

    @GetMapping("/solicitacoes-documentos")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Listar solicitacoes de documentos de cursos com resumo de frequencia e notas (HUse-06)")
    public ResponseEntity<List<SolicitacaoDocumentoResponse>> todas() {
        return ResponseEntity.ok(service.listarTodas());
    }

    @PatchMapping("/solicitacoes-documentos/{id}/aprovar")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Aprovar solicitacao, gerar PDF oficial com template e notificar aluno (HUse-06)")
    public ResponseEntity<SolicitacaoDocumentoResponse> aprovar(
            @PathVariable Long id,
            @RequestBody @Valid AprovarSolicitacaoDocumentoRequest req
    ) {
        Usuario secretaria = carregarUsuarioAutenticado();
        return ResponseEntity.ok(service.aprovar(id, req, secretaria));
    }

    @PatchMapping("/solicitacoes-documentos/{id}/recusar")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Recusar solicitacao com justificativa obrigatoria e notificar aluno (HUse-06)")
    public ResponseEntity<SolicitacaoDocumentoResponse> recusar(
            @PathVariable Long id,
            @RequestBody @Valid RecusarSolicitacaoDocumentoRequest req
    ) {
        Usuario secretaria = carregarUsuarioAutenticado();
        return ResponseEntity.ok(service.recusar(id, req, secretaria));
    }

    @GetMapping("/alunos/me/solicitacoes-documentos/{id}/download")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Baixar PDF da declaracao ou certificado aprovado (HUal-06)")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        Usuario usuario = carregarUsuarioAutenticado();
        SolicitacaoDocumento s = service.buscarParaDownload(id, usuario);
        Resource res = storage.carregarComoResource(s.getArquivoPdfPath());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("documento-" + s.getId() + ".pdf").build().toString())
                .body(res);
    }

    private Usuario carregarUsuarioAutenticado() {
        Long userId = SecurityUtils.getCurrentUser().getId();
        return usuarioRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
    }
}
