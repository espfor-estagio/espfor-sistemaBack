package com.espfor.demo.service;

import com.espfor.demo.dto.palestra.CertificadoPalestraResponse;
import com.espfor.demo.dto.palestra.EmitirCertificadosPalestraRequest;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.CertificadoPalestra;
import com.espfor.demo.model.InscricaoPalestra;
import com.espfor.demo.model.ModeloDocumento;
import com.espfor.demo.model.Palestra;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.model.enums.PapelCertificado;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusPresencaPalestra;
import com.espfor.demo.model.enums.TipoModeloDocumento;
import com.espfor.demo.model.enums.TipoNotificacao;
import com.espfor.demo.repository.CertificadoPalestraRepository;
import com.espfor.demo.repository.InscricaoPalestraRepository;
import com.espfor.demo.repository.ModeloDocumentoRepository;
import com.espfor.demo.repository.PalestraRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CertificadoPalestraService {

    private final PalestraRepository palestraRepo;
    private final InscricaoPalestraRepository inscRepo;
    private final ModeloDocumentoRepository modeloRepo;
    private final CertificadoPalestraRepository certRepo;
    private final PdfGeneratorService pdfService;
    private final NotificacaoService notifService;
    private final AuditService auditService;

    @Transactional
    public int emitirEmLote(Long palestraId, EmitirCertificadosPalestraRequest req, Usuario secretaria) {
        Palestra p = palestraRepo.findWithDetalhesById(palestraId)
                .orElseThrow(() -> new ResourceNotFoundException("Palestra nao encontrada."));

        ModeloDocumento modAluno = req != null && req.modeloAlunoId() != null
                ? modeloRepo.findById(req.modeloAlunoId())
                        .orElseThrow(() -> new ResourceNotFoundException("Modelo de certificado para aluno nao encontrado."))
                : modeloRepo.findFirstByTipoAndAtivoTrueOrderByIdDesc(TipoModeloDocumento.CERTIFICADO_PALESTRA_ALUNO)
                        .orElseThrow(() -> new BusinessException("Nenhum modelo ativo de certificado de palestra para aluno configurado."));

        ModeloDocumento modPalestrante = req != null && req.modeloPalestranteId() != null
                ? modeloRepo.findById(req.modeloPalestranteId())
                        .orElseThrow(() -> new ResourceNotFoundException("Modelo de certificado para palestrante nao encontrado."))
                : modeloRepo.findFirstByTipoAndAtivoTrueOrderByIdDesc(TipoModeloDocumento.CERTIFICADO_PALESTRA_PALESTRANTE)
                        .orElse(modAluno);

        int emitidos = 0;
        if (p.getPalestrante() != null
                && !certRepo.existsByPalestraIdAndUsuarioIdAndPapel(p.getId(), p.getPalestrante().getId(), PapelCertificado.PALESTRANTE)) {
            gerarIndividual(p, p.getPalestrante(), PapelCertificado.PALESTRANTE, modPalestrante, secretaria);
            emitidos++;
        }
        for (InscricaoPalestra insc : inscRepo.findByPalestraIdAndStatusPresenca(p.getId(), StatusPresencaPalestra.PRESENTE)) {
            Usuario aluno = insc.getAluno();
            if (!certRepo.existsByPalestraIdAndUsuarioIdAndPapel(p.getId(), aluno.getId(), PapelCertificado.ALUNO)) {
                gerarIndividual(p, aluno, PapelCertificado.ALUNO, modAluno, secretaria);
                emitidos++;
            }
        }
        return emitidos;
    }

    private void gerarIndividual(Palestra p, Usuario user, PapelCertificado papel, ModeloDocumento modelo, Usuario secretaria) {
        String codigo = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Map<String, String> dados = Map.of(
                "NOME_PARTICIPANTE", user.getNome(),
                "NOME_ALUNO", user.getNome(),
                "CPF", user.getCpf(),
                "PAPEL", papel.name(),
                "PALESTRA", p.getTitulo(),
                "DATA_EVENTO", String.valueOf(p.getDataEvento()),
                "CODIGO_VALIDACAO", codigo
        );
        String path = pdfService.gerarESalvarPdf(
                modelo.getConteudoHtml(),
                dados,
                "certificados-palestras",
                "CERT_" + p.getId() + "_" + user.getId() + ".pdf"
        );
        CertificadoPalestra cert = certRepo.save(CertificadoPalestra.builder()
                .palestra(p)
                .usuario(user)
                .papel(papel)
                .modelo(modelo)
                .arquivoPdfPath(path)
                .codigoAutenticidade(codigo)
                .emitidoPor(secretaria)
                .emitidoEm(LocalDateTime.now().withNano(0))
                .build());

        auditService.registrar(
                secretaria,
                AcaoAuditoria.EMISSAO_CERTIFICADO_PALESTRA,
                "CertificadoPalestra",
                cert.getId(),
                papel + " - " + user.getNome() + " (palestra: " + p.getTitulo() + ")"
        );
        notifService.criar(
                user,
                "Certificado de Palestra Emitido",
                "Seu certificado da palestra \"" + p.getTitulo() + "\" ja esta disponivel.",
                TipoNotificacao.DOCUMENTO_APROVADO,
                "CERTIFICADO_PALESTRA",
                cert.getId(),
                secretaria
        );
    }

    @Transactional(readOnly = true)
    public List<CertificadoPalestraResponse> listarMeus(Long userId) {
        return certRepo.findByUsuarioIdOrderByEmitidoEmDesc(userId).stream()
                .map(CertificadoPalestraResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public CertificadoPalestra buscarParaDownload(Long id, Usuario user) {
        CertificadoPalestra c = certRepo.findWithDetalhesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Certificado de palestra nao encontrado."));
        boolean dono = c.getUsuario().getId().equals(user.getId());
        boolean staff = List.of(PerfilUsuario.SECRETARIA, PerfilUsuario.ADMIN, PerfilUsuario.COORDENADOR)
                .contains(user.getPerfil());
        if (!dono && !staff) {
            throw new ForbiddenOperationException("Acesso negado ao certificado solicitado.");
        }
        return c;
    }
}
