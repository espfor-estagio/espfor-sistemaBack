package com.espfor.demo.model;

import com.espfor.demo.model.enums.TipoNotificacao;
import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "notificacoes")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class Notificacao {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "destinatario_id")
    private Usuario destinatario;
    private String titulo;
    @Column(columnDefinition = "TEXT")
    private String mensagem;
    @Enumerated(EnumType.STRING)
    private TipoNotificacao tipo;
    private Boolean lida;
    @Column(name = "anexo_tipo")
    private String anexoTipo; 
    @Column(name = "anexo_referencia_id")
    private Long anexoReferenciaId;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "criado_por_id")
    private Usuario criadoPor;
    @Column(name = "criado_em")
    private String criadoEm;
}