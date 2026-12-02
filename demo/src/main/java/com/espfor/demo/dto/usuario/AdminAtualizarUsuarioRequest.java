package com.espfor.demo.dto.usuario;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminAtualizarUsuarioRequest(
        @NotBlank(message = "Nome e obrigatorio.")
        @Size(max = 150, message = "Nome deve ter no maximo 150 caracteres.")
        String nome,

        @NotBlank(message = "E-mail e obrigatorio.")
        @Email(message = "E-mail invalido.")
        @Size(max = 150, message = "E-mail deve ter no maximo 150 caracteres.")
        String email,

        @NotBlank(message = "CPF e obrigatorio.")
        String cpf,

        @Size(max = 30, message = "Telefone deve ter no maximo 30 caracteres.")
        String telefone,

        Long unidadeSaudeId,

        Long categoriaProfissionalId
) {
}
