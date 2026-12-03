package com.espfor.demo.service;

import com.espfor.demo.dto.palestra.MaterialPalestraResponse;
import com.espfor.demo.dto.palestra.PalestraPalestranteResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.MaterialPalestra;
import com.espfor.demo.model.Palestra;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusPresencaPalestra;
import com.espfor.demo.repository.InscricaoPalestraRepository;
import com.espfor.demo.repository.MaterialPalestraRepository;
import com.espfor.demo.repository.PalestraRepository;
import com.espfor.demo.repository.UsuarioRepository;
import com.espfor.demo.security.AuthenticatedUser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class MaterialPalestraService {

    private static final long MAX_MATERIAL_BYTES = 10L * 1024 * 1024;

    private final PalestraRepository palestraRepository;
    private final InscricaoPalestraRepository inscricaoPalestraRepository;
    private final MaterialPalestraRepository materialPalestraRepository;
    private final UsuarioRepository usuarioRepository;
    private final FileStorageService fileStorageService;

    public record ArquivoMaterialPalestra(Resource resource, String contentType, String nomeOriginal) {
    }

    @Transactional(readOnly = true)
    public List<PalestraPalestranteResponse> listarMinhasPalestras(Long palestranteId) {
        return palestraRepository.findByPalestranteIdOrderByDataEventoAscHorarioInicioAsc(palestranteId)
                .stream()
                .map(p -> PalestraPalestranteResponse.fromEntity(
                        p,
                        inscricaoPalestraRepository.countByPalestraId(p.getId()),
                        inscricaoPalestraRepository.countByPalestraIdAndStatusPresenca(
                                p.getId(), StatusPresencaPalestra.PRESENTE),
                        materialPalestraRepository.countByPalestraId(p.getId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MaterialPalestraResponse> listarMateriais(AuthenticatedUser ator, Long palestraId) {
        Palestra palestra = buscarPalestra(palestraId);
        validarAcessoLeituraMaterial(ator, palestra);
        return materialPalestraRepository.findByPalestraIdOrderByCriadoEmDesc(palestraId)
                .stream()
                .map(MaterialPalestraResponse::fromEntity)
                .toList();
    }

    @Transactional
    public MaterialPalestraResponse anexarMaterial(
            Long palestranteId,
            Long palestraId,
            String titulo,
            String descricao,
            MultipartFile arquivo
    ) {
        Palestra palestra = validarPalestraDoPalestrante(palestranteId, palestraId);
        if (titulo == null || titulo.trim().isEmpty()) {
            throw new BusinessException("Titulo do material da palestra e obrigatorio.");
        }
        String tituloLimpo = titulo.trim();
        if (tituloLimpo.length() > 200) {
            throw new BusinessException("Titulo do material deve ter no maximo 200 caracteres.");
        }

        Usuario palestrante = usuarioRepository.findById(palestranteId)
                .orElseThrow(() -> new ResourceNotFoundException("Palestrante nao encontrado."));

        String subdiretorio = "materiais/palestra-" + palestra.getId();
        String caminhoRelativo = fileStorageService.store(
                arquivo,
                subdiretorio,
                FileStorageService.MATERIAL_EXTENSIONS,
                FileStorageService.MATERIAL_CONTENT_TYPES,
                MAX_MATERIAL_BYTES
        );

        String nomeOriginal = StringUtils.cleanPath(
                arquivo.getOriginalFilename() != null && !arquivo.getOriginalFilename().isBlank()
                        ? arquivo.getOriginalFilename()
                        : "slide"
        );
        String contentType = arquivo.getContentType() != null && !arquivo.getContentType().isBlank()
                ? arquivo.getContentType()
                : fileStorageService.detectContentType(caminhoRelativo);

        MaterialPalestra material = MaterialPalestra.builder()
                .palestra(palestra)
                .titulo(tituloLimpo)
                .descricao(trimOrNull(descricao))
                .arquivoPath(caminhoRelativo)
                .nomeOriginal(nomeOriginal)
                .contentType(contentType)
                .tamanhoBytes(arquivo.getSize())
                .enviadoPor(palestrante)
                .build();

        MaterialPalestra salvo = materialPalestraRepository.save(material);
        return MaterialPalestraResponse.fromEntity(salvo);
    }

    @Transactional(readOnly = true)
    public ArquivoMaterialPalestra carregarArquivo(AuthenticatedUser ator, Long palestraId, Long materialId) {
        Palestra palestra = buscarPalestra(palestraId);
        validarAcessoLeituraMaterial(ator, palestra);
        MaterialPalestra material = materialPalestraRepository
                .findWithDetalhesByIdAndPalestraId(materialId, palestraId)
                .orElseThrow(() -> new ResourceNotFoundException("Material nao encontrado nesta palestra."));
        Resource resource = fileStorageService.loadAsResource(material.getArquivoPath());
        String contentType = material.getContentType() != null && !material.getContentType().isBlank()
                ? material.getContentType()
                : fileStorageService.detectContentType(material.getArquivoPath());
        return new ArquivoMaterialPalestra(resource, contentType, material.getNomeOriginal());
    }

    @Transactional
    public void excluirMaterial(Long palestranteId, Long palestraId, Long materialId) {
        validarPalestraDoPalestrante(palestranteId, palestraId);
        MaterialPalestra material = materialPalestraRepository
                .findWithDetalhesByIdAndPalestraId(materialId, palestraId)
                .orElseThrow(() -> new ResourceNotFoundException("Material nao encontrado nesta palestra."));
        String arquivoPath = material.getArquivoPath();
        materialPalestraRepository.delete(material);
        materialPalestraRepository.flush();
        fileStorageService.deleteQuietly(arquivoPath);
    }

    private Palestra buscarPalestra(Long palestraId) {
        return palestraRepository.findWithDetalhesById(palestraId)
                .orElseThrow(() -> new ResourceNotFoundException("Palestra nao encontrada."));
    }

    private Palestra validarPalestraDoPalestrante(Long palestranteId, Long palestraId) {
        Palestra palestra = buscarPalestra(palestraId);
        if (palestra.getPalestrante() == null || !palestra.getPalestrante().getId().equals(palestranteId)) {
            throw new ForbiddenOperationException("Voce nao esta vinculado como palestrante desta palestra.");
        }
        return palestra;
    }

    private void validarAcessoLeituraMaterial(AuthenticatedUser ator, Palestra palestra) {
        if (ator.getPerfil() == PerfilUsuario.SECRETARIA) {
            return;
        }
        if (ator.getPerfil() == PerfilUsuario.PALESTRANTE) {
            if (palestra.getPalestrante() == null || !palestra.getPalestrante().getId().equals(ator.getId())) {
                throw new ForbiddenOperationException("Voce nao esta vinculado como palestrante desta palestra.");
            }
            return;
        }
        if (ator.getPerfil() == PerfilUsuario.ALUNO) {
            if (!inscricaoPalestraRepository.existsByPalestraIdAndAlunoId(palestra.getId(), ator.getId())) {
                throw new ForbiddenOperationException("Acesso negado: voce nao esta inscrito nesta palestra.");
            }
            return;
        }
        throw new ForbiddenOperationException("Voce nao tem permissao para acessar materiais desta palestra.");
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
