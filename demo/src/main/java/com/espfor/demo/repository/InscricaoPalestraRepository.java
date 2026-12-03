package com.espfor.demo.repository;

import com.espfor.demo.model.InscricaoPalestra;
import com.espfor.demo.model.enums.StatusPresencaPalestra;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InscricaoPalestraRepository extends JpaRepository<InscricaoPalestra, Long> {

    long countByPalestraId(Long palestraId);

    long countByPalestraIdAndStatusPresenca(Long palestraId, StatusPresencaPalestra statusPresenca);

    boolean existsByPalestraIdAndAlunoId(Long palestraId, Long alunoId);

    boolean existsByPalestraIdAndCpfAluno(Long palestraId, String cpfAluno);

    boolean existsByPalestraIdAndCpfAlunoAndConfirmadoViaPinTrue(Long palestraId, String cpfAluno);

    @EntityGraph(attributePaths = {"palestra", "palestra.palestrante", "aluno", "unidadeSaude", "validadoManualmentePor"})
    Optional<InscricaoPalestra> findWithDetalhesByIdAndPalestraId(Long id, Long palestraId);

    @EntityGraph(attributePaths = {"palestra", "palestra.palestrante", "aluno", "unidadeSaude", "validadoManualmentePor"})
    Optional<InscricaoPalestra> findByPalestraIdAndAlunoId(Long palestraId, Long alunoId);

    @EntityGraph(attributePaths = {"palestra", "palestra.palestrante", "aluno", "unidadeSaude", "validadoManualmentePor"})
    List<InscricaoPalestra> findByPalestraIdOrderByCriadoEmAsc(Long palestraId);

    @EntityGraph(attributePaths = {"palestra", "palestra.palestrante", "aluno", "unidadeSaude", "validadoManualmentePor"})
    List<InscricaoPalestra> findByAlunoIdOrderByCriadoEmDesc(Long alunoId);

    @EntityGraph(attributePaths = {"palestra", "palestra.palestrante", "aluno", "unidadeSaude", "validadoManualmentePor"})
    List<InscricaoPalestra> findAllByOrderByCriadoEmDesc();

    @EntityGraph(attributePaths = {"aluno", "palestra"})
    List<InscricaoPalestra> findByPalestraId(Long palestraId);

    @EntityGraph(attributePaths = {"aluno", "palestra"})
    List<InscricaoPalestra> findByPalestraIdAndStatusPresenca(Long palestraId, StatusPresencaPalestra statusPresenca);
}
