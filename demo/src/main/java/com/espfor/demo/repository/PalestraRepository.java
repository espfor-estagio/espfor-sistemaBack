package com.espfor.demo.repository;

import com.espfor.demo.model.Palestra;
import com.espfor.demo.model.enums.StatusPalestra;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PalestraRepository extends JpaRepository<Palestra, Long> {

    @EntityGraph(attributePaths = {"palestrante", "criadoPor"})
    Optional<Palestra> findWithDetalhesById(Long id);

    @EntityGraph(attributePaths = {"palestrante", "criadoPor"})
    List<Palestra> findAllByOrderByDataEventoDescHorarioInicioDesc();

    @EntityGraph(attributePaths = {"palestrante", "criadoPor"})
    List<Palestra> findByStatusOrderByDataEventoAscHorarioInicioAsc(StatusPalestra status);

    @EntityGraph(attributePaths = {"palestrante", "criadoPor"})
    List<Palestra> findByStatusInOrderByDataEventoAscHorarioInicioAsc(Collection<StatusPalestra> statuses);

    @EntityGraph(attributePaths = {"palestrante", "criadoPor"})
    List<Palestra> findByStatusAndDataEventoGreaterThanEqualOrderByDataEventoAscHorarioInicioAsc(
            StatusPalestra status,
            LocalDate dataEvento
    );

    @EntityGraph(attributePaths = {"palestrante", "criadoPor"})
    List<Palestra> findByPalestranteIdOrderByDataEventoAscHorarioInicioAsc(Long palestranteId);

    @EntityGraph(attributePaths = {"palestrante"})
    List<Palestra> findByStatus(StatusPalestra status);
}
