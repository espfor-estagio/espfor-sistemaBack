package com.espfor.demo.service;

import com.espfor.demo.dto.usuario.AlterarSenhaRequest;
import com.espfor.demo.dto.usuario.AtualizarPerfilRequest;
import com.espfor.demo.dto.usuario.UsuarioResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ConflictException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.CategoriaProfissional;
import com.espfor.demo.model.UnidadeSaude;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.repository.CategoriaProfissionalRepository;
import com.espfor.demo.repository.UnidadeSaudeRepository;
import com.espfor.demo.repository.UsuarioRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PerfilService {

    private final UsuarioRepository usuarioRepository;
    private final UnidadeSaudeRepository unidadeSaudeRepository;
    private final CategoriaProfissionalRepository categoriaProfissionalRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public UsuarioResponse buscarMeuPerfil(Long usuarioId) {
        Usuario usuario = usuarioRepository.findWithDetalhesById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));
        return UsuarioResponse.fromEntity(usuario);
    }

    @Transactional
    public UsuarioResponse atualizarMeuPerfil(Long usuarioId, AtualizarPerfilRequest request) {
        Usuario usuario = usuarioRepository.findWithDetalhesById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));

        String emailNormalizado = request.email().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(emailNormalizado, usuarioId)) {
            throw new ConflictException("Ja existe outro usuario cadastrado com este e-mail.");
        }

        usuario.setNome(request.nome().trim());
        usuario.setEmail(emailNormalizado);
        usuario.setTelefone(request.telefone() != null ? request.telefone().trim() : null);
        usuario.setUnidadeSaude(buscarUnidadeAtivaOuNula(request.unidadeSaudeId()));
        usuario.setCategoriaProfissional(buscarCategoriaAtivaOuNula(request.categoriaProfissionalId()));

        Usuario atualizado = usuarioRepository.save(usuario);
        return UsuarioResponse.fromEntity(atualizado);
    }

    @Transactional
    public void alterarMinhaSenha(Long usuarioId, AlterarSenhaRequest request) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));

        if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenhaHash())) {
            throw new BusinessException("A senha atual informada esta incorreta.");
        }
        if (passwordEncoder.matches(request.novaSenha(), usuario.getSenhaHash())) {
            throw new BusinessException("A nova senha deve ser diferente da senha atual.");
        }

        usuario.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
        usuarioRepository.save(usuario);
    }

    private UnidadeSaude buscarUnidadeAtivaOuNula(Long unidadeId) {
        if (unidadeId == null) {
            return null;
        }
        UnidadeSaude unidade = unidadeSaudeRepository.findById(unidadeId)
                .orElseThrow(() -> new ResourceNotFoundException("Unidade de saude nao encontrada."));
        if (!Boolean.TRUE.equals(unidade.getAtivo())) {
            throw new BusinessException("A unidade de saude informada esta inativa.");
        }
        return unidade;
    }

    private CategoriaProfissional buscarCategoriaAtivaOuNula(Long categoriaId) {
        if (categoriaId == null) {
            return null;
        }
        CategoriaProfissional categoria = categoriaProfissionalRepository.findById(categoriaId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria profissional nao encontrada."));
        if (!Boolean.TRUE.equals(categoria.getAtivo())) {
            throw new BusinessException("A categoria profissional informada esta inativa.");
        }
        return categoria;
    }
}
