package com.espfor.demo.service;

import com.espfor.demo.dto.auth.AuthResponse;
import com.espfor.demo.dto.auth.LoginRequest;
import com.espfor.demo.dto.auth.RegisterRequest;
import com.espfor.demo.dto.usuario.UsuarioResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ConflictException;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.CategoriaProfissional;
import com.espfor.demo.model.UnidadeSaude;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.StatusUsuario;
import com.espfor.demo.repository.CategoriaProfissionalRepository;
import com.espfor.demo.repository.UnidadeSaudeRepository;
import com.espfor.demo.repository.UsuarioRepository;
import com.espfor.demo.security.AuthenticatedUser;
import com.espfor.demo.security.JwtService;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final UnidadeSaudeRepository unidadeSaudeRepository;
    private final CategoriaProfissionalRepository categoriaProfissionalRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadCredentialsException("Credenciais invalidas."));

        if (!passwordEncoder.matches(request.senha(), usuario.getSenhaHash())) {
            throw new BadCredentialsException("Credenciais invalidas.");
        }

        if (usuario.getStatus() == StatusUsuario.PENDENTE) {
            throw new ForbiddenOperationException("Seu cadastro esta pendente de aprovacao pela coordenacao ou secretaria.");
        }
        if (usuario.getStatus() == StatusUsuario.RECUSADO) {
            String motivo = usuario.getJustificativaRecusa() != null && !usuario.getJustificativaRecusa().isBlank()
                    ? " Motivo: " + usuario.getJustificativaRecusa()
                    : "";
            throw new ForbiddenOperationException("Seu cadastro foi recusado." + motivo);
        }
        if (usuario.getStatus() == StatusUsuario.BLOQUEADO) {
            throw new ForbiddenOperationException("Sua conta esta bloqueada. Entre em contato com o administrador.");
        }

        AuthenticatedUser principal = new AuthenticatedUser(usuario);
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), UsuarioResponse.fromEntity(usuario));
    }

    @Transactional
    public UsuarioResponse register(RegisterRequest request) {
        if (!request.perfil().isAutoCadastroPermitido()) {
            throw new BusinessException("Auto-cadastro permitido apenas para os perfis ALUNO, PROFESSOR ou PALESTRANTE.");
        }

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        String normalizedCpf = CpfUtils.normalize(request.cpf());

        if (usuarioRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("Ja existe um usuario cadastrado com este e-mail.");
        }
        if (usuarioRepository.existsByCpf(normalizedCpf)) {
            throw new ConflictException("Ja existe um usuario cadastrado com este CPF.");
        }

        UnidadeSaude unidadeSaude = resolveUnidadeSaude(request.unidadeSaudeId());
        CategoriaProfissional categoriaProfissional = resolveCategoriaProfissional(request.categoriaProfissionalId());

        Usuario usuario = Usuario.builder()
                .nome(request.nome().trim())
                .email(normalizedEmail)
                .cpf(normalizedCpf)
                .senhaHash(passwordEncoder.encode(request.senha()))
                .telefone(request.telefone() != null ? request.telefone().trim() : null)
                .perfil(request.perfil())
                .status(StatusUsuario.PENDENTE)
                .unidadeSaude(unidadeSaude)
                .categoriaProfissional(categoriaProfissional)
                .build();

        Usuario saved = usuarioRepository.save(usuario);
        return UsuarioResponse.fromEntity(saved);
    }

    private UnidadeSaude resolveUnidadeSaude(Long unidadeSaudeId) {
        if (unidadeSaudeId == null) {
            return null;
        }
        UnidadeSaude unidade = unidadeSaudeRepository.findById(unidadeSaudeId)
                .orElseThrow(() -> new ResourceNotFoundException("Unidade de saude nao encontrada."));
        if (!Boolean.TRUE.equals(unidade.getAtivo())) {
            throw new BusinessException("A unidade de saude selecionada esta inativa.");
        }
        return unidade;
    }

    private CategoriaProfissional resolveCategoriaProfissional(Long categoriaId) {
        if (categoriaId == null) {
            return null;
        }
        CategoriaProfissional categoria = categoriaProfissionalRepository.findById(categoriaId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria profissional nao encontrada."));
        if (!Boolean.TRUE.equals(categoria.getAtivo())) {
            throw new BusinessException("A categoria profissional selecionada esta inativa.");
        }
        return categoria;
    }
}
