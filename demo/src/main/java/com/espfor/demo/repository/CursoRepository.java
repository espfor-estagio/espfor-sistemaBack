package com.espfor.demo.repository;

import com.espfor.demo.model.Curso;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CursoRepository extends JpaRepository<Curso, Long> {

    @EntityGraph(attributePaths = {"projeto"})
    List<Curso> findAllByOrderByNomeAsc();

    @EntityGraph(attributePaths = {"projeto"})
    List<Curso> findByAtivoTrueOrderByNomeAsc();

    @EntityGraph(attributePaths = {"projeto"})
    List<Curso> findByProjetoIdOrderByNomeAsc(Long projetoId);

    @EntityGraph(attributePaths = {"projeto"})
    List<Curso> findByProjetoIdAndAtivoTrueOrderByNomeAsc(Long projetoId);

    @EntityGraph(attributePaths = {"projeto"})
    Optional<Curso> findWithProjetoById(Long id);

    List<Curso> findByProjetoId(Long projetoId);
}
