package com.espfor.demo.service;

import com.espfor.demo.dto.documento.DocumentoIdentificacaoResponse;
import com.espfor.demo.dto.documento.RecusarDocumentoRequest;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.DocumentoIdentificacao;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.model.enums.StatusDocumento;
import com.espfor.demo.model.enums.TipoDocumentoIdentificacao;
import com.espfor.demo.repository.DocumentoIdentificacaoRepository;
import com.espfor.demo.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class DocumentoIdentificacaoService {

    private static final long MAX_DOCUMENT_BYTES = 10L * 1024 * 1024;

    private final DocumentoIdentificacaoRepository documentoRepository;
    private final UsuarioRepository usuarioRepository;
    private final FileStorageService fileStorageService;
    private final AuditService auditService;

    public record ArquivoDocumento(Resource resource, String contentType, String nomeOriginal) {
    }

    @Transactional
    public DocumentoIdentificacaoResponse enviarDocumento(
            Long alunoId,
            TipoDocumentoIdentificacao tipo,
            MultipartFile arquivo
    ) {
        Usuario aluno = usuarioRepository.findById(alunoId)
                .orElseThrow(() -> new ResourceNotFoundException("Aluno nao encontrado."));

        String path = armazenarArquivo(alunoId, arquivo);
        String nomeOriginal = extrairNomeOriginal(arquivo);
        String contentType = resolverContentType(arquivo, path);

        DocumentoIdentificacao doc = DocumentoIdentificacao.builder()
                .aluno(aluno)
                .tipo(tipo)
                .arquivoPath(path)
                .nomeOriginal(nomeOriginal)
                .contentType(contentType)
                .status(StatusDocumento.PENDENTE)
                .build();

        DocumentoIdentificacao salvo = documentoRepository.save(doc);
        auditService.registrar(
                aluno,
                AcaoAuditoria.ENVIO_DOCUMENTO_IDENTIFICACAO,
                "DocumentoIdentificacao",
                salvo.getId(),
                "Documento " + tipo + " enviado pelo aluno " + aluno.getEmail()
        );
        return DocumentoIdentificacaoResponse.fromEntity(salvo);
    }

    @Transactional
    public DocumentoIdentificacaoResponse reenviarDocumentoRecusado(
            Long alunoId,
            Long documentoId,
            TipoDocumentoIdentificacao tipo,
            MultipartFile arquivo
    ) {
        Usuario aluno = usuarioRepository.findById(alunoId)
                .orElseThrow(() -> new ResourceNotFoundException("Aluno nao encontrado."));
        DocumentoIdentificacao doc = documentoRepository.findWithDetalhesById(documentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Documento de identificacao nao encontrado."));

        if (!doc.getAluno().getId().equals(alunoId)) {
            throw new ForbiddenOperationException("Voce nao tem permissao para alterar este documento.");
        }
        if (doc.getStatus() != StatusDocumento.RECUSADO) {
            throw new BusinessException("Apenas documentos com status RECUSADO podem ser reenviados por esta rota.");
        }

        String antigoPath = doc.getArquivoPath();
        String novoPath = armazenarArquivo(alunoId, arquivo);
        String nomeOriginal = extrairNomeOriginal(arquivo);
        String contentType = resolverContentType(arquivo, novoPath);

        if (tipo != null) {
            doc.setTipo(tipo);
        }
        doc.setArquivoPath(novoPath);
        doc.setNomeOriginal(nomeOriginal);
        doc.setContentType(contentType);
        doc.setStatus(StatusDocumento.PENDENTE);
        doc.setJustificativaRecusa(null);
        doc.setAnalisadoPor(null);
        doc.setAnalisadoEm(null);

        DocumentoIdentificacao salvo = documentoRepository.save(doc);
        fileStorageService.deleteQuietly(antigoPath);

        auditService.registrar(
                aluno,
                AcaoAuditoria.ENVIO_DOCUMENTO_IDENTIFICACAO,
                "DocumentoIdentificacao",
                salvo.getId(),
                "Documento " + salvo.getTipo() + " reenviado pelo aluno " + aluno.getEmail()
        );
        return DocumentoIdentificacaoResponse.fromEntity(salvo);
    }

    @Transactional(readOnly = true)
    public List<DocumentoIdentificacaoResponse> listarMeusDocumentos(Long alunoId) {
        return documentoRepository.findByAlunoIdOrderByCriadoEmDesc(alunoId)
                .stream()
                .map(DocumentoIdentificacaoResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ArquivoDocumento carregarMeuArquivo(Long alunoId, Long documentoId) {
        DocumentoIdentificacao doc = documentoRepository.findWithDetalhesById(documentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Documento de identificacao nao encontrado."));
        if (!doc.getAluno().getId().equals(alunoId)) {
            throw new ForbiddenOperationException("Voce nao tem permissao para acessar este documento.");
        }
        return carregarArquivo(doc);
    }

    @Transactional(readOnly = true)
    public List<DocumentoIdentificacaoResponse> listarParaAnalise(StatusDocumento status, Long alunoId) {
        List<DocumentoIdentificacao> encontrados;
        if (alunoId != null && status != null) {
            encontrados = documentoRepository.findByAlunoIdAndStatusOrderByCriadoEmDesc(alunoId, status);
        } else if (alunoId != null) {
            encontrados = documentoRepository.findByAlunoIdOrderByCriadoEmDesc(alunoId);
        } else if (status != null) {
            encontrados = documentoRepository.findByStatusOrderByCriadoEmAsc(status);
        } else {
            encontrados = documentoRepository.findAllByOrderByCriadoEmDesc();
        }
        return encontrados.stream().map(DocumentoIdentificacaoResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public DocumentoIdentificacaoResponse buscarPorId(Long documentoId) {
        DocumentoIdentificacao doc = documentoRepository.findWithDetalhesById(documentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Documento de identificacao nao encontrado."));
        return DocumentoIdentificacaoResponse.fromEntity(doc);
    }

    @Transactional(readOnly = true)
    public ArquivoDocumento carregarArquivoParaAnalise(Long documentoId) {
        DocumentoIdentificacao doc = documentoRepository.findWithDetalhesById(documentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Documento de identificacao nao encontrado."));
        return carregarArquivo(doc);
    }

    @Transactional
    public DocumentoIdentificacaoResponse validar(Long atorId, Long documentoId) {
        Usuario ator = usuarioRepository.findById(atorId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
        DocumentoIdentificacao doc = documentoRepository.findWithDetalhesById(documentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Documento de identificacao nao encontrado."));

        if (doc.getStatus() != StatusDocumento.PENDENTE) {
            throw new BusinessException("O documento nao esta com status PENDENTE (status atual: " + doc.getStatus() + ").");
        }

        doc.setStatus(StatusDocumento.VALIDADO);
        doc.setJustificativaRecusa(null);
        doc.setAnalisadoPor(ator);
        doc.setAnalisadoEm(LocalDateTime.now().withNano(0));

        DocumentoIdentificacao salvo = documentoRepository.save(doc);
        auditService.registrar(
                ator,
                AcaoAuditoria.VALIDACAO_DOCUMENTO,
                "DocumentoIdentificacao",
                salvo.getId(),
                "Documento " + salvo.getTipo() + " validado para o aluno " + salvo.getAluno().getEmail()
        );
        return DocumentoIdentificacaoResponse.fromEntity(salvo);
    }

    @Transactional
    public DocumentoIdentificacaoResponse recusar(Long atorId, Long documentoId, RecusarDocumentoRequest request) {
        Usuario ator = usuarioRepository.findById(atorId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
        DocumentoIdentificacao doc = documentoRepository.findWithDetalhesById(documentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Documento de identificacao nao encontrado."));

        if (doc.getStatus() != StatusDocumento.PENDENTE) {
            throw new BusinessException("O documento nao esta com status PENDENTE (status atual: " + doc.getStatus() + ").");
        }

        String justificativa = request.justificativa().trim();
        doc.setStatus(StatusDocumento.RECUSADO);
        doc.setJustificativaRecusa(justificativa);
        doc.setAnalisadoPor(ator);
        doc.setAnalisadoEm(LocalDateTime.now().withNano(0));

        DocumentoIdentificacao salvo = documentoRepository.save(doc);
        auditService.registrar(
                ator,
                AcaoAuditoria.RECUSA_DOCUMENTO,
                "DocumentoIdentificacao",
                salvo.getId(),
                "Documento " + salvo.getTipo() + " recusado para o aluno " + salvo.getAluno().getEmail() + ". Motivo: " + justificativa
        );
        return DocumentoIdentificacaoResponse.fromEntity(salvo);
    }

    private String armazenarArquivo(Long alunoId, MultipartFile arquivo) {
        return fileStorageService.store(
                arquivo,
                "documentos-identificacao/" + alunoId,
                FileStorageService.DOCUMENT_EXTENSIONS,
                FileStorageService.DOCUMENT_CONTENT_TYPES,
                MAX_DOCUMENT_BYTES
        );
    }

    private String extrairNomeOriginal(MultipartFile arquivo) {
        String clean = StringUtils.cleanPath(arquivo.getOriginalFilename() != null ? arquivo.getOriginalFilename() : "documento");
        return clean.isBlank() ? "documento" : clean;
    }

    private String resolverContentType(MultipartFile arquivo, String path) {
        String ct = arquivo.getContentType();
        if (ct != null && !ct.isBlank()) {
            return ct;
        }
        return fileStorageService.detectContentType(path);
    }

    private ArquivoDocumento carregarArquivo(DocumentoIdentificacao doc) {
        Resource resource = fileStorageService.loadAsResource(doc.getArquivoPath());
        String contentType = (doc.getContentType() != null && !doc.getContentType().isBlank())
                ? doc.getContentType()
                : fileStorageService.detectContentType(doc.getArquivoPath());
        return new ArquivoDocumento(resource, contentType, doc.getNomeOriginal());
    }
}
