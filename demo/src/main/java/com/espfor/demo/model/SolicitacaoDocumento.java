package com.espfor.demo.model;

import com.espfor.demo.model.enums.StatusSolicitacaoDocumento;
import com.espfor.demo.model.enums.TipoSolicitacaoDocumento;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Table(name = "solicitacoes_documento")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SolicitacaoDocumento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(columnDefinition = "INTEGER")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aluno_id")
    private Usuario aluno;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "curso_id")
    private Curso curso;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "turma_id")
    private Turma turma;

    @Enumerated(EnumType.STRING)
    private TipoSolicitacaoDocumento tipo;

    @Enumerated(EnumType.STRING)
    private StatusSolicitacaoDocumento status;

    @Column(name = "justificativa_recusa")
    private String justificativaRecusa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "modelo_id")
    private ModeloDocumento modelo;

    @Column(name = "arquivo_pdf_path")
    private String arquivoPdfPath;

    @Column(name = "codigo_autenticidade")
    private String codigoAutenticidade;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analisado_por_id")
    private Usuario analisadoPor;

    @Column(name = "solicitado_em", columnDefinition = "TEXT")
    private LocalDateTime solicitadoEm;

    @Column(name = "analisado_em", columnDefinition = "TEXT")
    private LocalDateTime analisadoEm;
}