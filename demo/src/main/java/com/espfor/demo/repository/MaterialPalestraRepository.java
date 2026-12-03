package com.espfor.demo.repository;

import com.espfor.demo.model.MaterialPalestra;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaterialPalestraRepository extends JpaRepository<MaterialPalestra, Long> {

    long countByPalestraId(Long palestraId);

    @EntityGraph(attributePaths = {"palestra", "enviadoPor"})
    List<MaterialPalestra> findByPalestraIdOrderByCriadoEmDesc(Long palestraId);

    @EntityGraph(attributePaths = {"palestra", "enviadoPor"})
    Optional<MaterialPalestra> findWithDetalhesByIdAndPalestraId(Long id, Long palestraId);
}
