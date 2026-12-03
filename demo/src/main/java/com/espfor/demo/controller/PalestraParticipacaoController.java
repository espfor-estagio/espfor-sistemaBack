package com.espfor.demo.controller;

import com.espfor.demo.dto.palestra.AlterarLiberacaoPinRequest;
import com.espfor.demo.dto.palestra.ConfirmarPresencaPinRequest;
import com.espfor.demo.dto.palestra.GerarPinRequest;
import com.espfor.demo.dto.palestra.InscricaoPalestraRequest;
import com.espfor.demo.dto.palestra.InscricaoPalestraResponse;
import com.espfor.demo.dto.palestra.PalestraPinResponse;
import com.espfor.demo.dto.palestra.ValidarPresencaManualRequest;
import com.espfor.demo.dto.palestra.ValidarPresencasLoteRequest;
import com.espfor.demo.security.SecurityUtils;
import com.espfor.demo.service.InscricaoPalestraService;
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
@RequestMapping("/api/palestras/{id}")
@RequiredArgsConstructor
@Tag(name = "Palestras — Inscricoes, PIN e Presencas", description = "Inscricao rapida em palestras, registro via PIN por CPF e gestao de presencas (HUal-10, HUal-11, HUse-11)")
public class PalestraParticipacaoController {

    private final InscricaoPalestraService inscricaoPalestraService;

    @PostMapping("/inscricoes")
    @PreAuthorize("hasRole('ALUNO')")
    @Operation(summary = "Realizar inscricao rapida em palestra informando Unidade de Saude (HUal-10)")
    public ResponseEntity<InscricaoPalestraResponse> inscrever(
            @PathVariable Long id,
            @Valid @RequestBody InscricaoPalestraRequest request
    ) {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inscricaoPalestraService.inscrever(alunoId, id, request));
    }

    @PostMapping("/presenca/pin")
    @PreAuthorize("hasRole('ALUNO')")
    @Operation(summary = "Registrar presenca em palestra inserindo o Codigo PIN (unico por CPF) (HUal-11)")
    public ResponseEntity<InscricaoPalestraResponse> confirmarPresencaViaPin(
            @PathVariable Long id,
            @Valid @RequestBody ConfirmarPresencaPinRequest request
    ) {
        Long alunoId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(inscricaoPalestraService.confirmarPresencaViaPin(alunoId, id, request));
    }

    @PostMapping("/pin/gerar")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Gerar ou regenerar Codigo PIN da palestra (HUse-11)")
    public ResponseEntity<PalestraPinResponse> gerarPin(
            @PathVariable Long id,
            @RequestBody(required = false) GerarPinRequest request
    ) {
        Long secretariaId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(inscricaoPalestraService.gerarPin(secretariaId, id, request));
    }

    @PatchMapping("/pin/status")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Liberar ou bloquear registro de presenca via PIN na palestra (HUse-11)")
    public ResponseEntity<PalestraPinResponse> alterarLiberacaoPin(
            @PathVariable Long id,
            @Valid @RequestBody AlterarLiberacaoPinRequest request
    ) {
        Long secretariaId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(inscricaoPalestraService.alterarLiberacaoPin(secretariaId, id, request.pinLiberado()));
    }

    @GetMapping("/presencas")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Consultar lista completa de inscritos e status de presenca da palestra (HUse-11)")
    public ResponseEntity<List<InscricaoPalestraResponse>> listarPresencas(@PathVariable Long id) {
        return ResponseEntity.ok(inscricaoPalestraService.listarPresencas(id));
    }

    @PatchMapping("/presencas/{inscricaoId}")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Validar ou ajustar manualmente a presenca de um inscrito (PRESENTE ou AUSENTE) (HUse-11)")
    public ResponseEntity<InscricaoPalestraResponse> validarPresencaManual(
            @PathVariable Long id,
            @PathVariable Long inscricaoId,
            @Valid @RequestBody ValidarPresencaManualRequest request
    ) {
        Long secretariaId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(
                inscricaoPalestraService.validarPresencaManual(secretariaId, id, inscricaoId, request.statusPresenca())
        );
    }

    @PatchMapping("/presencas")
    @PreAuthorize("hasRole('SECRETARIA')")
    @Operation(summary = "Validar ou ajustar manualmente presencas em lote (PRESENTE ou AUSENTE) (HUse-11)")
    public ResponseEntity<List<InscricaoPalestraResponse>> validarPresencasEmLote(
            @PathVariable Long id,
            @Valid @RequestBody ValidarPresencasLoteRequest request
    ) {
        Long secretariaId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.ok(inscricaoPalestraService.validarPresencasEmLote(secretariaId, id, request));
    }
}
