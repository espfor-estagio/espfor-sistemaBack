package com.espfor.demo.repository;

import com.espfor.demo.model.ParametroInstitucional;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParametroInstitucionalRepository extends JpaRepository<ParametroInstitucional, Long> {

    Optional<ParametroInstitucional> findFirstByOrderByIdAsc();
}
