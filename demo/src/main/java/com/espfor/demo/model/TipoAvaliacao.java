package com.espfor.demo.model;

import com.espfor.demo.model.enums.EscalaTipo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "tipos_avaliacao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TipoAvaliacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", columnDefinition = "INTEGER")
    private Long id;

    @Column(name = "nome", nullable = false, unique = true, length = 150)
    private String nome;

    @Column(name = "descricao", length = 255)
    private String descricao;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "escala_tipo", nullable = false, length = 30)
    private EscalaTipo escalaTipo = EscalaTipo.NUMERICA;

    @Column(name = "valor_minimo")
    private Double valorMinimo;

    @Column(name = "valor_maximo")
    private Double valorMaximo;

    @Builder.Default
    @Column(name = "ativo", nullable = false)
    private Boolean ativo = true;

    @Column(name = "criado_em", nullable = false, length = 40)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false, length = 40)
    private LocalDateTime atualizadoEm;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        this.criadoEm = now;
        this.atualizadoEm = now;
        if (this.ativo == null) {
            this.ativo = true;
        }
        if (this.escalaTipo == null) {
            this.escalaTipo = EscalaTipo.NUMERICA;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.atualizadoEm = LocalDateTime.now().withNano(0);
    }
}
