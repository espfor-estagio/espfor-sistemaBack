package com.espfor.demo.dto.documento;

import com.espfor.demo.model.DocumentoIdentificacao;
import com.espfor.demo.model.enums.StatusDocumento;
import com.espfor.demo.model.enums.TipoDocumentoIdentificacao;
import java.time.LocalDateTime;

public record DocumentoIdentificacaoResponse(
        Long id,
        Long alunoId,
        String alunoNome,
        String alunoEmail,
        String alunoCpf,
        TipoDocumentoIdentificacao tipo,
        String nomeOriginal,
        String contentType,
        StatusDocumento status,
        String justificativaRecusa,
        Long analisadoPorId,
        String analisadoPorNome,
        LocalDateTime analisadoEm,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static DocumentoIdentificacaoResponse fromEntity(DocumentoIdentificacao doc) {
        return new DocumentoIdentificacaoResponse(
                doc.getId(),
                doc.getAluno().getId(),
                doc.getAluno().getNome(),
                doc.getAluno().getEmail(),
                doc.getAluno().getCpf(),
                doc.getTipo(),
                doc.getNomeOriginal(),
                doc.getContentType(),
                doc.getStatus(),
                doc.getJustificativaRecusa(),
                doc.getAnalisadoPor() != null ? doc.getAnalisadoPor().getId() : null,
                doc.getAnalisadoPor() != null ? doc.getAnalisadoPor().getNome() : null,
                doc.getAnalisadoEm(),
                doc.getCriadoEm(),
                doc.getAtualizadoEm()
        );
    }
}
