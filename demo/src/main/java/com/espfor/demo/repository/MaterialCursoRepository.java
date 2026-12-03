package com.espfor.demo.repository;

import com.espfor.demo.model.MaterialCurso;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaterialCursoRepository extends JpaRepository<MaterialCurso, Long> {

    @EntityGraph(attributePaths = {"curso", "turma", "enviadoPor"})
    List<MaterialCurso> findByTurmaIdOrderByCriadoEmDesc(Long turmaId);

    @EntityGraph(attributePaths = {"curso", "turma", "enviadoPor"})
    List<MaterialCurso> findByTurmaIdInOrderByCriadoEmDesc(Collection<Long> turmaIds);

    @EntityGraph(attributePaths = {"curso", "turma", "enviadoPor"})
    Optional<MaterialCurso> findWithDetalhesByIdAndTurmaId(Long id, Long turmaId);
}
