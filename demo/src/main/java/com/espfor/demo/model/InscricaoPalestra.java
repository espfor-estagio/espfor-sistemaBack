package com.espfor.demo.model;

import com.espfor.demo.model.enums.StatusPresencaPalestra;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "inscricoes_palestras",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_inscricoes_palestra_aluno", columnNames = {"palestra_id", "aluno_id"}),
                @UniqueConstraint(name = "uq_inscricoes_palestra_cpf", columnNames = {"palestra_id", "cpf_aluno"})
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InscricaoPalestra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", columnDefinition = "INTEGER")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "palestra_id", nullable = false)
    private Palestra palestra;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aluno_id", nullable = false)
    private Usuario aluno;

    @Column(name = "cpf_aluno", nullable = false, length = 11)
    private String cpfAluno;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unidade_saude_id", nullable = false)
    private UnidadeSaude unidadeSaude;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_presenca", nullable = false, length = 20)
    private StatusPresencaPalestra statusPresenca;

    @Builder.Default
    @Column(name = "confirmado_via_pin", nullable = false)
    private Boolean confirmadoViaPin = false;

    @Column(name = "confirmado_em", length = 40)
    private LocalDateTime confirmadoEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "validado_manualmente_por_id")
    private Usuario validadoManualmentePor;

    @Column(name = "criado_em", nullable = false, length = 40)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false, length = 40)
    private LocalDateTime atualizadoEm;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        this.criadoEm = now;
        this.atualizadoEm = now;
        if (this.statusPresenca == null) {
            this.statusPresenca = StatusPresencaPalestra.INSCRITO;
        }
        if (this.confirmadoViaPin == null) {
            this.confirmadoViaPin = false;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.atualizadoEm = LocalDateTime.now().withNano(0);
    }
}
