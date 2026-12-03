package com.espfor.demo.repository;

import com.espfor.demo.model.InscricaoCurso;
import com.espfor.demo.model.enums.StatusInscricaoCurso;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InscricaoCursoRepository extends JpaRepository<InscricaoCurso, Long> {

    boolean existsByCursoIdAndAlunoId(Long cursoId, Long alunoId);

    boolean existsByCursoId(Long cursoId);

    long countByCursoIdAndStatus(Long cursoId, StatusInscricaoCurso status);

    long countByStatus(StatusInscricaoCurso status);

    @Query("SELECT i.curso.id, COUNT(i) FROM InscricaoCurso i WHERE i.curso.id IN :cursoIds AND i.status = :status GROUP BY i.curso.id")
    List<Object[]> countByCursoIdsAndStatus(@Param("cursoIds") List<Long> cursoIds, @Param("status") StatusInscricaoCurso status);

    @EntityGraph(attributePaths = {"curso", "curso.projeto", "aluno", "analisadoPor"})
    Optional<InscricaoCurso> findWithDetalhesById(Long id);

    @EntityGraph(attributePaths = {"curso", "curso.projeto", "aluno", "analisadoPor"})
    Optional<InscricaoCurso> findWithDetalhesByCursoIdAndAlunoId(Long cursoId, Long alunoId);

    @EntityGraph(attributePaths = {"curso", "curso.projeto", "aluno", "analisadoPor"})
    List<InscricaoCurso> findByAlunoIdOrderByCriadoEmDesc(Long alunoId);

    @EntityGraph(attributePaths = {"curso", "curso.projeto", "aluno", "aluno.unidadeSaude", "analisadoPor"})
    List<InscricaoCurso> findAllByOrderByCriadoEmDesc();

    @EntityGraph(attributePaths = {"curso", "curso.projeto", "aluno", "analisadoPor"})
    List<InscricaoCurso> findByCursoIdOrderByCriadoEmAsc(Long cursoId);

    @EntityGraph(attributePaths = {"curso", "curso.projeto", "aluno", "analisadoPor"})
    List<InscricaoCurso> findByStatusOrderByCriadoEmAsc(StatusInscricaoCurso status);

    @EntityGraph(attributePaths = {"curso", "curso.projeto", "aluno", "analisadoPor"})
    List<InscricaoCurso> findByCursoIdAndStatusOrderByCriadoEmAsc(Long cursoId, StatusInscricaoCurso status);

    @Query("""
            SELECT i FROM InscricaoCurso i
            JOIN FETCH i.aluno
            WHERE i.curso.id = :cursoId
              AND i.status = :status
              AND NOT EXISTS (
                  SELECT 1 FROM MatriculaTurma m
                  WHERE m.turma.curso.id = :cursoId
                    AND m.aluno.id = i.aluno.id
              )
            ORDER BY i.analisadoEm ASC, i.criadoEm ASC
            """)
    List<InscricaoCurso> findAprovadasDisponiveisParaEnturmacao(
            @Param("cursoId") Long cursoId,
            @Param("status") StatusInscricaoCurso status
    );
}
