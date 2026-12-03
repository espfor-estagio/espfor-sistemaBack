package com.espfor.demo.service;

import com.espfor.demo.dto.inscricao.InscricaoCursoResponse;
import com.espfor.demo.dto.inscricao.RecusarInscricaoRequest;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ConflictException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.Curso;
import com.espfor.demo.model.InscricaoCurso;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.model.enums.StatusDocumento;
import com.espfor.demo.model.enums.StatusInscricaoCurso;
import com.espfor.demo.repository.CursoRepository;
import com.espfor.demo.repository.DocumentoIdentificacaoRepository;
import com.espfor.demo.repository.InscricaoCursoRepository;
import com.espfor.demo.repository.UsuarioRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InscricaoCursoService {

    private final InscricaoCursoRepository inscricaoRepository;
    private final CursoRepository cursoRepository;
    private final UsuarioRepository usuarioRepository;
    private final DocumentoIdentificacaoRepository documentoRepository;
    private final AuditService auditService;

    @Transactional
    public InscricaoCursoResponse solicitarInscricao(Long alunoId, Long cursoId) {
        Usuario aluno = usuarioRepository.findById(alunoId)
                .orElseThrow(() -> new ResourceNotFoundException("Aluno nao encontrado."));
        Curso curso = cursoRepository.findWithProjetoById(cursoId)
                .orElseThrow(() -> new ResourceNotFoundException("Curso nao encontrado."));

        if (!Boolean.TRUE.equals(curso.getAtivo())) {
            throw new BusinessException("Nao e possivel se inscrever em um curso inativo.");
        }
        if (!curso.isInscricoesAbertasEm(LocalDate.now())) {
            throw new BusinessException("O periodo de inscricoes para este curso nao esta aberto.");
        }
        if (inscricaoRepository.existsByCursoIdAndAlunoId(cursoId, alunoId)) {
            throw new ConflictException("Voce ja possui uma solicitacao de inscricao neste curso.");
        }

        InscricaoCurso inscricao = InscricaoCurso.builder()
                .curso(curso)
                .aluno(aluno)
                .status(StatusInscricaoCurso.PENDENTE)
                .build();

        InscricaoCurso salva = inscricaoRepository.save(inscricao);
        boolean docValidado = documentoRepository.existsByAlunoIdAndStatus(alunoId, StatusDocumento.VALIDADO);
        return InscricaoCursoResponse.fromEntity(salva, docValidado);
    }

    @Transactional(readOnly = true)
    public List<InscricaoCursoResponse> listarMinhasInscricoes(Long alunoId) {
        boolean docValidado = documentoRepository.existsByAlunoIdAndStatus(alunoId, StatusDocumento.VALIDADO);
        return inscricaoRepository.findByAlunoIdOrderByCriadoEmDesc(alunoId)
                .stream()
                .map(i -> InscricaoCursoResponse.fromEntity(i, docValidado))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InscricaoCursoResponse> listarParaSecretaria(Long cursoId, StatusInscricaoCurso status) {
        List<InscricaoCurso> lista;
        if (cursoId != null && status != null) {
            lista = inscricaoRepository.findByCursoIdAndStatusOrderByCriadoEmAsc(cursoId, status);
        } else if (cursoId != null) {
            lista = inscricaoRepository.findByCursoIdOrderByCriadoEmAsc(cursoId);
        } else if (status != null) {
            lista = inscricaoRepository.findByStatusOrderByCriadoEmAsc(status);
        } else {
            lista = inscricaoRepository.findAllByOrderByCriadoEmDesc();
        }

        Map<Long, Boolean> docValidadoCache = new HashMap<>();
        return lista.stream()
                .map(i -> {
                    Long alunoId = i.getAluno().getId();
                    boolean docValidado = docValidadoCache.computeIfAbsent(
                            alunoId,
                            id -> documentoRepository.existsByAlunoIdAndStatus(id, StatusDocumento.VALIDADO)
                    );
                    return InscricaoCursoResponse.fromEntity(i, docValidado);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public InscricaoCursoResponse buscarPorId(Long inscricaoId) {
        InscricaoCurso inscricao = inscricaoRepository.findWithDetalhesById(inscricaoId)
                .orElseThrow(() -> new ResourceNotFoundException("Inscricao nao encontrada."));
        boolean docValidado = documentoRepository.existsByAlunoIdAndStatus(
                inscricao.getAluno().getId(), StatusDocumento.VALIDADO
        );
        return InscricaoCursoResponse.fromEntity(inscricao, docValidado);
    }

    @Transactional
    public InscricaoCursoResponse aprovar(Long atorId, Long inscricaoId) {
        Usuario ator = usuarioRepository.findById(atorId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
        InscricaoCurso inscricao = inscricaoRepository.findWithDetalhesById(inscricaoId)
                .orElseThrow(() -> new ResourceNotFoundException("Inscricao nao encontrada."));

        if (inscricao.getStatus() != StatusInscricaoCurso.PENDENTE) {
            throw new BusinessException("A inscricao nao esta com status PENDENTE (status atual: " + inscricao.getStatus() + ").");
        }

        Long alunoId = inscricao.getAluno().getId();
        boolean docValidado = documentoRepository.existsByAlunoIdAndStatus(alunoId, StatusDocumento.VALIDADO);
        if (!docValidado) {
            throw new BusinessException("O aluno nao possui documento de identificacao validado para aprovacao da inscricao.");
        }

        Curso curso = inscricao.getCurso();
        long aprovadas = inscricaoRepository.countByCursoIdAndStatus(curso.getId(), StatusInscricaoCurso.APROVADA);
        if (aprovadas >= curso.getQuantidadeVagas()) {
            throw new BusinessException("Limite de vagas do curso atingido (" + curso.getQuantidadeVagas() + ").");
        }

        inscricao.setStatus(StatusInscricaoCurso.APROVADA);
        inscricao.setJustificativaRecusa(null);
        inscricao.setAnalisadoPor(ator);
        inscricao.setAnalisadoEm(LocalDateTime.now().withNano(0));

        InscricaoCurso salva = inscricaoRepository.save(inscricao);
        auditService.registrar(
                ator,
                AcaoAuditoria.APROVACAO_INSCRICAO_CURSO,
                "InscricaoCurso",
                salva.getId(),
                "Inscricao aprovada para " + salva.getAluno().getEmail() + " no curso " + curso.getNome()
        );
        return InscricaoCursoResponse.fromEntity(salva, true);
    }

    @Transactional
    public InscricaoCursoResponse recusar(Long atorId, Long inscricaoId, RecusarInscricaoRequest request) {
        Usuario ator = usuarioRepository.findById(atorId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
        InscricaoCurso inscricao = inscricaoRepository.findWithDetalhesById(inscricaoId)
                .orElseThrow(() -> new ResourceNotFoundException("Inscricao nao encontrada."));

        if (inscricao.getStatus() != StatusInscricaoCurso.PENDENTE) {
            throw new BusinessException("A inscricao nao esta com status PENDENTE (status atual: " + inscricao.getStatus() + ").");
        }

        String justificativa = (request != null && request.justificativa() != null && !request.justificativa().isBlank())
                ? request.justificativa().trim()
                : null;

        inscricao.setStatus(StatusInscricaoCurso.RECUSADA);
        inscricao.setJustificativaRecusa(justificativa);
        inscricao.setAnalisadoPor(ator);
        inscricao.setAnalisadoEm(LocalDateTime.now().withNano(0));

        InscricaoCurso salva = inscricaoRepository.save(inscricao);
        String detalhe = "Inscricao recusada para " + salva.getAluno().getEmail() + " no curso " + salva.getCurso().getNome()
                + (justificativa != null ? ". Justificativa: " + justificativa : "");
        auditService.registrar(
                ator,
                AcaoAuditoria.RECUSA_INSCRICAO_CURSO,
                "InscricaoCurso",
                salva.getId(),
                detalhe
        );
        boolean docValidado = documentoRepository.existsByAlunoIdAndStatus(salva.getAluno().getId(), StatusDocumento.VALIDADO);
        return InscricaoCursoResponse.fromEntity(salva, docValidado);
    }
}
