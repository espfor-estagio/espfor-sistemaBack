package com.espfor.demo.repository;

import com.espfor.demo.model.Notificacao;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    @EntityGraph(attributePaths = {"destinatario", "criadoPor"})
    List<Notificacao> findByDestinatarioIdOrderByCriadoEmDesc(Long destinatarioId);

    @EntityGraph(attributePaths = {"destinatario", "criadoPor"})
    Optional<Notificacao> findWithDetalhesById(Long id);

    long countByDestinatarioIdAndLidaFalse(Long destinatarioId);
}