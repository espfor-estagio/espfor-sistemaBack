package com.espfor.demo.dto.usuario;

import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusUsuario;
import java.time.LocalDateTime;

public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        String cpf,
        String telefone,
        PerfilUsuario perfil,
        StatusUsuario status,
        String justificativaRecusa,
        Long unidadeSaudeId,
        String unidadeSaudeNome,
        Long categoriaProfissionalId,
        String categoriaProfissionalNome,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static UsuarioResponse fromEntity(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getCpf(),
                usuario.getTelefone(),
                usuario.getPerfil(),
                usuario.getStatus(),
                usuario.getJustificativaRecusa(),
                usuario.getUnidadeSaude() != null ? usuario.getUnidadeSaude().getId() : null,
                usuario.getUnidadeSaude() != null ? usuario.getUnidadeSaude().getNome() : null,
                usuario.getCategoriaProfissional() != null ? usuario.getCategoriaProfissional().getId() : null,
                usuario.getCategoriaProfissional() != null ? usuario.getCategoriaProfissional().getNome() : null,
                usuario.getCriadoEm(),
                usuario.getAtualizadoEm()
        );
    }
}
