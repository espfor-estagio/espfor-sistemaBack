package com.espfor.demo.controller;

import com.espfor.demo.dto.notificacao.CentralNotificacoesResponse;
import com.espfor.demo.dto.notificacao.EnviarLembreteRequest;
import com.espfor.demo.model.Notificacao;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.service.CertificadoPalestraService;
import com.espfor.demo.service.FileStorageService;
import com.espfor.demo.service.NotificacaoService;
import com.espfor.demo.service.SolicitacaoDocumentoService;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class NotificacaoController {
    private final NotificacaoService notifService;
    private final SolicitacaoDocumentoService solicService;
    private final CertificadoPalestraService certPalestraService;
    private final FileStorageService storage;

    @PostMapping("/notificacoes/lembretes")
    @PreAuthorize("hasRole('SECRETARIA')")
    public Map<String, Integer> enviarLembrete(@RequestBody @Valid EnviarLembreteRequest req, @AuthenticationPrincipal Usuario u) {
        return Map.of("enviados", notifService.enviarLembreteManual(req, u));
    }

    @PostMapping("/palestras/{id}/divulgar")
    @PreAuthorize("hasRole('SECRETARIA')")
    public Map<String, Integer> divulgarPalestra(@PathVariable Long id, @AuthenticationPrincipal Usuario u) {
        return Map.of("notificados", notifService.divulgarPalestra(id, u));
    }

    @GetMapping("/me/notificacoes")
    @PreAuthorize("isAuthenticated()")
    public CentralNotificacoesResponse minhas(@AuthenticationPrincipal Usuario u) {
        return notifService.listarMinhas(u.getId());
    }

    @PatchMapping("/me/notificacoes/{id}/ler")
    @PreAuthorize("isAuthenticated()")
    public void ler(@PathVariable Long id, @AuthenticationPrincipal Usuario u) {
        notifService.marcarComoLida(id, u.getId());
    }

    @PatchMapping("/me/notificacoes/ler-todas")
    @PreAuthorize("isAuthenticated()")
    public void lerTodas(@AuthenticationPrincipal Usuario u) {
        notifService.marcarTodasComoLidas(u.getId());
    }

    @GetMapping("/me/notificacoes/{id}/download-anexo")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> downloadAnexo(@PathVariable Long id, @AuthenticationPrincipal Usuario u) {
        Notificacao n = notifService.buscarValidandoDono(id, u.getId());
        if (n.getAnexoTipo() == null || n.getAnexoReferenciaId() == null) {
            throw new IllegalStateException("Notificação sem anexo");
        }
        String path = switch (n.getAnexoTipo()) {
            case "SOLICITACAO_DOCUMENTO" -> solicService.buscarParaDownload(n.getAnexoReferenciaId(), u).getArquivoPdfPath();
            case "CERTIFICADO_PALESTRA" -> certPalestraService.buscarParaDownload(n.getAnexoReferenciaId(), u).getArquivoPdfPath();
            default -> throw new IllegalArgumentException("Tipo de anexo inválido");
        };
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"anexo-" + n.getId() + ".pdf\"")
            .body(storage.carregarComoResource(path));
    }
}