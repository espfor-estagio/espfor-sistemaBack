package com.espfor.demo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "parametros_institucionais")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParametroInstitucional {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", columnDefinition = "INTEGER")
    private Long id;

    @Column(name = "nome_instituicao", nullable = false, length = 200)
    private String nomeInstituicao;

    @Column(name = "sigla_instituicao", length = 50)
    private String siglaInstituicao;

    @Column(name = "logo_path", length = 500)
    private String logoPath;

    @Column(name = "nome_diretor", length = 150)
    private String nomeDiretor;

    @Column(name = "cargo_diretor", length = 150)
    private String cargoDiretor;

    @Column(name = "assinatura_path", length = 500)
    private String assinaturaPath;

    @Column(name = "template_cabecalho", columnDefinition = "TEXT")
    private String templateCabecalho;

    @Column(name = "template_rodape", columnDefinition = "TEXT")
    private String templateRodape;

    @Column(name = "atualizado_em", nullable = false, length = 40)
    private LocalDateTime atualizadoEm;

    @PrePersist
    @PreUpdate
    protected void onTouch() {
        this.atualizadoEm = LocalDateTime.now().withNano(0);
    }
}
