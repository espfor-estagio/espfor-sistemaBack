package com.espfor.demo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Table(name = "palestras_lembretes_enviados")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PalestraLembreteEnviado {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(columnDefinition = "INTEGER")
    private Long id;

    @Column(name = "palestra_id", columnDefinition = "INTEGER")
    private Long palestraId;

    @Column(name = "tipo_lembrete")
    private String tipoLembrete;

    @Column(name = "enviado_em", columnDefinition = "TEXT")
    private LocalDateTime enviadoEm;
}