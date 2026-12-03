package com.espfor.demo.service;

import com.espfor.demo.dto.academico.AtualizarNotaRequest;
import com.espfor.demo.dto.academico.LancarNotaRequest;
import com.espfor.demo.dto.academico.NotaResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.MatriculaTurma;
import com.espfor.demo.model.Nota;
import com.espfor.demo.model.TipoAvaliacao;
import com.espfor.demo.model.Turma;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.EscalaTipo;
import com.espfor.demo.repository.MatriculaTurmaRepository;
import com.espfor.demo.repository.NotaRepository;
import com.espfor.demo.repository.TurmaRepository;
import com.espfor.demo.repository.UsuarioRepository;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotaService {

    private final TurmaRepository turmaRepository;
    private final MatriculaTurmaRepository matriculaTurmaRepository;
    private final NotaRepository notaRepository;
    private final UsuarioRepository usuarioRepository;

    private record ValorNotaValidado(Double valorNumerico, String conceito) {
    }

    @Transactional(readOnly = true)
    public List<NotaResponse> listarNotasDaTurma(Long professorId, Long turmaId, Long alunoId) {
        validarTurmaDoProfessor(professorId, turmaId);
        List<Nota> notas = alunoId != null
                ? notaRepository.findByTurmaIdAndAlunoIdOrderByLancadoEmAsc(turmaId, alunoId)
                : notaRepository.findByTurmaIdOrderByAlunoNomeAscLancadoEmAsc(turmaId);
        return notas.stream().map(NotaResponse::fromEntity).toList();
    }

    @Transactional
    public NotaResponse lancarNota(Long professorId, Long turmaId, LancarNotaRequest request) {
        Turma turma = validarTurmaDoProfessor(professorId, turmaId);
        TipoAvaliacao tipoAvaliacao = exigirTipoAvaliacaoConfigurado(turma);

        MatriculaTurma matricula = matriculaTurmaRepository.findByTurmaIdAndAlunoId(turmaId, request.alunoId())
                .orElseThrow(() -> new BusinessException("Aluno ID " + request.alunoId() + " nao esta matriculado nesta turma."));

        Usuario professor = usuarioRepository.findById(professorId)
                .orElseThrow(() -> new ResourceNotFoundException("Professor nao encontrado."));

        ValorNotaValidado validado = validarValorConformeTipo(tipoAvaliacao, request.valorNumerico(), request.conceito());

        Nota nota = Nota.builder()
                .turma(turma)
                .aluno(matricula.getAluno())
                .tipoAvaliacao(tipoAvaliacao)
                .descricaoAvaliacao(request.descricaoAvaliacao().trim())
                .valorNumerico(validado.valorNumerico())
                .conceito(validado.conceito())
                .observacao(trimOrNull(request.observacao()))
                .lancadoPor(professor)
                .build();

        Nota salva = notaRepository.save(nota);
        return NotaResponse.fromEntity(salva);
    }

    @Transactional
    public NotaResponse atualizarNota(Long professorId, Long turmaId, Long notaId, AtualizarNotaRequest request) {
        Turma turma = validarTurmaDoProfessor(professorId, turmaId);
        Nota nota = notaRepository.findWithDetalhesById(notaId)
                .filter(n -> n.getTurma().getId().equals(turmaId))
                .orElseThrow(() -> new ResourceNotFoundException("Nota nao encontrada para esta turma."));

        TipoAvaliacao tipoAvaliacao = turma.getTipoAvaliacao() != null
                ? turma.getTipoAvaliacao()
                : nota.getTipoAvaliacao();

        ValorNotaValidado validado = validarValorConformeTipo(tipoAvaliacao, request.valorNumerico(), request.conceito());

        nota.setTipoAvaliacao(tipoAvaliacao);
        nota.setDescricaoAvaliacao(request.descricaoAvaliacao().trim());
        nota.setValorNumerico(validado.valorNumerico());
        nota.setConceito(validado.conceito());
        nota.setObservacao(trimOrNull(request.observacao()));

        Nota atualizada = notaRepository.save(nota);
        return NotaResponse.fromEntity(atualizada);
    }

    @Transactional
    public void excluirNota(Long professorId, Long turmaId, Long notaId) {
        validarTurmaDoProfessor(professorId, turmaId);
        Nota nota = notaRepository.findWithDetalhesById(notaId)
                .filter(n -> n.getTurma().getId().equals(turmaId))
                .orElseThrow(() -> new ResourceNotFoundException("Nota nao encontrada para esta turma."));
        notaRepository.delete(nota);
        notaRepository.flush();
    }

    private Turma validarTurmaDoProfessor(Long professorId, Long turmaId) {
        Turma turma = turmaRepository.findWithDetalhesById(turmaId)
                .orElseThrow(() -> new ResourceNotFoundException("Turma nao encontrada."));
        if (turma.getProfessor() == null || !turma.getProfessor().getId().equals(professorId)) {
            throw new ForbiddenOperationException("Voce nao esta vinculado como professor desta turma.");
        }
        return turma;
    }

    private TipoAvaliacao exigirTipoAvaliacaoConfigurado(Turma turma) {
        if (turma.getTipoAvaliacao() == null) {
            throw new BusinessException("A turma nao possui um tipo de avaliacao configurado. Contate a coordenacao.");
        }
        return turma.getTipoAvaliacao();
    }

    private ValorNotaValidado validarValorConformeTipo(TipoAvaliacao tipo, Double valorNumerico, String conceitoBruto) {
        EscalaTipo escala = tipo.getEscalaTipo();
        String conceito = trimOrNull(conceitoBruto);

        return switch (escala) {
            case NUMERICA -> {
                if (valorNumerico == null || valorNumerico.isNaN() || valorNumerico.isInfinite()) {
                    throw new BusinessException("O tipo de avaliacao da turma exige um valor numerico valido.");
                }
                if (conceito != null) {
                    throw new BusinessException("Nao informe conceito para avaliacao de escala NUMERICA.");
                }
                if (tipo.getValorMinimo() != null && valorNumerico < tipo.getValorMinimo()) {
                    throw new BusinessException(
                            "A nota informada (" + valorNumerico + ") e menor que o minimo permitido (" + tipo.getValorMinimo() + ")."
                    );
                }
                if (tipo.getValorMaximo() != null && valorNumerico > tipo.getValorMaximo()) {
                    throw new BusinessException(
                            "A nota informada (" + valorNumerico + ") excede o maximo permitido (" + tipo.getValorMaximo() + ")."
                    );
                }
                yield new ValorNotaValidado(valorNumerico, null);
            }
            case CONCEITO -> {
                if (conceito == null) {
                    throw new BusinessException("O tipo de avaliacao da turma exige o preenchimento do conceito.");
                }
                if (valorNumerico != null) {
                    throw new BusinessException("Nao informe valor numerico para avaliacao por CONCEITO.");
                }
                yield new ValorNotaValidado(null, conceito);
            }
            case APTO_INAPTO -> {
                if (conceito == null) {
                    throw new BusinessException("O tipo de avaliacao da turma exige o conceito APTO ou INAPTO.");
                }
                if (valorNumerico != null) {
                    throw new BusinessException("Nao informe valor numerico para avaliacao APTO/INAPTO.");
                }
                String normalizado = conceito.toUpperCase(Locale.ROOT);
                if (!normalizado.equals("APTO") && !normalizado.equals("INAPTO")) {
                    throw new BusinessException("Valor invalido para escala APTO_INAPTO. Utilize APTO ou INAPTO.");
                }
                yield new ValorNotaValidado(null, normalizado);
            }
        };
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
