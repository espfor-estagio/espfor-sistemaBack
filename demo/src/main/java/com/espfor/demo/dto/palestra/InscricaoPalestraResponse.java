package com.espfor.demo.dto.palestra;

import com.espfor.demo.model.InscricaoPalestra;
import com.espfor.demo.model.enums.StatusPresencaPalestra;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record InscricaoPalestraResponse(
        Long id,
        Long palestraId,
        String palestraTitulo,
        LocalDate dataEvento,
        LocalTime horarioInicio,
        LocalTime horarioFim,
        String localOuLink,
        Long alunoId,
        String alunoNome,
        String alunoEmail,
        String cpfAluno,
        Long unidadeSaudeId,
        String unidadeSaudeNome,
        StatusPresencaPalestra statusPresenca,
        Boolean confirmadoViaPin,
        LocalDateTime confirmadoEm,
        Long validadoManualmentePorId,
        String validadoManualmentePorNome,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static InscricaoPalestraResponse fromEntity(InscricaoPalestra inscricao) {
        return new InscricaoPalestraResponse(
                inscricao.getId(),
                inscricao.getPalestra().getId(),
                inscricao.getPalestra().getTitulo(),
                inscricao.getPalestra().getDataEvento(),
                inscricao.getPalestra().getHorarioInicio(),
                inscricao.getPalestra().getHorarioFim(),
                inscricao.getPalestra().getLocalOuLink(),
                inscricao.getAluno().getId(),
                inscricao.getAluno().getNome(),
                inscricao.getAluno().getEmail(),
                inscricao.getCpfAluno(),
                inscricao.getUnidadeSaude().getId(),
                inscricao.getUnidadeSaude().getNome(),
                inscricao.getStatusPresenca(),
                inscricao.getConfirmadoViaPin(),
                inscricao.getConfirmadoEm(),
                inscricao.getValidadoManualmentePor() != null ? inscricao.getValidadoManualmentePor().getId() : null,
                inscricao.getValidadoManualmentePor() != null ? inscricao.getValidadoManualmentePor().getNome() : null,
                inscricao.getCriadoEm(),
                inscricao.getAtualizadoEm()
        );
    }
}
