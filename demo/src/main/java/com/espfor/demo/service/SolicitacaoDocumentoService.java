package com.espfor.demo.service;

import com.espfor.demo.dto.documento.*;
import com.espfor.demo.model.*;
import com.espfor.demo.model.enums.*;
import com.espfor.demo.repository.*;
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
        Curso curso = cursoRepo.findById(req.cursoId()).orElseThrow();
        Turma turma = req.turmaId() != null ? turmaRepo.findById(req.turmaId()).orElse(null) : null;
        SolicitacaoDocumento s = repo.save(SolicitacaoDocumento.builder()
            .aluno(aluno)
            .curso(curso)
            .turma(turma)
            .tipo(req.tipo())
            .status(StatusSolicitacaoDocumento.PENDENTE)
            .solicitadoEm(LocalDateTime.now())
            .build());
        return toResponse(s);
    }

    @Transactional
    public SolicitacaoDocumentoResponse aprovar(Long id, AprovarSolicitacaoDocumentoRequest req, Usuario secretaria) {
        SolicitacaoDocumento s = repo.findWithDetalhesById(id).orElseThrow();
        ModeloDocumento modelo = modeloRepo.findById(req.modeloId()).orElseThrow();
        String codigo = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Map<String, String> dados = Map.of(
            "NOME_ALUNO", s.getAluno().getNome(),
            "CPF", s.getAluno().getCpf(),
            "CURSO", s.getCurso().getNome(),
            "CARGA_HORARIA", String.valueOf(s.getCurso().getCargaHoraria()),
            "PERIODO", s.getCurso().getDataInicio() + " a " + s.getCurso().getDataFim(),
            "CODIGO_VALIDACAO", codigo
        );

        String path = pdfService.gerarESalvarPdf(modelo.getConteudoHtml(), dados, "documentos-cursos", s.getTipo() + "_" + s.getId() + ".pdf");
        s.setStatus(StatusSolicitacaoDocumento.APROVADA);
        s.setModelo(modelo);
        s.setArquivoPdfPath(path);
        s.setCodigoAutenticidade(codigo);
        s.setAnalisadoPor(secretaria);
        s.setAnalisadoEm(LocalDateTime.now());

        auditService.registrar(secretaria, AcaoAuditoria.EMISSAO_CERTIFICADO, "SolicitacaoDocumento", s.getId(), "Emitido para " + s.getAluno().getNome());
        notifService.criar(s.getAluno(), s.getTipo() + " Disponível", "Seu documento do curso " + s.getCurso().getNome() + " foi aprovado.",
            TipoNotificacao.DOCUMENTO_APROVADO, "SOLICITACAO_DOCUMENTO", s.getId(), secretaria);
        return toResponse(s);
    }

    @Transactional
    public SolicitacaoDocumentoResponse recusar(Long id, RecusarSolicitacaoDocumentoRequest req, Usuario secretaria) {
        SolicitacaoDocumento s = repo.findWithDetalhesById(id).orElseThrow();
        s.setStatus(StatusSolicitacaoDocumento.RECUSADA);
        s.setJustificativaRecusa(req.justificativaRecusa());
        s.setAnalisadoPor(secretaria);
        s.setAnalisadoEm(LocalDateTime.now());

        auditService.registrar(secretaria, AcaoAuditoria.RECUSA_DOCUMENTO, "SolicitacaoDocumento", s.getId(), req.justificativaRecusa());
        notifService.criar(s.getAluno(), "Solicitação Recusada", "Motivo: " + req.justificativaRecusa(),
            TipoNotificacao.DOCUMENTO_RECUSADO, null, null, secretaria);
        return toResponse(s);
    }

    public List<SolicitacaoDocumentoResponse> listarTodas() {
        return repo.findAllByOrderBySolicitadoEmDesc().stream().map(this::toResponse).toList();
    }

    public List<SolicitacaoDocumentoResponse> listarDoAluno(Long alunoId) {
        return repo.findByAlunoIdOrderBySolicitadoEmDesc(alunoId).stream().map(this::toResponse).toList();
    }

    public SolicitacaoDocumento buscarParaDownload(Long id, Usuario user) {
        SolicitacaoDocumento s = repo.findWithDetalhesById(id).orElseThrow();
        boolean dono = s.getAluno().getId().equals(user.getId());
        boolean staff = List.of(PerfilUsuario.SECRETARIA, PerfilUsuario.ADMIN, PerfilUsuario.COORDENADOR).contains(user.getPerfil());
        if (!dono && !staff) throw new SecurityException("Acesso negado");
        if (s.getStatus() != StatusSolicitacaoDocumento.APROVADA || s.getArquivoPdfPath() == null) {
            throw new IllegalStateException("PDF indisponível");
        }
        return s;
    }

    private SolicitacaoDocumentoResponse toResponse(SolicitacaoDocumento s) {
        var freqs = freqRepo.findByAlunoIdAndTurmaCursoId(s.getAluno().getId(), s.getCurso().getId());
        double perc = freqs.isEmpty() ? 0.0 : (freqs.stream().filter(f -> Boolean.TRUE.equals(f.getPresente())).count() * 100.0) / freqs.size();
        String notas = notaRepo.findByAlunoIdAndTurmaCursoId(s.getAluno().getId(), s.getCurso().getId()).stream()
            .map(n -> n.getDescricaoAvaliacao() + ": " + (n.getValorNumerico() != null ? n.getValorNumerico() : n.getConceito()))
            .collect(Collectors.joining("; "));
        return SolicitacaoDocumentoResponse.fromEntity(s, Math.round(perc * 10.0) / 10.0, notas);
    }
}