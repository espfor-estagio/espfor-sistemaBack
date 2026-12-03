package com.espfor.demo.service;

import com.espfor.demo.dto.academico.DesempenhoFrequenciaItemResponse;
import com.espfor.demo.dto.academico.DesempenhoNotaItemResponse;
import com.espfor.demo.dto.academico.DesempenhoTurmaResponse;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.Curso;
import com.espfor.demo.model.Frequencia;
import com.espfor.demo.model.MatriculaTurma;
import com.espfor.demo.model.Nota;
import com.espfor.demo.model.TipoAvaliacao;
import com.espfor.demo.model.Turma;
import com.espfor.demo.repository.FrequenciaRepository;
import com.espfor.demo.repository.MatriculaTurmaRepository;
import com.espfor.demo.repository.NotaRepository;
import com.espfor.demo.repository.TurmaRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DesempenhoAcademicoService {

    private final MatriculaTurmaRepository matriculaTurmaRepository;
    private final TurmaRepository turmaRepository;
    private final FrequenciaRepository frequenciaRepository;
    private final NotaRepository notaRepository;

    @Transactional(readOnly = true)
    public List<DesempenhoTurmaResponse> consultarDesempenhoDoAluno(Long alunoId, Long cursoId, Long turmaId) {
        if (turmaId != null) {
            if (!turmaRepository.existsById(turmaId)) {
                throw new ResourceNotFoundException("Turma nao encontrada.");
            }
            MatriculaTurma matricula = matriculaTurmaRepository
                    .findWithDetalhesByAlunoIdAndTurmaId(alunoId, turmaId)
                    .orElseThrow(() -> new ForbiddenOperationException("Acesso negado: voce nao esta matriculado nesta turma."));
            return List.of(montarDesempenhoDaMatricula(matricula));
        }

        List<MatriculaTurma> matriculas = cursoId != null
                ? matriculaTurmaRepository.findByAlunoIdAndTurmaCursoIdOrderByMatriculadoEmDesc(alunoId, cursoId)
                : matriculaTurmaRepository.findByAlunoIdOrderByMatriculadoEmDesc(alunoId);

        return matriculas.stream()
                .map(this::montarDesempenhoDaMatricula)
                .toList();
    }

    @Transactional(readOnly = true)
    public DesempenhoTurmaResponse calcularDesempenhoAlunoNaTurma(Long turmaId, Long alunoId) {
        MatriculaTurma matricula = matriculaTurmaRepository
                .findWithDetalhesByAlunoIdAndTurmaId(alunoId, turmaId)
                .orElseThrow(() -> new ResourceNotFoundException("Matricula do aluno nesta turma nao encontrada."));
        return montarDesempenhoDaMatricula(matricula);
    }

    private DesempenhoTurmaResponse montarDesempenhoDaMatricula(MatriculaTurma matricula) {
        Turma turma = matricula.getTurma();
        Curso curso = turma.getCurso();
        TipoAvaliacao tipoAvaliacao = turma.getTipoAvaliacao();
        Long alunoId = matricula.getAluno().getId();

        List<Frequencia> frequencias = frequenciaRepository
                .findByTurmaIdAndAlunoIdOrderByDataAulaAsc(turma.getId(), alunoId);
        List<Nota> notas = notaRepository
                .findByTurmaIdAndAlunoIdOrderByLancadoEmAsc(turma.getId(), alunoId);

        int totalAulas = frequencias.size();
        int totalPresencas = (int) frequencias.stream()
                .filter(f -> Boolean.TRUE.equals(f.getPresente()))
                .count();
        int totalFaltas = totalAulas - totalPresencas;
        double percentualFrequencia = totalAulas == 0
                ? 0.0
                : arredondar((totalPresencas * 100.0) / totalAulas);

        List<Double> valoresNumericos = notas.stream()
                .map(Nota::getValorNumerico)
                .filter(v -> v != null)
                .toList();
        Double mediaNumerica = valoresNumericos.isEmpty()
                ? null
                : arredondar(valoresNumericos.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));

        LocalDate hoje = LocalDate.now();
        boolean emAndamento = !hoje.isBefore(turma.getDataInicio()) && !hoje.isAfter(turma.getDataFim());

        return new DesempenhoTurmaResponse(
                curso.getId(),
                curso.getNome(),
                curso.getCargaHoraria(),
                turma.getId(),
                turma.getNome(),
                turma.getProfessor() != null ? turma.getProfessor().getNome() : null,
                turma.getDataInicio(),
                turma.getDataFim(),
                emAndamento,
                tipoAvaliacao != null ? tipoAvaliacao.getId() : null,
                tipoAvaliacao != null ? tipoAvaliacao.getNome() : null,
                tipoAvaliacao != null ? tipoAvaliacao.getEscalaTipo() : null,
                totalAulas,
                totalPresencas,
                totalFaltas,
                percentualFrequencia,
                mediaNumerica,
                frequencias.stream().map(DesempenhoFrequenciaItemResponse::fromEntity).toList(),
                notas.stream().map(DesempenhoNotaItemResponse::fromEntity).toList()
        );
    }

    private double arredondar(double valor) {
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
