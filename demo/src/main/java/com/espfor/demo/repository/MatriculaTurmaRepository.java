package com.espfor.demo.repository;

import com.espfor.demo.model.MatriculaTurma;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MatriculaTurmaRepository extends JpaRepository<MatriculaTurma, Long> {

    long countByTurmaId(Long turmaId);

    @Query("SELECT m.turma.id, COUNT(m) FROM MatriculaTurma m WHERE m.turma.id IN :turmaIds GROUP BY m.turma.id")
    List<Object[]> countByTurmaIds(@Param("turmaIds") List<Long> turmaIds);

    boolean existsByTurmaIdAndAlunoId(Long turmaId, Long alunoId);

    boolean existsByTurmaCursoIdAndAlunoId(Long cursoId, Long alunoId);

    @EntityGraph(attributePaths = {"turma", "aluno", "inscricao"})
    Optional<MatriculaTurma> findByTurmaIdAndAlunoId(Long turmaId, Long alunoId);

    @EntityGraph(attributePaths = {"turma", "aluno", "inscricao"})
    List<MatriculaTurma> findByTurmaIdOrderByMatriculadoEmAsc(Long turmaId);

    @EntityGraph(attributePaths = {"turma", "turma.curso", "turma.professor", "turma.tipoAvaliacao", "aluno", "inscricao"})
    List<MatriculaTurma> findByAlunoIdOrderByMatriculadoEmDesc(Long alunoId);

    @EntityGraph(attributePaths = {"turma", "turma.curso", "turma.professor", "turma.tipoAvaliacao", "aluno", "inscricao"})
    List<MatriculaTurma> findByAlunoIdAndTurmaCursoIdOrderByMatriculadoEmDesc(Long alunoId, Long cursoId);

    @EntityGraph(attributePaths = {"turma", "turma.curso", "turma.professor", "turma.tipoAvaliacao", "aluno", "inscricao"})
    Optional<MatriculaTurma> findWithDetalhesByAlunoIdAndTurmaId(Long alunoId, Long turmaId);

    @EntityGraph(attributePaths = {"aluno", "turma"})
    List<MatriculaTurma> findByTurmaId(Long turmaId);

    @EntityGraph(attributePaths = {"aluno", "turma"})
    List<MatriculaTurma> findByTurmaCursoId(Long cursoId);

    @EntityGraph(attributePaths = {"turma", "turma.curso", "turma.curso.projeto", "turma.professor", "aluno", "aluno.unidadeSaude", "inscricao"})
    List<MatriculaTurma> findAllByOrderByMatriculadoEmDesc();
}
