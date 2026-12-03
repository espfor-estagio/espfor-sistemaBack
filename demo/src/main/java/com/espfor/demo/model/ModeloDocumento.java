package com.espfor.demo.model;

import com.espfor.demo.model.enums.TipoModeloDocumento;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Table(name = "modelos_documento")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModeloDocumento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(columnDefinition = "INTEGER")
    private Long id;

    private String nome;

    @Enumerated(EnumType.STRING)
    private TipoModeloDocumento tipo;

    @Column(name = "conteudo_html", columnDefinition = "TEXT")
    private String conteudoHtml;

    @Column(columnDefinition = "INTEGER")
    private Boolean ativo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "criado_por_id")
    private Usuario criadoPor;

    @Column(name = "atualizado_em", columnDefinition = "TEXT")
    private LocalDateTime atualizadoEm;
}