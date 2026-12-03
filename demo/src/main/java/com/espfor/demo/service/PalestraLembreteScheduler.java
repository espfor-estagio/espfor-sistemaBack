package com.espfor.demo.service;

import com.espfor.demo.model.Palestra;
import com.espfor.demo.model.PalestraLembreteEnviado;
import com.espfor.demo.model.enums.StatusPalestra;
import com.espfor.demo.model.enums.TipoNotificacao;
import com.espfor.demo.repository.InscricaoPalestraRepository;
import com.espfor.demo.repository.PalestraLembreteEnviadoRepository;
import com.espfor.demo.repository.PalestraRepository;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class PalestraLembreteScheduler {
    private final PalestraRepository palestraRepo;
    private final InscricaoPalestraRepository inscRepo;
    private final PalestraLembreteEnviadoRepository lembreteRepo;
    private final NotificacaoService notifService;

    @Scheduled(fixedDelay = 900_000)
    @Transactional
    public void dispararLembretesAutomaticos() {
        LocalDateTime agora = LocalDateTime.now();
        for (Palestra p : palestraRepo.findByStatus(StatusPalestra.ABERTA)) {
            LocalDateTime inicio = LocalDateTime.parse(p.getDataEvento() + "T" + p.getHorarioInicio());
            long horas = ChronoUnit.HOURS.between(agora, inicio);
            if (horas >= 22 && horas <= 24) {
                enviarSeNaoEnviado(p, "24H", "Lembrete: palestra amanhã - " + p.getTitulo());
            }
            if (horas >= 1 && horas <= 2) {
                enviarSeNaoEnviado(p, "2H", "Começa em breve: " + p.getTitulo());
            }
        }
    }

    private void enviarSeNaoEnviado(Palestra p, String tipo, String titulo) {
        if (lembreteRepo.existsByPalestraIdAndTipoLembrete(p.getId(), tipo)) return;
        String msg = "Evento: " + p.getTitulo() + " | Data: " + p.getDataEvento() + " " + p.getHorarioInicio() + " | Local: " + p.getLocalOuLink();
        if (p.getPalestrante() != null) {
            notifService.criar(p.getPalestrante(), titulo, msg, TipoNotificacao.LEMBRETE, null, null, null);
        }
        inscRepo.findByPalestraId(p.getId()).forEach(i ->
            notifService.criar(i.getAluno(), titulo, msg, TipoNotificacao.LEMBRETE, null, null, null)
        );
        lembreteRepo.save(PalestraLembreteEnviado.builder()
            .palestraId(p.getId())
            .tipoLembrete(tipo)
            .enviadoEm(LocalDateTime.now())
            .build());
    }
}