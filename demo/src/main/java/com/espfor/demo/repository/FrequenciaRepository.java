package com.espfor.demo.repository;

import com.espfor.demo.model.Frequencia;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FrequenciaRepository extends JpaRepository<Frequencia, Long> {

    @EntityGraph(attributePaths = {"aluno", "registradoPor", "turma"})
    List<Frequencia> findByTurmaIdAndDataAulaOrderByAlunoNomeAsc(Long turmaId, LocalDate dataAula);

    @EntityGraph(attributePaths = {"aluno", "registradoPor", "turma"})
    List<Frequencia> findByTurmaIdOrderByDataAulaDescAlunoNomeAsc(Long turmaId);

    @EntityGraph(attributePaths = {"aluno", "registradoPor", "turma"})
    List<Frequencia> findByTurmaIdAndAlunoIdOrderByDataAulaAsc(Long turmaId, Long alunoId);

    Optional<Frequencia> findByTurmaIdAndAlunoIdAndDataAula(Long turmaId, Long alunoId, LocalDate dataAula);

    List<Frequencia> findByAlunoIdAndTurmaCursoId(Long alunoId, Long cursoId);

    @EntityGraph(attributePaths = {"turma", "turma.curso", "aluno"})
    List<Frequencia> findAllByOrderByDataAulaDesc();
}
