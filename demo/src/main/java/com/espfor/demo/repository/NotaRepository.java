package com.espfor.demo.repository;

import com.espfor.demo.model.Nota;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotaRepository extends JpaRepository<Nota, Long> {

    @EntityGraph(attributePaths = {"aluno", "tipoAvaliacao", "lancadoPor", "turma"})
    List<Nota> findByTurmaIdOrderByAlunoNomeAscLancadoEmAsc(Long turmaId);

    @EntityGraph(attributePaths = {"aluno", "tipoAvaliacao", "lancadoPor", "turma"})
    List<Nota> findByTurmaIdAndAlunoIdOrderByLancadoEmAsc(Long turmaId, Long alunoId);

    @EntityGraph(attributePaths = {"aluno", "tipoAvaliacao", "lancadoPor", "turma"})
    Optional<Nota> findWithDetalhesById(Long id);

    List<Nota> findByAlunoIdAndTurmaCursoId(Long alunoId, Long cursoId);

    @EntityGraph(attributePaths = {"turma", "turma.curso", "aluno", "tipoAvaliacao"})
    List<Nota> findAllByOrderByLancadoEmDesc();
}
