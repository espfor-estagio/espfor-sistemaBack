package com.espfor.demo.repository;

import com.espfor.demo.model.Turma;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TurmaRepository extends JpaRepository<Turma, Long> {

    @EntityGraph(attributePaths = {"curso", "curso.projeto", "professor", "tipoAvaliacao"})
    List<Turma> findAllByOrderByDataInicioDescNomeAsc();

    @EntityGraph(attributePaths = {"curso", "professor", "tipoAvaliacao"})
    List<Turma> findByCursoIdOrderByDataInicioAscNomeAsc(Long cursoId);

    @EntityGraph(attributePaths = {"curso", "professor", "tipoAvaliacao"})
    Optional<Turma> findWithDetalhesById(Long id);

    @EntityGraph(attributePaths = {"curso", "professor", "tipoAvaliacao"})
    List<Turma> findByProfessorIdOrderByDataInicioDescNomeAsc(Long professorId);

    @EntityGraph(attributePaths = {"curso", "professor", "tipoAvaliacao"})
    List<Turma> findByProfessorIdAndCursoIdOrderByDataInicioAscNomeAsc(Long professorId, Long cursoId);

    boolean existsByCursoId(Long cursoId);
}
