package com.espfor.demo.service;

import com.espfor.demo.dto.notificacao.CentralNotificacoesResponse;
import com.espfor.demo.dto.notificacao.EnviarLembreteRequest;
import com.espfor.demo.dto.notificacao.NotificacaoResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.Notificacao;
import com.espfor.demo.model.Palestra;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusUsuario;
import com.espfor.demo.model.enums.TipoNotificacao;
import com.espfor.demo.repository.MatriculaTurmaRepository;
import com.espfor.demo.repository.NotificacaoRepository;
import com.espfor.demo.repository.PalestraRepository;
import com.espfor.demo.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificacaoService {

    private final NotificacaoRepository notifRepo;
    private final UsuarioRepository usuarioRepo;
    private final MatriculaTurmaRepository matriculaRepo;
    private final PalestraRepository palestraRepo;

    @Transactional
    public void criar(Usuario dest, String titulo, String msg, TipoNotificacao tipo, String anexoTipo, Long anexoId, Usuario autor) {
        notifRepo.save(Notificacao.builder()
                .destinatario(dest)
                .titulo(titulo)
                .mensagem(msg)
                .tipo(tipo)
                .lida(false)
                .anexoTipo(anexoTipo)
                .anexoReferenciaId(anexoId)
                .criadoPor(autor)
                .criadoEm(LocalDateTime.now().withNano(0))
                .build());
    }

    @Transactional
    public int enviarLembreteManual(EnviarLembreteRequest req, Usuario secret) {
        Set<Usuario> alvos = new HashSet<>();
        if (req.destinatariosIds() != null && !req.destinatariosIds().isEmpty()) {
            alvos.addAll(usuarioRepo.findAllById(req.destinatariosIds()));
        } else if (req.turmaId() != null) {
            matriculaRepo.findByTurmaId(req.turmaId()).forEach(m -> alvos.add(m.getAluno()));
        } else if (req.cursoId() != null) {
            matriculaRepo.findByTurmaCursoId(req.cursoId()).forEach(m -> alvos.add(m.getAluno()));
        } else if (req.perfilAlvo() != null && !req.perfilAlvo().isBlank()) {
            PerfilUsuario perfil;
            try {
                perfil = PerfilUsuario.valueOf(req.perfilAlvo().trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new BusinessException("Perfil alvo invalido: " + req.perfilAlvo());
            }
            alvos.addAll(usuarioRepo.findByPerfilAndStatus(perfil, StatusUsuario.ATIVO));
        } else {
            throw new BusinessException("Informe ao menos um criterio de segmentacao para envio do lembrete.");
        }
        alvos.forEach(u -> criar(u, req.titulo(), req.mensagem(), TipoNotificacao.LEMBRETE, null, null, secret));
        return alvos.size();
    }

    @Transactional
    public int divulgarPalestra(Long palestraId, Usuario secret) {
        Palestra p = palestraRepo.findById(palestraId)
                .orElseThrow(() -> new ResourceNotFoundException("Palestra nao encontrada."));
        List<Usuario> alunos = usuarioRepo.findByPerfilAndStatus(PerfilUsuario.ALUNO, StatusUsuario.ATIVO);
        String msg = "Nova palestra aberta: " + p.getTitulo() + " em " + p.getDataEvento() + " as " + p.getHorarioInicio();
        alunos.forEach(a -> criar(a, "Palestra Aberta: " + p.getTitulo(), msg, TipoNotificacao.PALESTRA, null, null, secret));
        return alunos.size();
    }

    @Transactional(readOnly = true)
    public CentralNotificacoesResponse listarMinhas(Long userId) {
        long naoLidas = notifRepo.countByDestinatarioIdAndLidaFalse(userId);
        List<NotificacaoResponse> itens = notifRepo.findByDestinatarioIdOrderByCriadoEmDesc(userId).stream()
                .map(NotificacaoResponse::fromEntity)
                .toList();
        return new CentralNotificacoesResponse(naoLidas, itens);
    }

    @Transactional
    public void marcarComoLida(Long id, Long userId) {
        Notificacao n = buscarValidandoDono(id, userId);
        n.setLida(true);
    }

    @Transactional
    public void marcarTodasComoLidas(Long userId) {
        notifRepo.findByDestinatarioIdOrderByCriadoEmDesc(userId).forEach(n -> n.setLida(true));
    }

    @Transactional(readOnly = true)
    public Notificacao buscarValidandoDono(Long id, Long userId) {
        Notificacao n = notifRepo.findWithDetalhesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notificacao nao encontrada."));
        if (!n.getDestinatario().getId().equals(userId)) {
            throw new ForbiddenOperationException("Acesso negado a esta notificacao.");
        }
        return n;
    }
}
