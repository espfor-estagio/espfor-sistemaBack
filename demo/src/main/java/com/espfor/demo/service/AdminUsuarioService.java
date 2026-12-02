package com.espfor.demo.service;

import com.espfor.demo.dto.usuario.AdminAtualizarUsuarioRequest;
import com.espfor.demo.dto.usuario.AdminCriarUsuarioRequest;
import com.espfor.demo.dto.usuario.AlterarPerfilUsuarioRequest;
import com.espfor.demo.dto.usuario.AlterarStatusUsuarioRequest;
import com.espfor.demo.dto.usuario.RedefinirSenhaRequest;
import com.espfor.demo.dto.usuario.UsuarioResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ConflictException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.CategoriaProfissional;
import com.espfor.demo.model.UnidadeSaude;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusUsuario;
import com.espfor.demo.repository.CategoriaProfissionalRepository;
import com.espfor.demo.repository.UnidadeSaudeRepository;
import com.espfor.demo.repository.UsuarioRepository;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminUsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final UnidadeSaudeRepository unidadeSaudeRepository;
    private final CategoriaProfissionalRepository categoriaProfissionalRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarUsuarios(PerfilUsuario perfil, StatusUsuario status) {
        List<Usuario> encontrados;
        if (perfil != null && status != null) {
            encontrados = usuarioRepository.findByPerfilAndStatusOrderByNomeAsc(perfil, status);
        } else if (perfil != null) {
            encontrados = usuarioRepository.findByPerfilOrderByNomeAsc(perfil);
        } else if (status != null) {
            encontrados = usuarioRepository.findByStatusOrderByNomeAsc(status);
        } else {
            encontrados = usuarioRepository.findAllByOrderByNomeAsc();
        }
        return encontrados.stream().map(UsuarioResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorId(Long usuarioId) {
        Usuario usuario = usuarioRepository.findWithDetalhesById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));
        return UsuarioResponse.fromEntity(usuario);
    }

    @Transactional
    public UsuarioResponse criarConta(Long adminId, AdminCriarUsuarioRequest request) {
        Usuario ator = carregarUsuarioOuFalhar(adminId);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String cpf = CpfUtils.normalize(request.cpf());

        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Ja existe um usuario com este e-mail.");
        }
        if (usuarioRepository.existsByCpf(cpf)) {
            throw new ConflictException("Ja existe um usuario com este CPF.");
        }

        Usuario novo = Usuario.builder()
                .nome(request.nome().trim())
                .email(email)
                .cpf(cpf)
                .senhaHash(passwordEncoder.encode(request.senha()))
                .telefone(request.telefone() != null ? request.telefone().trim() : null)
                .perfil(request.perfil())
                .status(StatusUsuario.ATIVO)
                .unidadeSaude(buscarUnidadeOuNula(request.unidadeSaudeId()))
                .categoriaProfissional(buscarCategoriaOuNula(request.categoriaProfissionalId()))
                .build();

        Usuario salvo = usuarioRepository.save(novo);
        auditService.registrar(
                ator,
                AcaoAuditoria.CRIACAO_USUARIO_ADMIN,
                "Usuario",
                salvo.getId(),
                "Conta criada pelo administrador com perfil " + salvo.getPerfil() + " (" + salvo.getEmail() + ")"
        );
        return UsuarioResponse.fromEntity(salvo);
    }

    @Transactional
    public UsuarioResponse atualizarConta(Long adminId, Long usuarioId, AdminAtualizarUsuarioRequest request) {
        Usuario ator = carregarUsuarioOuFalhar(adminId);
        Usuario alvo = usuarioRepository.findWithDetalhesById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String cpf = CpfUtils.normalize(request.cpf());

        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(email, usuarioId)) {
            throw new ConflictException("Ja existe outro usuario com este e-mail.");
        }
        if (usuarioRepository.existsByCpfAndIdNot(cpf, usuarioId)) {
            throw new ConflictException("Ja existe outro usuario com este CPF.");
        }

        alvo.setNome(request.nome().trim());
        alvo.setEmail(email);
        alvo.setCpf(cpf);
        alvo.setTelefone(request.telefone() != null ? request.telefone().trim() : null);
        alvo.setUnidadeSaude(buscarUnidadeOuNula(request.unidadeSaudeId()));
        alvo.setCategoriaProfissional(buscarCategoriaOuNula(request.categoriaProfissionalId()));

        Usuario atualizado = usuarioRepository.save(alvo);
        auditService.registrar(
                ator,
                AcaoAuditoria.EDICAO_USUARIO_ADMIN,
                "Usuario",
                atualizado.getId(),
                "Dados cadastrais atualizados para " + atualizado.getEmail()
        );
        return UsuarioResponse.fromEntity(atualizado);
    }

    @Transactional
    public UsuarioResponse alterarStatus(Long adminId, Long usuarioId, AlterarStatusUsuarioRequest request) {
        Usuario ator = carregarUsuarioOuFalhar(adminId);
        Usuario alvo = usuarioRepository.findWithDetalhesById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));

        StatusUsuario novoStatus = request.status();
        if (novoStatus != StatusUsuario.ATIVO && novoStatus != StatusUsuario.BLOQUEADO) {
            throw new BusinessException("O administrador pode definir apenas os status ATIVO ou BLOQUEADO.");
        }
        if (ator.getId().equals(alvo.getId()) && novoStatus == StatusUsuario.BLOQUEADO) {
            throw new BusinessException("Nao e permitido bloquear a propria conta de administrador.");
        }
        if (alvo.getPerfil() == PerfilUsuario.ADMIN
                && alvo.getStatus() == StatusUsuario.ATIVO
                && novoStatus == StatusUsuario.BLOQUEADO
                && usuarioRepository.countByPerfilAndStatus(PerfilUsuario.ADMIN, StatusUsuario.ATIVO) <= 1) {
            throw new BusinessException("Nao e permitido bloquear o unico administrador ativo do sistema.");
        }

        StatusUsuario anterior = alvo.getStatus();
        alvo.setStatus(novoStatus);
        if (novoStatus == StatusUsuario.ATIVO) {
            alvo.setJustificativaRecusa(null);
        }
        Usuario atualizado = usuarioRepository.save(alvo);

        auditService.registrar(
                ator,
                AcaoAuditoria.ALTERACAO_STATUS_USUARIO,
                "Usuario",
                atualizado.getId(),
                "Status alterado de " + anterior + " para " + novoStatus + " (" + atualizado.getEmail() + ")"
        );
        return UsuarioResponse.fromEntity(atualizado);
    }

    @Transactional
    public UsuarioResponse alterarPerfil(Long adminId, Long usuarioId, AlterarPerfilUsuarioRequest request) {
        Usuario ator = carregarUsuarioOuFalhar(adminId);
        Usuario alvo = usuarioRepository.findWithDetalhesById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));

        PerfilUsuario novoPerfil = request.perfil();
        if (alvo.getPerfil() == PerfilUsuario.ADMIN
                && novoPerfil != PerfilUsuario.ADMIN
                && alvo.getStatus() == StatusUsuario.ATIVO
                && usuarioRepository.countByPerfilAndStatus(PerfilUsuario.ADMIN, StatusUsuario.ATIVO) <= 1) {
            throw new BusinessException("Nao e permitido remover o perfil ADMIN do unico administrador ativo.");
        }

        PerfilUsuario anterior = alvo.getPerfil();
        alvo.setPerfil(novoPerfil);
        Usuario atualizado = usuarioRepository.save(alvo);

        auditService.registrar(
                ator,
                AcaoAuditoria.ALTERACAO_PERFIL_USUARIO,
                "Usuario",
                atualizado.getId(),
                "Perfil alterado de " + anterior + " para " + novoPerfil + " (" + atualizado.getEmail() + ")"
        );
        return UsuarioResponse.fromEntity(atualizado);
    }

    @Transactional
    public void redefinirSenha(Long adminId, Long usuarioId, RedefinirSenhaRequest request) {
        Usuario ator = carregarUsuarioOuFalhar(adminId);
        Usuario alvo = carregarUsuarioOuFalhar(usuarioId);

        alvo.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
        usuarioRepository.save(alvo);

        auditService.registrar(
                ator,
                AcaoAuditoria.REDEFINICAO_SENHA_USUARIO,
                "Usuario",
                alvo.getId(),
                "Senha redefinida pelo administrador para " + alvo.getEmail()
        );
    }

    private Usuario carregarUsuarioOuFalhar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));
    }

    private UnidadeSaude buscarUnidadeOuNula(Long unidadeId) {
        if (unidadeId == null) {
            return null;
        }
        return unidadeSaudeRepository.findById(unidadeId)
                .orElseThrow(() -> new ResourceNotFoundException("Unidade de saude nao encontrada."));
    }

    private CategoriaProfissional buscarCategoriaOuNula(Long categoriaId) {
        if (categoriaId == null) {
            return null;
        }
        return categoriaProfissionalRepository.findById(categoriaId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria profissional nao encontrada."));
    }
}
