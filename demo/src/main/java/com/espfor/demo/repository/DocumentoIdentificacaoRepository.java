package com.espfor.demo.repository;

import com.espfor.demo.model.DocumentoIdentificacao;
import com.espfor.demo.model.enums.StatusDocumento;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentoIdentificacaoRepository extends JpaRepository<DocumentoIdentificacao, Long> {

    @EntityGraph(attributePaths = {"aluno", "analisadoPor"})
    List<DocumentoIdentificacao> findByAlunoIdOrderByCriadoEmDesc(Long alunoId);

    @EntityGraph(attributePaths = {"aluno", "analisadoPor"})
    Optional<DocumentoIdentificacao> findWithDetalhesById(Long id);

    @EntityGraph(attributePaths = {"aluno", "analisadoPor"})
    List<DocumentoIdentificacao> findAllByOrderByCriadoEmDesc();

    @EntityGraph(attributePaths = {"aluno", "analisadoPor"})
    List<DocumentoIdentificacao> findByStatusOrderByCriadoEmAsc(StatusDocumento status);

    @EntityGraph(attributePaths = {"aluno", "analisadoPor"})
    List<DocumentoIdentificacao> findByAlunoIdAndStatusOrderByCriadoEmDesc(Long alunoId, StatusDocumento status);

    boolean existsByAlunoIdAndStatus(Long alunoId, StatusDocumento status);

    long countByStatus(StatusDocumento status);
}
