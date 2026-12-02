package com.espfor.demo.model;

import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.model.enums.PerfilUsuario;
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
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", columnDefinition = "INTEGER")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "autor_id")
    private Usuario autor;

    @Column(name = "autor_email", length = 150)
    private String autorEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "autor_perfil", length = 30)
    private PerfilUsuario autorPerfil;

    @Enumerated(EnumType.STRING)
    @Column(name = "acao", nullable = false, length = 80)
    private AcaoAuditoria acao;

    @Column(name = "entidade", nullable = false, length = 80)
    private String entidade;

    @Column(name = "entidade_id", columnDefinition = "INTEGER")
    private Long entidadeId;

    @Column(name = "detalhes", columnDefinition = "TEXT")
    private String detalhes;

    @Column(name = "criado_em", nullable = false, length = 40)
    private LocalDateTime criadoEm;

    @PrePersist
    protected void onCreate() {
        if (this.criadoEm == null) {
            this.criadoEm = LocalDateTime.now().withNano(0);
        }
    }
}
