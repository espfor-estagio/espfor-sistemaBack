package com.espfor.demo.repository;

import com.espfor.demo.model.CategoriaProfissional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaProfissionalRepository extends JpaRepository<CategoriaProfissional, Long> {

    List<CategoriaProfissional> findAllByOrderByNomeAsc();

    List<CategoriaProfissional> findAllByAtivoTrueOrderByNomeAsc();

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
}
