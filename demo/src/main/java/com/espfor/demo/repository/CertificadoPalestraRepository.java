package com.espfor.demo.repository;

import com.espfor.demo.model.CertificadoPalestra;
import com.espfor.demo.model.enums.PapelCertificado;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CertificadoPalestraRepository extends JpaRepository<CertificadoPalestra, Long> {

    @EntityGraph(attributePaths = {"palestra", "usuario", "modelo", "emitidoPor"})
    List<CertificadoPalestra> findByUsuarioIdOrderByEmitidoEmDesc(Long usuarioId);

    @EntityGraph(attributePaths = {"palestra", "usuario", "usuario.unidadeSaude", "modelo", "emitidoPor"})
    List<CertificadoPalestra> findAllByOrderByEmitidoEmDesc();

    @EntityGraph(attributePaths = {"palestra", "usuario", "modelo", "emitidoPor"})
    Optional<CertificadoPalestra> findWithDetalhesById(Long id);

    boolean existsByPalestraIdAndUsuarioIdAndPapel(Long palestraId, Long usuarioId, PapelCertificado papel);
}