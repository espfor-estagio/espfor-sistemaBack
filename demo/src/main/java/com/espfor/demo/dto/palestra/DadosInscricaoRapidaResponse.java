package com.espfor.demo.dto.palestra;

import com.espfor.demo.model.Usuario;

public record DadosInscricaoRapidaResponse(
        Long alunoId,
        String nome,
        String email,
        String cpf,
        String telefone,
        Long unidadeSaudeId,
        String unidadeSaudeNome,
        Long categoriaProfissionalId,
        String categoriaProfissionalNome
) {
    public static DadosInscricaoRapidaResponse fromUsuario(Usuario aluno) {
        return new DadosInscricaoRapidaResponse(
                aluno.getId(),
                aluno.getNome(),
                aluno.getEmail(),
                aluno.getCpf(),
                aluno.getTelefone(),
                aluno.getUnidadeSaude() != null ? aluno.getUnidadeSaude().getId() : null,
                aluno.getUnidadeSaude() != null ? aluno.getUnidadeSaude().getNome() : null,
                aluno.getCategoriaProfissional() != null ? aluno.getCategoriaProfissional().getId() : null,
                aluno.getCategoriaProfissional() != null ? aluno.getCategoriaProfissional().getNome() : null
        );
    }
}
