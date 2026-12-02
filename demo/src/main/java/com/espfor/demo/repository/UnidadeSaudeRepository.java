package com.espfor.demo.repository;

import com.espfor.demo.model.UnidadeSaude;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UnidadeSaudeRepository extends JpaRepository<UnidadeSaude, Long> {

    List<UnidadeSaude> findAllByOrderByNomeAsc();

    List<UnidadeSaude> findAllByAtivoTrueOrderByNomeAsc();

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
}
