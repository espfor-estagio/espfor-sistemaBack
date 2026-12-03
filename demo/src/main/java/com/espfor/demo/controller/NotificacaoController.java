package com.espfor.demo.controller;

import com.espfor.demo.dto.notificacao.CentralNotificacoesResponse;
import com.espfor.demo.dto.notificacao.EnviarLembreteRequest;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.Notificacao;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.repository.UsuarioRepository;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.CertificadoPalestraService;
import com.espfor.demo.service.FileStorageService;
import com.espfor.demo.service.NotificacaoService;
import com.espfor.demo.service.SolicitacaoDocumentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Central de Notificacoes", description = "Envio de lembretes, divulgacao de palestras e sininho de notificacoes com download direto (HUse-08, HUse-10, HUal-08, HUpa05)")
public class NotificacaoController {

    private final NotificacaoService notifService;
    private final SolicitacaoDocumentoService solicService;
    private final CertificadoPalestraService certPalestraService;
    private final FileStorageService storage;
    private final UsuarioRepository usuarioRepository;

    @PostMapping("/notificacoes/lembretes")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Enviar lembrete manual segmentado para alunos, professores ou palestrantes (HUse-08)")
    public ResponseEntity<Map<String, Integer>> enviarLembrete(@RequestBody @Valid EnviarLembreteRequest req) {
        Usuario secretaria = carregarUsuarioAutenticado();
        return ResponseEntity.ok(Map.of("enviados", notifService.enviarLembreteManual(req, secretaria)));
    }

    @PostMapping("/palestras/{id}/divulgar")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Divulgar palestra aberta notificando todos os alunos ativos (HUse-10)")
    public ResponseEntity<Map<String, Integer>> divulgarPalestra(@PathVariable Long id) {
        Usuario secretaria = carregarUsuarioAutenticado();
        return ResponseEntity.ok(Map.of("notificados", notifService.divulgarPalestra(id, secretaria)));
    }

    @GetMapping("/me/notificacoes")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Consultar central de notificacoes (sininho) com contador de nao lidas (HUal-08, HUpa05)")
    public ResponseEntity<CentralNotificacoesResponse> minhas() {
        Long userId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(notifService.listarMinhas(userId));
    }

    @PatchMapping("/me/notificacoes/{id}/ler")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Marcar uma notificacao como lida (HUal-08, HUpa05)")
    public ResponseEntity<Void> ler(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUser().getId();
        notifService.marcarComoLida(id, userId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/me/notificacoes/ler-todas")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Marcar todas as notificacoes como lidas (HUal-08, HUpa05)")
    public ResponseEntity<Void> lerTodas() {
        Long userId = SecurityUtils.getCurrentUser().getId();
        notifService.marcarTodasComoLidas(userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/notificacoes/{id}/download-anexo")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Baixar documento/certificado PDF vinculado diretamente pela notificacao (HUal-08)")
    public ResponseEntity<Resource> downloadAnexo(@PathVariable Long id) {
        Usuario usuario = carregarUsuarioAutenticado();
        Notificacao n = notifService.buscarValidandoDono(id, usuario.getId());
        if (n.getAnexoTipo() == null || n.getAnexoReferenciaId() == null) {
            throw new BusinessException("Esta notificacao nao possui anexo disponivel para download.");
        }
        String path = switch (n.getAnexoTipo()) {
            case "SOLICITACAO_DOCUMENTO" ->
                    solicService.buscarParaDownload(n.getAnexoReferenciaId(), usuario).getArquivoPdfPath();
            case "CERTIFICADO_PALESTRA" ->
                    certPalestraService.buscarParaDownload(n.getAnexoReferenciaId(), usuario).getArquivoPdfPath();
            default -> throw new BusinessException("Tipo de anexo invalido: " + n.getAnexoTipo());
        };
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("anexo-" + n.getId() + ".pdf").build().toString())
                .body(storage.carregarComoResource(path));
    }

    private Usuario carregarUsuarioAutenticado() {
        Long userId = SecurityUtils.getCurrentUser().getId();
        return usuarioRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
    }
}
