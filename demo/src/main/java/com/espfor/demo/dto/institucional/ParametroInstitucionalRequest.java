package com.espfor.demo.dto.institucional;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ParametroInstitucionalRequest(
        @NotBlank(message = "Nome da instituicao e obrigatorio.")
        @Size(max = 200, message = "Nome da instituicao deve ter no maximo 200 caracteres.")
        String nomeInstituicao,

        @Size(max = 50, message = "Sigla deve ter no maximo 50 caracteres.")
        String siglaInstituicao,

        @Size(max = 150, message = "Nome do diretor deve ter no maximo 150 caracteres.")
        String nomeDiretor,

        @Size(max = 150, message = "Cargo do diretor deve ter no maximo 150 caracteres.")
        String cargoDiretor,

        String templateCabecalho,

        String templateRodape
) {
}
