package com.espfor.demo.service;

import com.espfor.demo.dto.documento.AprovarSolicitacaoDocumentoRequest;
import com.espfor.demo.dto.documento.CriarSolicitacaoDocumentoRequest;
import com.espfor.demo.dto.documento.RecusarSolicitacaoDocumentoRequest;
import com.espfor.demo.dto.documento.SolicitacaoDocumentoResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.Curso;
import com.espfor.demo.model.ModeloDocumento;
import com.espfor.demo.model.SolicitacaoDocumento;
import com.espfor.demo.model.Turma;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusSolicitacaoDocumento;
import com.espfor.demo.model.enums.TipoNotificacao;
import com.espfor.demo.repository.CursoRepository;
import com.espfor.demo.repository.FrequenciaRepository;
import com.espfor.demo.repository.ModeloDocumentoRepository;
import com.espfor.demo.repository.NotaRepository;
import com.espfor.demo.repository.SolicitacaoDocumentoRepository;
import com.espfor.demo.repository.TurmaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SolicitacaoDocumentoService {

    private final SolicitacaoDocumentoRepository repo;
    private final CursoRepository cursoRepo;
    private final TurmaRepository turmaRepo;
    private final ModeloDocumentoRepository modeloRepo;
    private final FrequenciaRepository freqRepo;
    private final NotaRepository notaRepo;
    private final PdfGeneratorService pdfService;
    private final NotificacaoService notifService;
    private final AuditService auditService;

    @Transactional
    public SolicitacaoDocumentoResponse solicitar(CriarSolicitacaoDocumentoRequest req, Usuario aluno) {
        Curso curso = cursoRepo.findById(req.cursoId())
                .orElseThrow(() -> new ResourceNotFoundException("Curso nao encontrado."));
        Turma turma = null;
        if (req.turmaId() != null) {
            turma = turmaRepo.findById(req.turmaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Turma nao encontrada."));
            if (!turma.getCurso().getId().equals(curso.getId())) {
                throw new BusinessException("A turma informada nao pertence ao curso selecionado.");
            }
        }
        SolicitacaoDocumento s = repo.save(SolicitacaoDocumento.builder()
                .aluno(aluno)
                .curso(curso)
                .turma(turma)
                .tipo(req.tipo())
                .status(StatusSolicitacaoDocumento.PENDENTE)
                .solicitadoEm(LocalDateTime.now().withNano(0))
                .build());
        return toResponse(s);
    }

    @Transactional
    public SolicitacaoDocumentoResponse aprovar(Long id, AprovarSolicitacaoDocumentoRequest req, Usuario secretaria) {
        SolicitacaoDocumento s = repo.findWithDetalhesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitacao de documento nao encontrada."));
        if (s.getStatus() != StatusSolicitacaoDocumento.PENDENTE) {
            throw new BusinessException("A solicitacao nao esta PENDENTE (status atual: " + s.getStatus() + ").");
        }
        ModeloDocumento modelo = modeloRepo.findById(req.modeloId())
                .orElseThrow(() -> new ResourceNotFoundException("Modelo de documento nao encontrado."));
        String codigo = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Map<String, String> dados = Map.of(
                "NOME_ALUNO", s.getAluno().getNome(),
                "CPF", s.getAluno().getCpf(),
                "CURSO", s.getCurso().getNome(),
                "CARGA_HORARIA", String.valueOf(s.getCurso().getCargaHoraria()),
                "PERIODO", s.getCurso().getDataInicio() + " a " + s.getCurso().getDataFim(),
                "CODIGO_VALIDACAO", codigo
        );

        String path = pdfService.gerarESalvarPdf(
                modelo.getConteudoHtml(),
                dados,
                "documentos-cursos",
                s.getTipo() + "_" + s.getId() + ".pdf"
        );
        s.setStatus(StatusSolicitacaoDocumento.APROVADA);
        s.setJustificativaRecusa(null);
        s.setModelo(modelo);
        s.setArquivoPdfPath(path);
        s.setCodigoAutenticidade(codigo);
        s.setAnalisadoPor(secretaria);
        s.setAnalisadoEm(LocalDateTime.now().withNano(0));

        SolicitacaoDocumento salva = repo.save(s);
        auditService.registrar(
                secretaria,
                AcaoAuditoria.EMISSAO_CERTIFICADO_CURSO,
                "SolicitacaoDocumento",
                salva.getId(),
                salva.getTipo() + " emitido para " + salva.getAluno().getNome() + " (curso: " + salva.getCurso().getNome() + ")"
        );
        notifService.criar(
                salva.getAluno(),
                salva.getTipo() + " Disponivel",
                "Seu documento do curso " + salva.getCurso().getNome() + " foi aprovado.",
                TipoNotificacao.DOCUMENTO_APROVADO,
                "SOLICITACAO_DOCUMENTO",
                salva.getId(),
                secretaria
        );
        return toResponse(salva);
    }

    @Transactional
    public SolicitacaoDocumentoResponse recusar(Long id, RecusarSolicitacaoDocumentoRequest req, Usuario secretaria) {
        SolicitacaoDocumento s = repo.findWithDetalhesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitacao de documento nao encontrada."));
        if (s.getStatus() != StatusSolicitacaoDocumento.PENDENTE) {
            throw new BusinessException("A solicitacao nao esta PENDENTE (status atual: " + s.getStatus() + ").");
        }
        String justificativa = req.justificativaRecusa().trim();
        s.setStatus(StatusSolicitacaoDocumento.RECUSADA);
        s.setJustificativaRecusa(justificativa);
        s.setAnalisadoPor(secretaria);
        s.setAnalisadoEm(LocalDateTime.now().withNano(0));

        SolicitacaoDocumento salva = repo.save(s);
        auditService.registrar(
                secretaria,
                AcaoAuditoria.RECUSA_DOCUMENTO,
                "SolicitacaoDocumento",
                salva.getId(),
                "Solicitacao recusada para " + salva.getAluno().getNome() + ". Motivo: " + justificativa
        );
        notifService.criar(
                salva.getAluno(),
                "Solicitacao Recusada",
                "Motivo: " + justificativa,
                TipoNotificacao.DOCUMENTO_RECUSADO,
                null,
                null,
                secretaria
        );
        return toResponse(salva);
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoDocumentoResponse> listarTodas() {
        return repo.findAllByOrderBySolicitadoEmDesc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoDocumentoResponse> listarDoAluno(Long alunoId) {
        return repo.findByAlunoIdOrderBySolicitadoEmDesc(alunoId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SolicitacaoDocumento buscarParaDownload(Long id, Usuario user) {
        SolicitacaoDocumento s = repo.findWithDetalhesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitacao de documento nao encontrada."));
        boolean dono = s.getAluno().getId().equals(user.getId());
        boolean staff = List.of(PerfilUsuario.SECRETARIA, PerfilUsuario.ADMIN, PerfilUsuario.COORDENADOR)
                .contains(user.getPerfil());
        if (!dono && !staff) {
            throw new ForbiddenOperationException("Acesso negado ao documento solicitado.");
        }
        if (s.getStatus() != StatusSolicitacaoDocumento.APROVADA || s.getArquivoPdfPath() == null) {
            throw new BusinessException("PDF indisponivel para esta solicitacao.");
        }
        return s;
    }

    private SolicitacaoDocumentoResponse toResponse(SolicitacaoDocumento s) {
        var freqs = freqRepo.findByAlunoIdAndTurmaCursoId(s.getAluno().getId(), s.getCurso().getId());
        double perc = freqs.isEmpty()
                ? 0.0
                : (freqs.stream().filter(f -> Boolean.TRUE.equals(f.getPresente())).count() * 100.0) / freqs.size();
        String notas = notaRepo.findByAlunoIdAndTurmaCursoId(s.getAluno().getId(), s.getCurso().getId()).stream()
                .map(n -> n.getDescricaoAvaliacao() + ": " + (n.getValorNumerico() != null ? n.getValorNumerico() : n.getConceito()))
                .collect(Collectors.joining("; "));
        return SolicitacaoDocumentoResponse.fromEntity(s, Math.round(perc * 10.0) / 10.0, notas);
    }
}
