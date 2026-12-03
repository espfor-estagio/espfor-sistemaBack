package com.espfor.demo.repository;

import com.espfor.demo.model.PalestraLembreteEnviado;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PalestraLembreteEnviadoRepository extends JpaRepository<PalestraLembreteEnviado, Long> {

    boolean existsByPalestraIdAndTipoLembrete(Long palestraId, String tipoLembrete);
}