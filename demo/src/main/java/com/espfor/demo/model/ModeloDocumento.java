package com.espfor.demo.model;

import com.espfor.demo.model.enums.TipoModeloDocumento;
import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "modelos_documento")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ModeloDocumento {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nome;
    @Enumerated(EnumType.STRING)
    private TipoModeloDocumento tipo;
    @Column(name = "conteudo_html", columnDefinition = "TEXT")
    private String conteudoHtml;
    private Boolean ativo;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "criado_por_id")
    private Usuario criadoPor;
    @Column(name = "atualizado_em")
    private String atualizadoEm;
}