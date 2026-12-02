package com.espfor.demo.dto.auth;

import com.espfor.demo.model.enums.PerfilUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Nome e obrigatorio.")
        @Size(max = 150, message = "Nome deve ter no maximo 150 caracteres.")
        String nome,

        @NotBlank(message = "E-mail e obrigatorio.")
        @Email(message = "E-mail invalido.")
        @Size(max = 150, message = "E-mail deve ter no maximo 150 caracteres.")
        String email,

        @NotBlank(message = "CPF e obrigatorio.")
        String cpf,

        @NotBlank(message = "Senha e obrigatoria.")
        @Size(min = 6, max = 100, message = "Senha deve ter entre 6 e 100 caracteres.")
        String senha,

        @Size(max = 30, message = "Telefone deve ter no maximo 30 caracteres.")
        String telefone,

        @NotNull(message = "Perfil desejado e obrigatorio (ALUNO, PROFESSOR ou PALESTRANTE).")
        PerfilUsuario perfil,

        Long unidadeSaudeId,

        Long categoriaProfissionalId
) {
}
