package com.espfor.demo.repository;

import com.espfor.demo.model.SolicitacaoDocumento;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SolicitacaoDocumentoRepository extends JpaRepository<SolicitacaoDocumento, Long> {

    @EntityGraph(attributePaths = {"aluno", "curso", "turma", "modelo", "analisadoPor"})
    List<SolicitacaoDocumento> findByAlunoIdOrderBySolicitadoEmDesc(Long alunoId);

    @EntityGraph(attributePaths = {"aluno", "aluno.unidadeSaude", "curso", "curso.projeto", "turma", "modelo", "analisadoPor"})
    List<SolicitacaoDocumento> findAllByOrderBySolicitadoEmDesc();

    @EntityGraph(attributePaths = {"aluno", "curso", "turma", "modelo", "analisadoPor"})
    Optional<SolicitacaoDocumento> findWithDetalhesById(Long id);
}