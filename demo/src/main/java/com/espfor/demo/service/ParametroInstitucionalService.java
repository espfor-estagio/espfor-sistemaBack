package com.espfor.demo.service;

import com.espfor.demo.dto.institucional.ParametroInstitucionalRequest;
import com.espfor.demo.dto.institucional.ParametroInstitucionalResponse;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.ParametroInstitucional;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.repository.ParametroInstitucionalRepository;
import com.espfor.demo.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class ParametroInstitucionalService {

    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;

    private final ParametroInstitucionalRepository repository;
    private final UsuarioRepository usuarioRepository;
    private final FileStorageService fileStorageService;
    private final AuditService auditService;

    public record ArquivoBinario(Resource resource, String contentType) {
    }

    @Transactional
    public ParametroInstitucionalResponse obter() {
        return ParametroInstitucionalResponse.fromEntity(obterOuCriarRegistro());
    }

    @Transactional
    public ParametroInstitucionalResponse atualizar(Long adminId, ParametroInstitucionalRequest request) {
        Usuario autor = usuarioRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Administrador nao encontrado."));
        ParametroInstitucional entity = obterOuCriarRegistro();

        entity.setNomeInstituicao(request.nomeInstituicao().trim());
        entity.setSiglaInstituicao(trimOrNull(request.siglaInstituicao()));
        entity.setNomeDiretor(trimOrNull(request.nomeDiretor()));
        entity.setCargoDiretor(trimOrNull(request.cargoDiretor()));
        entity.setTemplateCabecalho(request.templateCabecalho());
        entity.setTemplateRodape(request.templateRodape());

        ParametroInstitucional salvo = repository.save(entity);
        auditService.registrar(
                autor,
                AcaoAuditoria.ATUALIZACAO_PARAMETROS_INSTITUCIONAIS,
                "ParametroInstitucional",
                salvo.getId(),
                "Parametros institucionais atualizados (" + salvo.getNomeInstituicao() + ")"
        );
        return ParametroInstitucionalResponse.fromEntity(salvo);
    }

    @Transactional
    public ParametroInstitucionalResponse atualizarLogo(Long adminId, MultipartFile file) {
        Usuario autor = usuarioRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Administrador nao encontrado."));
        ParametroInstitucional entity = obterOuCriarRegistro();

        String antigo = entity.getLogoPath();
        String novoPath = fileStorageService.store(
                file,
                "institucional/logos",
                FileStorageService.IMAGE_EXTENSIONS,
                FileStorageService.IMAGE_CONTENT_TYPES,
                MAX_IMAGE_BYTES
        );
        entity.setLogoPath(novoPath);
        ParametroInstitucional salvo = repository.save(entity);
        fileStorageService.deleteQuietly(antigo);

        auditService.registrar(
                autor,
                AcaoAuditoria.ATUALIZACAO_PARAMETROS_INSTITUCIONAIS,
                "ParametroInstitucional",
                salvo.getId(),
                "Logo oficial institucional atualizada"
        );
        return ParametroInstitucionalResponse.fromEntity(salvo);
    }

    @Transactional
    public ParametroInstitucionalResponse atualizarAssinatura(Long adminId, MultipartFile file) {
        Usuario autor = usuarioRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Administrador nao encontrado."));
        ParametroInstitucional entity = obterOuCriarRegistro();

        String antigo = entity.getAssinaturaPath();
        String novoPath = fileStorageService.store(
                file,
                "institucional/assinaturas",
                FileStorageService.IMAGE_EXTENSIONS,
                FileStorageService.IMAGE_CONTENT_TYPES,
                MAX_IMAGE_BYTES
        );
        entity.setAssinaturaPath(novoPath);
        ParametroInstitucional salvo = repository.save(entity);
        fileStorageService.deleteQuietly(antigo);

        auditService.registrar(
                autor,
                AcaoAuditoria.ATUALIZACAO_PARAMETROS_INSTITUCIONAIS,
                "ParametroInstitucional",
                salvo.getId(),
                "Assinatura do diretor/gestor atualizada"
        );
        return ParametroInstitucionalResponse.fromEntity(salvo);
    }

    @Transactional(readOnly = true)
    public ArquivoBinario carregarLogo() {
        ParametroInstitucional entity = repository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new ResourceNotFoundException("Parametros institucionais nao encontrados."));
        if (entity.getLogoPath() == null || entity.getLogoPath().isBlank()) {
            throw new ResourceNotFoundException("Nenhuma logo institucional configurada.");
        }
        Resource resource = fileStorageService.loadAsResource(entity.getLogoPath());
        String contentType = fileStorageService.detectContentType(entity.getLogoPath());
        return new ArquivoBinario(resource, contentType);
    }

    @Transactional(readOnly = true)
    public ArquivoBinario carregarAssinatura() {
        ParametroInstitucional entity = repository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new ResourceNotFoundException("Parametros institucionais nao encontrados."));
        if (entity.getAssinaturaPath() == null || entity.getAssinaturaPath().isBlank()) {
            throw new ResourceNotFoundException("Nenhuma assinatura configurada.");
        }
        Resource resource = fileStorageService.loadAsResource(entity.getAssinaturaPath());
        String contentType = fileStorageService.detectContentType(entity.getAssinaturaPath());
        return new ArquivoBinario(resource, contentType);
    }

    private ParametroInstitucional obterOuCriarRegistro() {
        return repository.findFirstByOrderByIdAsc().orElseGet(() -> repository.save(
                ParametroInstitucional.builder()
                        .nomeInstituicao("Escola de Saude Publica de Fortaleza")
                        .siglaInstituicao("ESPFOR")
                        .build()
        ));
    }

    private String trimOrNull(String value) {
        return value == null ? null : value.trim();
    }
}
