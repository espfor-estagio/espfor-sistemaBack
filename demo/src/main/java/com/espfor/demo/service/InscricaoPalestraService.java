package com.espfor.demo.service;

import com.espfor.demo.dto.palestra.ConfirmarPresencaPinRequest;
import com.espfor.demo.dto.palestra.DadosInscricaoRapidaResponse;
import com.espfor.demo.dto.palestra.GerarPinRequest;
import com.espfor.demo.dto.palestra.InscricaoPalestraRequest;
import com.espfor.demo.dto.palestra.InscricaoPalestraResponse;
import com.espfor.demo.dto.palestra.PalestraDashboardResponse;
import com.espfor.demo.dto.palestra.PalestraPinResponse;
import com.espfor.demo.dto.palestra.ValidarPresencasLoteRequest;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ConflictException;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.InscricaoPalestra;
import com.espfor.demo.model.Palestra;
import com.espfor.demo.model.UnidadeSaude;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.model.enums.StatusPalestra;
import com.espfor.demo.model.enums.StatusPresencaPalestra;
import com.espfor.demo.repository.InscricaoPalestraRepository;
import com.espfor.demo.repository.PalestraRepository;
import com.espfor.demo.repository.UnidadeSaudeRepository;
import com.espfor.demo.repository.UsuarioRepository;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InscricaoPalestraService {

    private static final String PIN_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int PIN_LENGTH = 6;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final PalestraRepository palestraRepository;
    private final InscricaoPalestraRepository inscricaoPalestraRepository;
    private final UsuarioRepository usuarioRepository;
    private final UnidadeSaudeRepository unidadeSaudeRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<PalestraDashboardResponse> listarPalestrasAbertasDashboard(Long alunoId) {
        List<Palestra> palestras = palestraRepository
                .findByStatusAndDataEventoGreaterThanEqualOrderByDataEventoAscHorarioInicioAsc(
                        StatusPalestra.ABERTA,
                        LocalDate.now()
                );
        if (palestras.isEmpty()) {
            return List.of();
        }

        Map<Long, InscricaoPalestra> inscricoesPorPalestra = inscricaoPalestraRepository
                .findByAlunoIdOrderByCriadoEmDesc(alunoId)
                .stream()
                .collect(Collectors.toMap(i -> i.getPalestra().getId(), Function.identity(), (a, b) -> a));

        return palestras.stream()
                .map(p -> PalestraDashboardResponse.fromEntity(
                        p,
                        inscricaoPalestraRepository.countByPalestraId(p.getId()),
                        inscricoesPorPalestra.get(p.getId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public DadosInscricaoRapidaResponse obterDadosInscricaoRapida(Long alunoId) {
        Usuario aluno = usuarioRepository.findWithDetalhesById(alunoId)
                .orElseThrow(() -> new ResourceNotFoundException("Aluno nao encontrado."));
        return DadosInscricaoRapidaResponse.fromUsuario(aluno);
    }

    @Transactional(readOnly = true)
    public List<InscricaoPalestraResponse> listarMinhasInscricoes(Long alunoId) {
        return inscricaoPalestraRepository.findByAlunoIdOrderByCriadoEmDesc(alunoId)
                .stream()
                .map(InscricaoPalestraResponse::fromEntity)
                .toList();
    }

    @Transactional
    public InscricaoPalestraResponse inscrever(Long alunoId, Long palestraId, InscricaoPalestraRequest request) {
        Palestra palestra = palestraRepository.findWithDetalhesById(palestraId)
                .orElseThrow(() -> new ResourceNotFoundException("Palestra nao encontrada."));

        if (palestra.getStatus() != StatusPalestra.ABERTA) {
            throw new BusinessException("Esta palestra nao esta com inscricoes abertas.");
        }
        if (palestra.getDataEvento().isBefore(LocalDate.now())) {
            throw new BusinessException("Nao e possivel se inscrever em uma palestra com data encerrada.");
        }

        Usuario aluno = usuarioRepository.findWithDetalhesById(alunoId)
                .orElseThrow(() -> new ResourceNotFoundException("Aluno nao encontrado."));

        UnidadeSaude unidade = unidadeSaudeRepository.findById(request.unidadeSaudeId())
                .orElseThrow(() -> new ResourceNotFoundException("Unidade de saude nao encontrada."));
        if (!Boolean.TRUE.equals(unidade.getAtivo())) {
            throw new BusinessException("A unidade de saude selecionada esta inativa.");
        }

        if (inscricaoPalestraRepository.existsByPalestraIdAndAlunoId(palestraId, alunoId)
                || inscricaoPalestraRepository.existsByPalestraIdAndCpfAluno(palestraId, aluno.getCpf())) {
            throw new ConflictException("Voce ja esta inscrito nesta palestra.");
        }

        long ocupadas = inscricaoPalestraRepository.countByPalestraId(palestraId);
        if (ocupadas >= palestra.getLimiteVagas()) {
            throw new BusinessException("Limite de vagas da palestra atingido (" + palestra.getLimiteVagas() + ").");
        }

        InscricaoPalestra inscricao = InscricaoPalestra.builder()
                .palestra(palestra)
                .aluno(aluno)
                .cpfAluno(aluno.getCpf())
                .unidadeSaude(unidade)
                .statusPresenca(StatusPresencaPalestra.INSCRITO)
                .confirmadoViaPin(false)
                .build();

        InscricaoPalestra salva = inscricaoPalestraRepository.save(inscricao);
        return InscricaoPalestraResponse.fromEntity(salva);
    }

    @Transactional
    public InscricaoPalestraResponse confirmarPresencaViaPin(
            Long alunoId,
            Long palestraId,
            ConfirmarPresencaPinRequest request
    ) {
        Palestra palestra = palestraRepository.findWithDetalhesById(palestraId)
                .orElseThrow(() -> new ResourceNotFoundException("Palestra nao encontrada."));

        if (palestra.getStatus() == StatusPalestra.RASCUNHO
                || palestra.getStatus() == StatusPalestra.ENCERRADA
                || palestra.getStatus() == StatusPalestra.CANCELADA) {
            throw new BusinessException(
                    "Esta palestra nao aceita confirmacao de presenca no status atual (" + palestra.getStatus() + ")."
            );
        }

        Usuario aluno = usuarioRepository.findById(alunoId)
                .orElseThrow(() -> new ResourceNotFoundException("Aluno nao encontrado."));

        InscricaoPalestra inscricao = inscricaoPalestraRepository.findByPalestraIdAndAlunoId(palestraId, alunoId)
                .orElseThrow(() -> new ForbiddenOperationException(
                        "Acesso negado: voce nao esta inscrito nesta palestra."
                ));

        if (Boolean.TRUE.equals(inscricao.getConfirmadoViaPin())
                || inscricaoPalestraRepository.existsByPalestraIdAndCpfAlunoAndConfirmadoViaPinTrue(palestraId, aluno.getCpf())
                || inscricao.getStatusPresenca() == StatusPresencaPalestra.PRESENTE) {
            throw new ConflictException("Presenca ja confirmada para este CPF nesta palestra.");
        }

        if (!Boolean.TRUE.equals(palestra.getPinLiberado())
                || palestra.getCodigoPin() == null
                || palestra.getCodigoPin().isBlank()) {
            throw new BusinessException("O registro de presenca via PIN ainda nao foi liberado pela secretaria.");
        }

        String pinInformado = request.codigoPin().trim();
        if (!palestra.getCodigoPin().equalsIgnoreCase(pinInformado)) {
            throw new BusinessException("Codigo PIN invalido para esta palestra.");
        }

        inscricao.setStatusPresenca(StatusPresencaPalestra.PRESENTE);
        inscricao.setConfirmadoViaPin(true);
        inscricao.setConfirmadoEm(LocalDateTime.now().withNano(0));

        InscricaoPalestra salva = inscricaoPalestraRepository.save(inscricao);
        auditService.registrar(
                aluno,
                AcaoAuditoria.CONFIRMACAO_PRESENCA_PIN_PALESTRA,
                "InscricaoPalestra",
                salva.getId(),
                "Presenca confirmada via PIN na palestra '" + palestra.getTitulo() + "' (CPF " + aluno.getCpf() + ")"
        );
        return InscricaoPalestraResponse.fromEntity(salva);
    }

    @Transactional
    public PalestraPinResponse gerarPin(Long secretariaId, Long palestraId, GerarPinRequest request) {
        Usuario secretaria = usuarioRepository.findById(secretariaId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
        Palestra palestra = palestraRepository.findWithDetalhesById(palestraId)
                .orElseThrow(() -> new ResourceNotFoundException("Palestra nao encontrada."));

        if (palestra.getStatus() == StatusPalestra.CANCELADA || palestra.getStatus() == StatusPalestra.ENCERRADA) {
            throw new BusinessException(
                    "Nao e possivel gerar PIN para palestra com status " + palestra.getStatus() + "."
            );
        }

        palestra.setCodigoPin(gerarCodigoPinAleatorio());
        if (request != null && request.liberar() != null) {
            palestra.setPinLiberado(request.liberar());
        }
        palestra.setPinAtualizadoEm(LocalDateTime.now().withNano(0));

        Palestra salva = palestraRepository.save(palestra);
        auditService.registrar(
                secretaria,
                AcaoAuditoria.GERACAO_PIN_PALESTRA,
                "Palestra",
                salva.getId(),
                "Codigo PIN gerado para a palestra '" + salva.getTitulo() + "' (pinLiberado=" + salva.getPinLiberado() + ")"
        );
        return PalestraPinResponse.fromEntity(salva);
    }

    @Transactional
    public PalestraPinResponse alterarLiberacaoPin(Long secretariaId, Long palestraId, boolean pinLiberado) {
        Usuario secretaria = usuarioRepository.findById(secretariaId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
        Palestra palestra = palestraRepository.findWithDetalhesById(palestraId)
                .orElseThrow(() -> new ResourceNotFoundException("Palestra nao encontrada."));

        if (pinLiberado) {
            if (palestra.getCodigoPin() == null || palestra.getCodigoPin().isBlank()) {
                throw new BusinessException("Gere um codigo PIN antes de liberar o registro de presenca.");
            }
            if (palestra.getStatus() == StatusPalestra.CANCELADA || palestra.getStatus() == StatusPalestra.ENCERRADA) {
                throw new BusinessException(
                        "Nao e possivel liberar PIN para palestra com status " + palestra.getStatus() + "."
                );
            }
        }

        palestra.setPinLiberado(pinLiberado);
        palestra.setPinAtualizadoEm(LocalDateTime.now().withNano(0));

        Palestra salva = palestraRepository.save(palestra);
        auditService.registrar(
                secretaria,
                AcaoAuditoria.ALTERACAO_LIBERACAO_PIN_PALESTRA,
                "Palestra",
                salva.getId(),
                "Liberacao do PIN da palestra '" + salva.getTitulo() + "' alterada para " + pinLiberado
        );
        return PalestraPinResponse.fromEntity(salva);
    }

    @Transactional(readOnly = true)
    public List<InscricaoPalestraResponse> listarPresencas(Long palestraId) {
        if (!palestraRepository.existsById(palestraId)) {
            throw new ResourceNotFoundException("Palestra nao encontrada.");
        }
        return inscricaoPalestraRepository.findByPalestraIdOrderByCriadoEmAsc(palestraId)
                .stream()
                .map(InscricaoPalestraResponse::fromEntity)
                .toList();
    }

    @Transactional
    public InscricaoPalestraResponse validarPresencaManual(
            Long secretariaId,
            Long palestraId,
            Long inscricaoId,
            StatusPresencaPalestra statusPresenca
    ) {
        Usuario secretaria = usuarioRepository.findById(secretariaId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
        if (!palestraRepository.existsById(palestraId)) {
            throw new ResourceNotFoundException("Palestra nao encontrada.");
        }
        InscricaoPalestra inscricao = inscricaoPalestraRepository.findWithDetalhesByIdAndPalestraId(inscricaoId, palestraId)
                .orElseThrow(() -> new ResourceNotFoundException("Inscricao nao encontrada nesta palestra."));

        aplicarValidacaoManual(secretaria, inscricao, statusPresenca);
        InscricaoPalestra salva = inscricaoPalestraRepository.save(inscricao);

        auditService.registrar(
                secretaria,
                AcaoAuditoria.VALIDACAO_MANUAL_PRESENCA_PALESTRA,
                "InscricaoPalestra",
                salva.getId(),
                "Presenca ajustada manualmente para " + statusPresenca
                        + " (aluno " + salva.getAluno().getEmail()
                        + ", palestra '" + salva.getPalestra().getTitulo() + "')"
        );
        return InscricaoPalestraResponse.fromEntity(salva);
    }

    @Transactional
    public List<InscricaoPalestraResponse> validarPresencasEmLote(
            Long secretariaId,
            Long palestraId,
            ValidarPresencasLoteRequest request
    ) {
        Usuario secretaria = usuarioRepository.findById(secretariaId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado nao encontrado."));
        Palestra palestra = palestraRepository.findWithDetalhesById(palestraId)
                .orElseThrow(() -> new ResourceNotFoundException("Palestra nao encontrada."));

        Set<Long> idsProcessados = new HashSet<>();
        List<InscricaoPalestra> atualizadas = new ArrayList<>();

        for (ValidarPresencasLoteRequest.Item item : request.registros()) {
            if (!idsProcessados.add(item.inscricaoId())) {
                throw new BusinessException("Inscricao duplicada no lote: ID " + item.inscricaoId());
            }
            InscricaoPalestra inscricao = inscricaoPalestraRepository
                    .findWithDetalhesByIdAndPalestraId(item.inscricaoId(), palestraId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Inscricao ID " + item.inscricaoId() + " nao encontrada nesta palestra."
                    ));
            aplicarValidacaoManual(secretaria, inscricao, item.statusPresenca());
            atualizadas.add(inscricao);
        }

        List<InscricaoPalestra> salvas = inscricaoPalestraRepository.saveAll(atualizadas);
        auditService.registrar(
                secretaria,
                AcaoAuditoria.VALIDACAO_MANUAL_PRESENCA_PALESTRA,
                "Palestra",
                palestra.getId(),
                "Validacao manual em lote de " + salvas.size() + " presencas na palestra '" + palestra.getTitulo() + "'"
        );
        return salvas.stream().map(InscricaoPalestraResponse::fromEntity).toList();
    }

    private void aplicarValidacaoManual(
            Usuario secretaria,
            InscricaoPalestra inscricao,
            StatusPresencaPalestra statusPresenca
    ) {
        if (statusPresenca != StatusPresencaPalestra.PRESENTE && statusPresenca != StatusPresencaPalestra.AUSENTE) {
            throw new BusinessException("A validacao manual aceita apenas os status PRESENTE ou AUSENTE.");
        }
        inscricao.setStatusPresenca(statusPresenca);
        inscricao.setValidadoManualmentePor(secretaria);
        if (statusPresenca == StatusPresencaPalestra.PRESENTE) {
            if (inscricao.getConfirmadoEm() == null) {
                inscricao.setConfirmadoEm(LocalDateTime.now().withNano(0));
            }
        } else {
            inscricao.setConfirmadoViaPin(false);
            inscricao.setConfirmadoEm(null);
        }
    }

    private String gerarCodigoPinAleatorio() {
        StringBuilder sb = new StringBuilder(PIN_LENGTH);
        for (int i = 0; i < PIN_LENGTH; i++) {
            sb.append(PIN_ALPHABET.charAt(SECURE_RANDOM.nextInt(PIN_ALPHABET.length())));
        }
        return sb.toString();
    }
}
