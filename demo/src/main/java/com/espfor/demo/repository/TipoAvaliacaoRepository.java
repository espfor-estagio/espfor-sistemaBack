package com.espfor.demo.repository;

import com.espfor.demo.model.TipoAvaliacao;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoAvaliacaoRepository extends JpaRepository<TipoAvaliacao, Long> {

    List<TipoAvaliacao> findAllByOrderByNomeAsc();

    List<TipoAvaliacao> findAllByAtivoTrueOrderByNomeAsc();

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
}
