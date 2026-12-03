package com.espfor.demo.service;

import com.espfor.demo.dto.palestra.CertificadoPalestraResponse;
import com.espfor.demo.dto.palestra.EmitirCertificadosPalestraRequest;
import com.espfor.demo.model.*;
import com.espfor.demo.model.enums.*;
import com.espfor.demo.repository.*;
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
        Palestra p = palestraRepo.findById(palestraId).orElseThrow();
        ModeloDocumento modAluno = req != null && req.modeloAlunoId() != null
            ? modeloRepo.findById(req.modeloAlunoId()).orElseThrow()
            : modeloRepo.findFirstByTipoAndAtivoTrueOrderByIdDesc(TipoModeloDocumento.CERTIFICADO_PALESTRA_ALUNO).orElseThrow();
        ModeloDocumento modPalestrante = req != null && req.modeloPalestranteId() != null
            ? modeloRepo.findById(req.modeloPalestranteId()).orElseThrow()
            : modeloRepo.findFirstByTipoAndAtivoTrueOrderByIdDesc(TipoModeloDocumento.CERTIFICADO_PALESTRA_PALESTRANTE).orElse(modAluno);

        int emitidos = 0;
        if (p.getPalestrante() != null && !certRepo.existsByPalestraIdAndUsuarioIdAndPapel(p.getId(), p.getPalestrante().getId(), PapelCertificado.PALESTRANTE)) {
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
            "CPF", user.getCpf(),
            "PAPEL", papel.name(),
            "PALESTRA", p.getTitulo(),
            "DATA_EVENTO", String.valueOf(p.getDataEvento()),
            "CODIGO_VALIDACAO", codigo
        );
        String path = pdfService.gerarESalvarPdf(modelo.getConteudoHtml(), dados, "certificados-palestras", "CERT_" + p.getId() + "_" + user.getId() + ".pdf");
        CertificadoPalestra cert = certRepo.save(CertificadoPalestra.builder()
            .palestra(p)
            .usuario(user)
            .papel(papel)
            .modelo(modelo)
            .arquivoPdfPath(path)
            .codigoAutenticidade(codigo)
            .emitidoPor(secretaria)
            .emitidoEm(LocalDateTime.now())
            .build());

        auditService.registrar(secretaria, AcaoAuditoria.EMISSAO_CERTIFICADO, "CertificadoPalestra", cert.getId(), papel + " - " + user.getNome());
        notifService.criar(user, "Certificado de Palestra Emitido", "Seu certificado da palestra \"" + p.getTitulo() + "\" já está disponível.",
            TipoNotificacao.DOCUMENTO_APROVADO, "CERTIFICADO_PALESTRA", cert.getId(), secretaria);
    }

    public List<CertificadoPalestraResponse> listarMeus(Long userId) {
        return certRepo.findByUsuarioIdOrderByEmitidoEmDesc(userId).stream()
            .map(CertificadoPalestraResponse::fromEntity)
            .toList();
    }

    public CertificadoPalestra buscarParaDownload(Long id, Usuario user) {
        CertificadoPalestra c = certRepo.findWithDetalhesById(id).orElseThrow();
        if (!c.getUsuario().getId().equals(user.getId()) && user.getPerfil() != PerfilUsuario.SECRETARIA) {
            throw new SecurityException("Acesso negado");
        }
        return c;
    }
}