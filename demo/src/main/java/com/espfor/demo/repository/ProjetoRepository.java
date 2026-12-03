package com.espfor.demo.repository;

import com.espfor.demo.model.Projeto;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjetoRepository extends JpaRepository<Projeto, Long> {

    @EntityGraph(attributePaths = {"cursos"})
    List<Projeto> findAllByOrderByDataInicioDescNomeAsc();

    @EntityGraph(attributePaths = {"cursos"})
    Optional<Projeto> findWithCursosById(Long id);
}
