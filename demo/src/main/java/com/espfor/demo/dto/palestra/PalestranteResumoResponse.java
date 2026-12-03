package com.espfor.demo.dto.palestra;

import com.espfor.demo.model.Usuario;

public record PalestranteResumoResponse(
        Long id,
        String nome,
        String email,
        String categoriaProfissionalNome
) {
    public static PalestranteResumoResponse fromUsuario(Usuario usuario) {
        return new PalestranteResumoResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getCategoriaProfissional() != null ? usuario.getCategoriaProfissional().getNome() : null
        );
    }
}
