package com.espfor.demo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "turmas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Turma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", columnDefinition = "INTEGER")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "curso_id", nullable = false)
    private Curso curso;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "professor_id")
    private Usuario professor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tipo_avaliacao_id")
    private TipoAvaliacao tipoAvaliacao;

    @Column(name = "nome", nullable = false, length = 150)
    private String nome;

    @Column(name = "dias_semana", nullable = false, length = 150)
    private String diasSemana;

    @Column(name = "horarios", nullable = false, length = 150)
    private String horarios;

    @Column(name = "sala_ambiente", length = 150)
    private String salaAmbiente;

    @Column(name = "data_inicio", nullable = false, length = 20)
    private LocalDate dataInicio;

    @Column(name = "data_fim", nullable = false, length = 20)
    private LocalDate dataFim;

    @Column(name = "limite_vagas", nullable = false)
    private Integer limiteVagas;

    @Builder.Default
    @OneToMany(mappedBy = "turma")
    @OrderBy("matriculadoEm ASC")
    private List<MatriculaTurma> matriculas = new ArrayList<>();

    @Column(name = "criado_em", nullable = false, length = 40)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false, length = 40)
    private LocalDateTime atualizadoEm;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        this.criadoEm = now;
        this.atualizadoEm = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.atualizadoEm = LocalDateTime.now().withNano(0);
    }
}
