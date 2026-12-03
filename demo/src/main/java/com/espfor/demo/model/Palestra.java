package com.espfor.demo.model;

import com.espfor.demo.model.enums.StatusPalestra;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "palestras")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Palestra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", columnDefinition = "INTEGER")
    private Long id;

    @Column(name = "titulo", nullable = false, length = 200)
    private String titulo;

    @Column(name = "descricao", columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "data_evento", nullable = false, length = 20)
    private LocalDate dataEvento;

    @Column(name = "horario_inicio", nullable = false, length = 10)
    private LocalTime horarioInicio;

    @Column(name = "horario_fim", nullable = false, length = 10)
    private LocalTime horarioFim;

    @Column(name = "local_ou_link", nullable = false, length = 255)
    private String localOuLink;

    @Column(name = "limite_vagas", nullable = false)
    private Integer limiteVagas;

    @Column(name = "banner_path", length = 500)
    private String bannerPath;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "palestrante_id", nullable = false)
    private Usuario palestrante;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private StatusPalestra status;

    @Column(name = "codigo_pin", length = 12)
    private String codigoPin;

    @Builder.Default
    @Column(name = "pin_liberado", nullable = false)
    private Boolean pinLiberado = false;

    @Column(name = "pin_atualizado_em", length = 40)
    private LocalDateTime pinAtualizadoEm;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "criado_por_id", nullable = false)
    private Usuario criadoPor;

    @Column(name = "criado_em", nullable = false, length = 40)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false, length = 40)
    private LocalDateTime atualizadoEm;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        this.criadoEm = now;
        this.atualizadoEm = now;
        if (this.status == null) {
            this.status = StatusPalestra.RASCUNHO;
        }
        if (this.pinLiberado == null) {
            this.pinLiberado = false;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.atualizadoEm = LocalDateTime.now().withNano(0);
    }
}
