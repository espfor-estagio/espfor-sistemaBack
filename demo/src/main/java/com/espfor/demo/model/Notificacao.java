package com.espfor.demo.model;

import com.espfor.demo.model.enums.TipoNotificacao;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Table(name = "notificacoes")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notificacao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(columnDefinition = "INTEGER")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destinatario_id")
    private Usuario destinatario;

    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String mensagem;

    @Enumerated(EnumType.STRING)
    private TipoNotificacao tipo;

    @Column(columnDefinition = "INTEGER")
    private Boolean lida;

    @Column(name = "anexo_tipo")
    private String anexoTipo;

    @Column(name = "anexo_referencia_id", columnDefinition = "INTEGER")
    private Long anexoReferenciaId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "criado_por_id")
    private Usuario criadoPor;

    @Column(name = "criado_em", columnDefinition = "TEXT")
    private LocalDateTime criadoEm;
}