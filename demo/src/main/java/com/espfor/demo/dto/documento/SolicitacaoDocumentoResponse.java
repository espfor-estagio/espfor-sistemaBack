package com.espfor.demo.dto.documento;

import com.espfor.demo.model.SolicitacaoDocumento;
import com.espfor.demo.model.enums.StatusSolicitacaoDocumento;
import com.espfor.demo.model.enums.TipoSolicitacaoDocumento;
import java.time.LocalDateTime;

public record SolicitacaoDocumentoResponse(
    Long id,
    Long alunoId,
    String alunoNome,
    String alunoCpf,
    Long cursoId,
    String cursoNome,
    TipoSolicitacaoDocumento tipo,
    StatusSolicitacaoDocumento status,
    String justificativaRecusa,
    String codigoAutenticidade,
    Double percentualFrequencia,
    String resumoNotas,
    LocalDateTime solicitadoEm,
    LocalDateTime analisadoEm
) {
    public static SolicitacaoDocumentoResponse fromEntity(SolicitacaoDocumento s, Double percentualFreq, String resumoNotas) {
        return new SolicitacaoDocumentoResponse(
            s.getId(), s.getAluno().getId(), s.getAluno().getNome(), s.getAluno().getCpf(),
            s.getCurso().getId(), s.getCurso().getNome(), s.getTipo(), s.getStatus(),
            s.getJustificativaRecusa(), s.getCodigoAutenticidade(), percentualFreq, resumoNotas,
            s.getSolicitadoEm(), s.getAnalisadoEm()
        );
    }
}