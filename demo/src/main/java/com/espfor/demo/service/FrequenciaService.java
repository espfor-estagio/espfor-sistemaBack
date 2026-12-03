package com.espfor.demo.service;

import com.espfor.demo.dto.academico.FrequenciaItemRequest;
import com.espfor.demo.dto.academico.FrequenciaResponse;
import com.espfor.demo.dto.academico.RegistrarFrequenciaLoteRequest;
import com.espfor.demo.dto.turma.MatriculaTurmaResponse;
import com.espfor.demo.dto.turma.TurmaResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.Frequencia;
import com.espfor.demo.model.MatriculaTurma;
import com.espfor.demo.model.Turma;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.repository.CursoRepository;
import com.espfor.demo.repository.FrequenciaRepository;
import com.espfor.demo.repository.MatriculaTurmaRepository;
import com.espfor.demo.repository.TurmaRepository;
import com.espfor.demo.repository.UsuarioRepository;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FrequenciaService {

    private final TurmaRepository turmaRepository;
    private final CursoRepository cursoRepository;
    private final MatriculaTurmaRepository matriculaTurmaRepository;
    private final FrequenciaRepository frequenciaRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    public List<TurmaResponse> listarTurmasDoProfessor(Long professorId, Long cursoId) {
        List<Turma> turmas;
        if (cursoId != null) {
            if (!cursoRepository.existsById(cursoId)) {
                throw new ResourceNotFoundException("Curso nao encontrado.");
            }
            turmas = turmaRepository.findByProfessorIdAndCursoIdOrderByDataInicioAscNomeAsc(professorId, cursoId);
        } else {
            turmas = turmaRepository.findByProfessorIdOrderByDataInicioDescNomeAsc(professorId);
        }
        return turmas.stream()
                .map(turma -> {
                    List<MatriculaTurmaResponse> alunos = matriculaTurmaRepository
                            .findByTurmaIdOrderByMatriculadoEmAsc(turma.getId())
                            .stream()
                            .map(MatriculaTurmaResponse::fromEntity)
                            .toList();
                    return TurmaResponse.fromEntity(turma, alunos);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FrequenciaResponse> listarFrequencias(Long professorId, Long turmaId, LocalDate dataAula) {
        validarTurmaDoProfessor(professorId, turmaId);
        List<Frequencia> lista = dataAula != null
                ? frequenciaRepository.findByTurmaIdAndDataAulaOrderByAlunoNomeAsc(turmaId, dataAula)
                : frequenciaRepository.findByTurmaIdOrderByDataAulaDescAlunoNomeAsc(turmaId);
        return lista.stream().map(FrequenciaResponse::fromEntity).toList();
    }

    @Transactional
    public List<FrequenciaResponse> registrarFrequenciaEmLote(
            Long professorId,
            Long turmaId,
            LocalDate dataQuery,
            RegistrarFrequenciaLoteRequest request
    ) {
        LocalDate dataAula = resolverDataAula(dataQuery, request.dataAula());
        Turma turma = validarTurmaDoProfessor(professorId, turmaId);
        Usuario professor = usuarioRepository.findById(professorId)
                .orElseThrow(() -> new ResourceNotFoundException("Professor nao encontrado."));

        Map<Long, MatriculaTurma> matriculasPorAluno = matriculaTurmaRepository
                .findByTurmaIdOrderByMatriculadoEmAsc(turmaId)
                .stream()
                .collect(Collectors.toMap(m -> m.getAluno().getId(), Function.identity()));

        Set<Long> alunosNoLote = new HashSet<>();
        for (FrequenciaItemRequest item : request.registros()) {
            if (!alunosNoLote.add(item.alunoId())) {
                throw new BusinessException("Aluno ID " + item.alunoId() + " informado em duplicidade no lote de frequencia.");
            }
            if (!matriculasPorAluno.containsKey(item.alunoId())) {
                throw new BusinessException("Aluno ID " + item.alunoId() + " nao esta matriculado nesta turma.");
            }
        }

        for (FrequenciaItemRequest item : request.registros()) {
            Usuario aluno = matriculasPorAluno.get(item.alunoId()).getAluno();
            String observacao = trimOrNull(item.observacao());

            Frequencia registro = frequenciaRepository
                    .findByTurmaIdAndAlunoIdAndDataAula(turmaId, item.alunoId(), dataAula)
                    .map(existente -> {
                        existente.setPresente(item.presente());
                        existente.setObservacao(observacao);
                        existente.setRegistradoPor(professor);
                        return existente;
                    })
                    .orElseGet(() -> Frequencia.builder()
                            .turma(turma)
                            .aluno(aluno)
                            .dataAula(dataAula)
                            .presente(item.presente())
                            .observacao(observacao)
                            .registradoPor(professor)
                            .build());

            frequenciaRepository.save(registro);
        }
        frequenciaRepository.flush();

        return frequenciaRepository.findByTurmaIdAndDataAulaOrderByAlunoNomeAsc(turmaId, dataAula)
                .stream()
                .map(FrequenciaResponse::fromEntity)
                .toList();
    }

    private Turma validarTurmaDoProfessor(Long professorId, Long turmaId) {
        Turma turma = turmaRepository.findWithDetalhesById(turmaId)
                .orElseThrow(() -> new ResourceNotFoundException("Turma nao encontrada."));
        if (turma.getProfessor() == null || !turma.getProfessor().getId().equals(professorId)) {
            throw new ForbiddenOperationException("Voce nao esta vinculado como professor desta turma.");
        }
        return turma;
    }

    private LocalDate resolverDataAula(LocalDate dataQuery, LocalDate dataBody) {
        if (dataQuery != null && dataBody != null && !dataQuery.equals(dataBody)) {
            throw new BusinessException("A data informada na query diverge da data enviada no corpo da requisicao.");
        }
        LocalDate resolvida = dataQuery != null ? dataQuery : dataBody;
        if (resolvida == null) {
            throw new BusinessException("A data da aula e obrigatoria.");
        }
        return resolvida;
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
