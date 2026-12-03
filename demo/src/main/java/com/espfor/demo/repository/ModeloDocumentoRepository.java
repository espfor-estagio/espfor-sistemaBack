package com.espfor.demo.repository;

import com.espfor.demo.model.ModeloDocumento;
import com.espfor.demo.model.enums.TipoModeloDocumento;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModeloDocumentoRepository extends JpaRepository<ModeloDocumento, Long> {

    @EntityGraph(attributePaths = {"criadoPor"})
    List<ModeloDocumento> findAllByOrderByIdDesc();

    List<ModeloDocumento> findByAtivoTrue();

    Optional<ModeloDocumento> findFirstByTipoAndAtivoTrueOrderByIdDesc(TipoModeloDocumento tipo);
}