package com.espfor.demo.service;

import com.espfor.demo.dto.palestra.PalestraRequest;
import com.espfor.demo.dto.palestra.PalestraResponse;
import com.espfor.demo.dto.palestra.PalestranteResumoResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ConflictException;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.Palestra;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusPalestra;
import com.espfor.demo.model.enums.StatusUsuario;
import com.espfor.demo.repository.InscricaoPalestraRepository;
import com.espfor.demo.repository.MaterialPalestraRepository;
import com.espfor.demo.repository.PalestraRepository;
import com.espfor.demo.repository.UsuarioRepository;
import com.espfor.demo.security.AuthenticatedUser;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class PalestraService {

    private static final long MAX_BANNER_BYTES = 5L * 1024 * 1024;
    private static final Set<StatusPalestra> STATUS_VISIVEIS_ALUNO = Set.of(
            StatusPalestra.ABERTA,
            StatusPalestra.EM_ANDAMENTO,
            StatusPalestra.ENCERRADA
    );

    private final PalestraRepository palestraRepository;
    private final InscricaoPalestraRepository inscricaoPalestraRepository;
    private final MaterialPalestraRepository materialPalestraRepository;
    private final UsuarioRepository usuarioRepository;
    private final FileStorageService fileStorageService;
    private final AuditService auditService;

    public record BannerBinario(Resource resource, String contentType) {
    }

    @Transactional(readOnly = true)
    public List<PalestranteResumoResponse> listarPalestrantesAtivos() {
        return usuarioRepository.findByPerfilAndStatusOrderByNomeAsc(PerfilUsuario.PALESTRANTE, StatusUsuario.ATIVO)
                .stream()
                .map(PalestranteResumoResponse::fromUsuario)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PalestraResponse> listar(AuthenticatedUser ator, StatusPalestra status) {
        boolean isSecretaria = ator != null && ator.getPerfil() == PerfilUsuario.SECRETARIA;
        List<Palestra> palestras;
        if (status != null) {
            palestras = palestraRepository.findByStatusOrderByDataEventoAscHorarioInicioAsc(status);
        } else {
            palestras = palestraRepository.findAllByOrderByDataEventoDescHorarioInicioDesc();
        }

        if (ator != null && ator.getPerfil() == PerfilUsuario.ALUNO) {
            palestras = palestras.stream()
                    .filter(p -> STATUS_VISIVEIS_ALUNO.contains(p.getStatus())
                            || inscricaoPalestraRepository.existsByPalestraIdAndAlunoId(p.getId(), ator.getId()))
                    .toList();
        } else if (ator != null && ator.getPerfil() == PerfilUsuario.PALESTRANTE) {
            palestras = palestras.stream()
                    .filter(p -> p.getPalestrante().getId().equals(ator.getId())
                            || p.getStatus() != StatusPalestra.RASCUNHO)
                    .toList();
        }

        return palestras.stream()
                .map(p -> PalestraResponse.fromEntity(p, inscricaoPalestraRepository.countByPalestraId(p.getId()), isSecretaria))
                .toList();
    }

    @Transactional(readOnly = true)
    public PalestraResponse buscarPorId(AuthenticatedUser ator, Long id) {
        Palestra palestra = buscarEntidadeComDetalhes(id);
        validarVisibilidadePalestra(ator, palestra);
        boolean isSecretaria = ator != null && ator.getPerfil() == PerfilUsuario.SECRETARIA;
        long ocupadas = inscricaoPalestraRepository.countByPalestraId(id);
        return PalestraResponse.fromEntity(palestra, ocupadas, isSecretaria);
    }

    @Transactional
    public PalestraResponse criar(Long secretariaId, PalestraRequest request) {
        validarHorarios(request.horarioInicio(), request.horarioFim());
        Usuario secretaria = buscarUsuario(secretariaId);
        Usuario palestrante = buscarPalestranteAtivo(request.palestranteId());

        StatusPalestra statusInicial = request.status() != null ? request.status() : StatusPalestra.ABERTA;

        Palestra palestra = Palestra.builder()
                .titulo(request.titulo().trim())
                .descricao(trimOrNull(request.descricao()))
                .dataEvento(request.dataEvento())
                .horarioInicio(request.horarioInicio())
                .horarioFim(request.horarioFim())
                .localOuLink(request.localOuLink().trim())
                .limiteVagas(request.limiteVagas())
                .palestrante(palestrante)
                .status(statusInicial)
                .pinLiberado(false)
                .criadoPor(secretaria)
                .build();

        Palestra salva = palestraRepository.save(palestra);
        auditService.registrar(
                secretaria,
                AcaoAuditoria.CRIACAO_PALESTRA,
                "Palestra",
                salva.getId(),
                "Palestra cadastrada: " + salva.getTitulo() + " (palestrante: " + palestrante.getEmail() + ")"
        );
        return PalestraResponse.fromEntity(salva, 0L, true);
    }

    @Transactional
    public PalestraResponse atualizar(Long secretariaId, Long id, PalestraRequest request) {
        validarHorarios(request.horarioInicio(), request.horarioFim());
        Palestra palestra = buscarEntidadeComDetalhes(id);
        Usuario palestrante = buscarPalestranteAtivo(request.palestranteId());

        long inscritos = inscricaoPalestraRepository.countByPalestraId(id);
        if (request.limiteVagas() < inscritos) {
            throw new BusinessException(
                    "Limite de vagas (" + request.limiteVagas() + ") nao pode ser menor que o total de inscritos (" + inscritos + ")."
            );
        }

        palestra.setTitulo(request.titulo().trim());
        palestra.setDescricao(trimOrNull(request.descricao()));
        palestra.setDataEvento(request.dataEvento());
        palestra.setHorarioInicio(request.horarioInicio());
        palestra.setHorarioFim(request.horarioFim());
        palestra.setLocalOuLink(request.localOuLink().trim());
        palestra.setLimiteVagas(request.limiteVagas());
        palestra.setPalestrante(palestrante);
        if (request.status() != null) {
            palestra.setStatus(request.status());
        }

        Palestra salva = palestraRepository.save(palestra);
        return PalestraResponse.fromEntity(salva, inscritos, true);
    }

    @Transactional
    public PalestraResponse alterarStatus(Long secretariaId, Long id, StatusPalestra novoStatus) {
        Usuario secretaria = buscarUsuario(secretariaId);
        Palestra palestra = buscarEntidadeComDetalhes(id);

        StatusPalestra anterior = palestra.getStatus();
        palestra.setStatus(novoStatus);
        if (novoStatus == StatusPalestra.CANCELADA || novoStatus == StatusPalestra.ENCERRADA) {
            palestra.setPinLiberado(false);
        }

        Palestra salva = palestraRepository.save(palestra);
        auditService.registrar(
                secretaria,
                AcaoAuditoria.ALTERACAO_STATUS_PALESTRA,
                "Palestra",
                salva.getId(),
                "Status da palestra '" + salva.getTitulo() + "' alterado de " + anterior + " para " + novoStatus
        );
        long inscritos = inscricaoPalestraRepository.countByPalestraId(id);
        return PalestraResponse.fromEntity(salva, inscritos, true);
    }

    @Transactional
    public PalestraResponse atualizarBanner(Long id, MultipartFile arquivo) {
        Palestra palestra = buscarEntidadeComDetalhes(id);
        String antigo = palestra.getBannerPath();
        String novoPath = fileStorageService.store(
                arquivo,
                "palestras/banners",
                FileStorageService.IMAGE_EXTENSIONS,
                FileStorageService.IMAGE_CONTENT_TYPES,
                MAX_BANNER_BYTES
        );
        palestra.setBannerPath(novoPath);
        Palestra salva = palestraRepository.save(palestra);
        fileStorageService.deleteQuietly(antigo);

        long inscritos = inscricaoPalestraRepository.countByPalestraId(id);
        return PalestraResponse.fromEntity(salva, inscritos, true);
    }

    @Transactional(readOnly = true)
    public BannerBinario carregarBanner(AuthenticatedUser ator, Long id) {
        Palestra palestra = buscarEntidadeComDetalhes(id);
        validarVisibilidadePalestra(ator, palestra);
        if (palestra.getBannerPath() == null || palestra.getBannerPath().isBlank()) {
            throw new ResourceNotFoundException("Esta palestra nao possui banner cadastrado.");
        }
        Resource resource = fileStorageService.loadAsResource(palestra.getBannerPath());
        String contentType = fileStorageService.detectContentType(palestra.getBannerPath());
        return new BannerBinario(resource, contentType);
    }

    @Transactional
    public void excluir(Long id) {
        Palestra palestra = buscarEntidadeComDetalhes(id);
        if (inscricaoPalestraRepository.countByPalestraId(id) > 0) {
            throw new ConflictException("Nao e possivel excluir palestra que ja possui inscritos.");
        }
        if (materialPalestraRepository.countByPalestraId(id) > 0) {
            throw new ConflictException("Nao e possivel excluir palestra que possui materiais vinculados.");
        }
        String bannerPath = palestra.getBannerPath();
        palestraRepository.delete(palestra);
        palestraRepository.flush();
        fileStorageService.deleteQuietly(bannerPath);
    }

    private Palestra buscarEntidadeComDetalhes(Long id) {
        return palestraRepository.findWithDetalhesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Palestra nao encontrada."));
    }

    private Usuario buscarUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));
    }

    private Usuario buscarPalestranteAtivo(Long palestranteId) {
        Usuario usuario = usuarioRepository.findById(palestranteId)
                .orElseThrow(() -> new ResourceNotFoundException("Palestrante nao encontrado."));
        if (usuario.getPerfil() != PerfilUsuario.PALESTRANTE) {
            throw new BusinessException("O usuario selecionado nao possui perfil PALESTRANTE.");
        }
        if (usuario.getStatus() != StatusUsuario.ATIVO) {
            throw new BusinessException("Somente palestrantes com status ATIVO podem ser vinculados a palestras.");
        }
        return usuario;
    }

    private void validarHorarios(LocalTime inicio, LocalTime fim) {
        if (inicio == null || fim == null || !fim.isAfter(inicio)) {
            throw new BusinessException("Horario de termino deve ser posterior ao horario de inicio.");
        }
    }

    private void validarVisibilidadePalestra(AuthenticatedUser ator, Palestra palestra) {
        if (ator == null) {
            return;
        }
        if (ator.getPerfil() == PerfilUsuario.ALUNO
                && !STATUS_VISIVEIS_ALUNO.contains(palestra.getStatus())
                && !inscricaoPalestraRepository.existsByPalestraIdAndAlunoId(palestra.getId(), ator.getId())) {
            throw new ForbiddenOperationException("Esta palestra nao esta disponivel para visualizacao.");
        }
        if (ator.getPerfil() == PerfilUsuario.PALESTRANTE
                && palestra.getStatus() == StatusPalestra.RASCUNHO
                && !palestra.getPalestrante().getId().equals(ator.getId())) {
            throw new ForbiddenOperationException("Palestra em rascunho nao esta disponivel para visualizacao.");
        }
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
