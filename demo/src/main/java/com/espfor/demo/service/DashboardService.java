package com.espfor.demo.service;

import com.espfor.demo.dto.dashboard.AdminDashboardResponse;
import com.espfor.demo.dto.dashboard.ComparativoMensalResponse;
import com.espfor.demo.dto.dashboard.CoordenadorDashboardResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.model.CertificadoPalestra;
import com.espfor.demo.model.Curso;
import com.espfor.demo.model.Frequencia;
import com.espfor.demo.model.InscricaoCurso;
import com.espfor.demo.model.InscricaoPalestra;
import com.espfor.demo.model.MatriculaTurma;
import com.espfor.demo.model.Palestra;
import com.espfor.demo.model.SolicitacaoDocumento;
import com.espfor.demo.model.Turma;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.PapelCertificado;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusDocumento;
import com.espfor.demo.model.enums.StatusInscricaoCurso;
import com.espfor.demo.model.enums.StatusPalestra;
import com.espfor.demo.model.enums.StatusPresencaPalestra;
import com.espfor.demo.model.enums.StatusSolicitacaoDocumento;
import com.espfor.demo.model.enums.StatusUsuario;
import com.espfor.demo.model.enums.TipoSolicitacaoDocumento;
import com.espfor.demo.repository.CertificadoPalestraRepository;
import com.espfor.demo.repository.CursoRepository;
import com.espfor.demo.repository.DocumentoIdentificacaoRepository;
import com.espfor.demo.repository.FrequenciaRepository;
import com.espfor.demo.repository.InscricaoCursoRepository;
import com.espfor.demo.repository.InscricaoPalestraRepository;
import com.espfor.demo.repository.MatriculaTurmaRepository;
import com.espfor.demo.repository.PalestraRepository;
import com.espfor.demo.repository.ProjetoRepository;
import com.espfor.demo.repository.SolicitacaoDocumentoRepository;
import com.espfor.demo.repository.TurmaRepository;
import com.espfor.demo.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ProjetoRepository projetoRepository;
    private final CursoRepository cursoRepository;
    private final TurmaRepository turmaRepository;
    private final InscricaoCursoRepository inscricaoCursoRepository;
    private final MatriculaTurmaRepository matriculaTurmaRepository;
    private final DocumentoIdentificacaoRepository documentoIdentificacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final FrequenciaRepository frequenciaRepository;
    private final PalestraRepository palestraRepository;
    private final InscricaoPalestraRepository inscricaoPalestraRepository;
    private final SolicitacaoDocumentoRepository solicitacaoDocumentoRepository;
    private final CertificadoPalestraRepository certificadoPalestraRepository;

    @Transactional(readOnly = true)
    public CoordenadorDashboardResponse obterDashboardCoordenador() {
        LocalDate hoje = LocalDate.now();

        long totalProjetos = projetoRepository.count();
        List<Curso> cursos = cursoRepository.findAll();
        long totalCursos = cursos.size();
        long cursosAtivos = cursos.stream().filter(c -> Boolean.TRUE.equals(c.getAtivo())).count();
        long cursosComInscricoesAbertas = cursos.stream().filter(c -> c.isInscricoesAbertasEm(hoje)).count();

        long totalVagasCursos = cursos.stream()
                .mapToLong(c -> c.getQuantidadeVagas() != null ? c.getQuantidadeVagas() : 0L)
                .sum();
        long vagasPreenchidasCursos = inscricaoCursoRepository.countByStatus(StatusInscricaoCurso.APROVADA);
        long vagasDisponiveisCursos = Math.max(0L, totalVagasCursos - vagasPreenchidasCursos);
        double taxaOcupacaoCursos = totalVagasCursos == 0
                ? 0.0
                : arredondar((vagasPreenchidasCursos * 100.0) / totalVagasCursos);

        List<Turma> turmas = turmaRepository.findAll();
        long totalTurmas = turmas.size();
        long turmasEmAndamento = turmas.stream()
                .filter(t -> t.getDataInicio() != null && t.getDataFim() != null
                        && !hoje.isBefore(t.getDataInicio()) && !hoje.isAfter(t.getDataFim()))
                .count();
        long totalVagasTurmas = turmas.stream()
                .mapToLong(t -> t.getLimiteVagas() != null ? t.getLimiteVagas() : 0L)
                .sum();
        long totalAlunosEnturmados = matriculaTurmaRepository.count();

        Map<PerfilUsuario, Long> cadastrosPendentesPorPerfil = new EnumMap<>(PerfilUsuario.class);
        long cadastrosPendentesTotal = 0L;
        for (PerfilUsuario perfil : List.of(PerfilUsuario.ALUNO, PerfilUsuario.PROFESSOR, PerfilUsuario.PALESTRANTE)) {
            long qtd = usuarioRepository.countByPerfilAndStatus(perfil, StatusUsuario.PENDENTE);
            cadastrosPendentesPorPerfil.put(perfil, qtd);
            cadastrosPendentesTotal += qtd;
        }

        long documentosPendentes = documentoIdentificacaoRepository.countByStatus(StatusDocumento.PENDENTE);
        long inscricoesPendentes = inscricaoCursoRepository.countByStatus(StatusInscricaoCurso.PENDENTE);

        return new CoordenadorDashboardResponse(
                totalProjetos,
                totalCursos,
                cursosAtivos,
                cursosComInscricoesAbertas,
                totalTurmas,
                turmasEmAndamento,
                totalVagasCursos,
                vagasPreenchidasCursos,
                vagasDisponiveisCursos,
                taxaOcupacaoCursos,
                totalVagasTurmas,
                totalAlunosEnturmados,
                cadastrosPendentesTotal,
                cadastrosPendentesPorPerfil,
                documentosPendentes,
                inscricoesPendentes
        );
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse obterDashboardAdmin(LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);

        List<Usuario> usuarios = usuarioRepository.findAll();
        Map<PerfilUsuario, Long> usuariosPorPerfil = new EnumMap<>(PerfilUsuario.class);
        for (PerfilUsuario perfil : PerfilUsuario.values()) {
            usuariosPorPerfil.put(perfil, 0L);
        }
        Map<StatusUsuario, Long> usuariosPorStatus = new EnumMap<>(StatusUsuario.class);
        for (StatusUsuario status : StatusUsuario.values()) {
            usuariosPorStatus.put(status, 0L);
        }
        for (Usuario u : usuarios) {
            if (dentroDoPeriodo(u.getCriadoEm(), inicio, fim)) {
                usuariosPorPerfil.merge(u.getPerfil(), 1L, Long::sum);
                usuariosPorStatus.merge(u.getStatus(), 1L, Long::sum);
            }
        }
        long totalUsuarios = usuariosPorPerfil.values().stream().mapToLong(Long::longValue).sum();

        long totalProjetos = projetoRepository.findAll().stream()
                .filter(p -> dentroDoPeriodo(p.getDataInicio(), inicio, fim))
                .count();

        List<Curso> cursos = cursoRepository.findAll().stream()
                .filter(c -> dentroDoPeriodo(c.getDataInicio(), inicio, fim))
                .toList();
        long totalCursos = cursos.size();
        long cursosAtivos = cursos.stream().filter(c -> Boolean.TRUE.equals(c.getAtivo())).count();

        long totalTurmas = turmaRepository.findAll().stream()
                .filter(t -> dentroDoPeriodo(t.getDataInicio(), inicio, fim))
                .count();

        List<Palestra> palestras = palestraRepository.findAll().stream()
                .filter(p -> dentroDoPeriodo(p.getDataEvento(), inicio, fim))
                .toList();
        Map<StatusPalestra, Long> palestrasPorStatus = new EnumMap<>(StatusPalestra.class);
        for (StatusPalestra st : StatusPalestra.values()) {
            palestrasPorStatus.put(st, 0L);
        }
        for (Palestra p : palestras) {
            palestrasPorStatus.merge(p.getStatus(), 1L, Long::sum);
        }

        List<InscricaoCurso> inscricoesCursos = inscricaoCursoRepository.findAll().stream()
                .filter(i -> dentroDoPeriodo(i.getCriadoEm(), inicio, fim))
                .toList();
        long totalInscricoesCursos = inscricoesCursos.size();
        long inscricoesCursosAprovadas = inscricoesCursos.stream()
                .filter(i -> i.getStatus() == StatusInscricaoCurso.APROVADA)
                .count();

        List<MatriculaTurma> matriculas = matriculaTurmaRepository.findAll().stream()
                .filter(m -> dentroDoPeriodo(m.getMatriculadoEm(), inicio, fim))
                .toList();

        List<Frequencia> frequencias = frequenciaRepository.findAll().stream()
                .filter(f -> dentroDoPeriodo(f.getDataAula(), inicio, fim))
                .toList();
        double taxaPresencaCursos = frequencias.isEmpty()
                ? 0.0
                : arredondar((frequencias.stream().filter(f -> Boolean.TRUE.equals(f.getPresente())).count() * 100.0)
                        / frequencias.size());

        List<InscricaoPalestra> inscricoesPalestras = inscricaoPalestraRepository.findAllByOrderByCriadoEmDesc().stream()
                .filter(i -> dentroDoPeriodo(i.getPalestra().getDataEvento(), inicio, fim))
                .toList();
        long totalInscricoesPalestras = inscricoesPalestras.size();
        long totalPresentesPalestras = inscricoesPalestras.stream()
                .filter(i -> i.getStatusPresenca() == StatusPresencaPalestra.PRESENTE)
                .count();
        double taxaPresencaPalestras = totalInscricoesPalestras == 0
                ? 0.0
                : arredondar((totalPresentesPalestras * 100.0) / totalInscricoesPalestras);

        List<SolicitacaoDocumento> docsAprovados = solicitacaoDocumentoRepository.findAllByOrderBySolicitadoEmDesc().stream()
                .filter(s -> s.getStatus() == StatusSolicitacaoDocumento.APROVADA)
                .filter(s -> dentroDoPeriodo(s.getAnalisadoEm() != null ? s.getAnalisadoEm() : s.getSolicitadoEm(), inicio, fim))
                .toList();
        long totalCertificadosCursos = docsAprovados.stream()
                .filter(s -> s.getTipo() == TipoSolicitacaoDocumento.CERTIFICADO)
                .count();
        long totalDeclaracoesCursos = docsAprovados.stream()
                .filter(s -> s.getTipo() == TipoSolicitacaoDocumento.DECLARACAO)
                .count();

        List<CertificadoPalestra> certsPalestras = certificadoPalestraRepository.findAllByOrderByEmitidoEmDesc().stream()
                .filter(c -> dentroDoPeriodo(c.getEmitidoEm(), inicio, fim))
                .toList();

        Set<Long> alunosCertificadosUnicos = new HashSet<>();
        docsAprovados.stream()
                .filter(s -> s.getTipo() == TipoSolicitacaoDocumento.CERTIFICADO)
                .forEach(s -> alunosCertificadosUnicos.add(s.getAluno().getId()));
        certsPalestras.stream()
                .filter(c -> c.getPapel() == PapelCertificado.ALUNO)
                .forEach(c -> alunosCertificadosUnicos.add(c.getUsuario().getId()));

        List<ComparativoMensalResponse> comparativoMensal = montarComparativoMensal(
                inscricoesCursos, matriculas, palestras, docsAprovados, certsPalestras
        );

        return new AdminDashboardResponse(
                inicio,
                fim,
                totalUsuarios,
                usuariosPorPerfil,
                usuariosPorStatus,
                totalProjetos,
                totalCursos,
                cursosAtivos,
                totalTurmas,
                palestras.size(),
                palestrasPorStatus,
                totalInscricoesCursos,
                inscricoesCursosAprovadas,
                matriculas.size(),
                totalInscricoesPalestras,
                totalPresentesPalestras,
                taxaPresencaCursos,
                taxaPresencaPalestras,
                totalCertificadosCursos,
                totalDeclaracoesCursos,
                certsPalestras.size(),
                alunosCertificadosUnicos.size(),
                comparativoMensal
        );
    }

    private List<ComparativoMensalResponse> montarComparativoMensal(
            List<InscricaoCurso> inscricoesCursos,
            List<MatriculaTurma> matriculas,
            List<Palestra> palestras,
            List<SolicitacaoDocumento> docsAprovados,
            List<CertificadoPalestra> certsPalestras
    ) {
        Map<YearMonth, long[]> buckets = new TreeMap<>();

        for (InscricaoCurso i : inscricoesCursos) {
            if (i.getCriadoEm() != null) {
                buckets.computeIfAbsent(YearMonth.from(i.getCriadoEm()), k -> new long[5])[0]++;
            }
        }
        for (MatriculaTurma m : matriculas) {
            if (m.getMatriculadoEm() != null) {
                buckets.computeIfAbsent(YearMonth.from(m.getMatriculadoEm()), k -> new long[5])[1]++;
            }
        }
        for (Palestra p : palestras) {
            if (p.getDataEvento() != null && p.getStatus() != StatusPalestra.CANCELADA) {
                buckets.computeIfAbsent(YearMonth.from(p.getDataEvento()), k -> new long[5])[2]++;
            }
        }
        for (SolicitacaoDocumento s : docsAprovados) {
            if (s.getTipo() == TipoSolicitacaoDocumento.CERTIFICADO) {
                LocalDateTime ref = s.getAnalisadoEm() != null ? s.getAnalisadoEm() : s.getSolicitadoEm();
                if (ref != null) {
                    buckets.computeIfAbsent(YearMonth.from(ref), k -> new long[5])[3]++;
                }
            }
        }
        for (CertificadoPalestra c : certsPalestras) {
            if (c.getEmitidoEm() != null) {
                buckets.computeIfAbsent(YearMonth.from(c.getEmitidoEm()), k -> new long[5])[4]++;
            }
        }

        List<ComparativoMensalResponse> lista = new ArrayList<>();
        for (var entry : buckets.entrySet()) {
            long[] v = entry.getValue();
            lista.add(new ComparativoMensalResponse(
                    entry.getKey().toString(),
                    v[0],
                    v[1],
                    v[2],
                    v[3],
                    v[4]
            ));
        }
        return lista;
    }

    private void validarPeriodo(LocalDate inicio, LocalDate fim) {
        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            throw new BusinessException("A data final do periodo nao pode ser anterior a data inicial.");
        }
    }

    private boolean dentroDoPeriodo(LocalDate data, LocalDate inicio, LocalDate fim) {
        if (inicio == null && fim == null) {
            return true;
        }
        if (data == null) {
            return false;
        }
        if (inicio != null && data.isBefore(inicio)) {
            return false;
        }
        return fim == null || !data.isAfter(fim);
    }

    private boolean dentroDoPeriodo(LocalDateTime dataHora, LocalDate inicio, LocalDate fim) {
        if (inicio == null && fim == null) {
            return true;
        }
        if (dataHora == null) {
            return false;
        }
        return dentroDoPeriodo(dataHora.toLocalDate(), inicio, fim);
    }

    private double arredondar(double valor) {
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
