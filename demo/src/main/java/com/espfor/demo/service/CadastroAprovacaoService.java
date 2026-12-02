package com.espfor.demo.service;

import com.espfor.demo.dto.usuario.RecusarCadastroRequest;
import com.espfor.demo.dto.usuario.UsuarioResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusUsuario;
import com.espfor.demo.repository.UsuarioRepository;
import com.espfor.demo.security.AuthenticatedUser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CadastroAprovacaoService {

    private final UsuarioRepository usuarioRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarPendentes(AuthenticatedUser ator, PerfilUsuario filtroPerfil) {
        List<PerfilUsuario> perfisVisiveis = perfisGerenciaveis(ator.getPerfil());

        List<PerfilUsuario> perfisConsulta;
        if (filtroPerfil != null) {
            if (!perfisVisiveis.contains(filtroPerfil)) {
                throw new ForbiddenOperationException(
                        "Seu perfil (" + ator.getPerfil() + ") nao pode gerenciar cadastros do perfil " + filtroPerfil + "."
                );
            }
            perfisConsulta = List.of(filtroPerfil);
        } else {
            perfisConsulta = perfisVisiveis;
        }

        return usuarioRepository.findByStatusAndPerfilInOrderByCriadoEmAsc(StatusUsuario.PENDENTE, perfisConsulta)
                .stream()
                .map(UsuarioResponse::fromEntity)
                .toList();
    }

    @Transactional
    public UsuarioResponse aprovar(AuthenticatedUser atorPrincipal, Long solicitanteId) {
        Usuario ator = usuarioRepository.findById(atorPrincipal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
        Usuario solicitante = carregarSolicitanteValidandoPermissao(atorPrincipal, solicitanteId);

        solicitante.setStatus(StatusUsuario.ATIVO);
        solicitante.setJustificativaRecusa(null);
        Usuario aprovado = usuarioRepository.save(solicitante);

        auditService.registrar(
                ator,
                AcaoAuditoria.APROVACAO_CADASTRO,
                "Usuario",
                aprovado.getId(),
                "Cadastro aprovado para " + aprovado.getEmail() + " (perfil " + aprovado.getPerfil() + ")"
        );
        return UsuarioResponse.fromEntity(aprovado);
    }

    @Transactional
    public UsuarioResponse recusar(AuthenticatedUser atorPrincipal, Long solicitanteId, RecusarCadastroRequest request) {
        Usuario ator = usuarioRepository.findById(atorPrincipal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
        Usuario solicitante = carregarSolicitanteValidandoPermissao(atorPrincipal, solicitanteId);

        String justificativa = (request != null && request.justificativa() != null && !request.justificativa().isBlank())
                ? request.justificativa().trim()
                : null;

        solicitante.setStatus(StatusUsuario.RECUSADO);
        solicitante.setJustificativaRecusa(justificativa);
        Usuario recusado = usuarioRepository.save(solicitante);

        String detalhe = "Cadastro recusado para " + recusado.getEmail() + " (perfil " + recusado.getPerfil() + ")"
                + (justificativa != null ? ". Justificativa: " + justificativa : "");
        auditService.registrar(
                ator,
                AcaoAuditoria.RECUSA_CADASTRO,
                "Usuario",
                recusado.getId(),
                detalhe
        );
        return UsuarioResponse.fromEntity(recusado);
    }

    private Usuario carregarSolicitanteValidandoPermissao(AuthenticatedUser ator, Long solicitanteId) {
        Usuario solicitante = usuarioRepository.findWithDetalhesById(solicitanteId)
                .orElseThrow(() -> new ResourceNotFoundException("Solicitacao de cadastro nao encontrada."));

        if (!solicitante.getPerfil().isAutoCadastroPermitido()) {
            throw new BusinessException("Este usuario nao pertence ao fluxo de aprovacao de auto-cadastro.");
        }
        if (solicitante.getStatus() != StatusUsuario.PENDENTE) {
            throw new BusinessException("A solicitacao nao esta com status PENDENTE (status atual: " + solicitante.getStatus() + ").");
        }
        if (!perfisGerenciaveis(ator.getPerfil()).contains(solicitante.getPerfil())) {
            throw new ForbiddenOperationException(
                    "Seu perfil (" + ator.getPerfil() + ") nao tem permissao para aprovar ou recusar cadastros de " + solicitante.getPerfil() + "."
            );
        }
        return solicitante;
    }

    private List<PerfilUsuario> perfisGerenciaveis(PerfilUsuario perfilAtor) {
        return switch (perfilAtor) {
            case COORDENADOR, ADMIN -> List.of(PerfilUsuario.ALUNO, PerfilUsuario.PROFESSOR, PerfilUsuario.PALESTRANTE);
            case SECRETARIA -> List.of(PerfilUsuario.ALUNO);
            default -> throw new ForbiddenOperationException("Seu perfil nao possui permissao para aprovar cadastros.");
        };
    }
}
