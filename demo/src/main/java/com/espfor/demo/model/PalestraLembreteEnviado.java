package com.espfor.demo.model;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "palestras_lembretes_enviados")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PalestraLembreteEnviado {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "palestra_id")
    private Long palestraId;
    @Column(name = "tipo_lembrete")
    private String tipoLembrete;
    @Column(name = "enviado_em")
    private String enviadoEm;
}