package com.espfor.demo.model;

import com.espfor.demo.model.enums.PapelCertificado;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Table(name = "certificados_palestra")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CertificadoPalestra {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(columnDefinition = "INTEGER")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "palestra_id")
    private Palestra palestra;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    private PapelCertificado papel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "modelo_id")
    private ModeloDocumento modelo;

    @Column(name = "arquivo_pdf_path")
    private String arquivoPdfPath;

    @Column(name = "codigo_autenticidade")
    private String codigoAutenticidade;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "emitido_por_id")
    private Usuario emitidoPor;

    @Column(name = "emitido_em", columnDefinition = "TEXT")
    private LocalDateTime emitidoEm;
}