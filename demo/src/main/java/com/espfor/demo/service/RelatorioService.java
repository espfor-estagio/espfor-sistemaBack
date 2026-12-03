package com.espfor.demo.service;

import com.espfor.demo.dto.dashboard.AdminDashboardResponse;
import com.espfor.demo.dto.dashboard.ComparativoMensalResponse;
import com.espfor.demo.dto.relatorio.RelatorioResponse;
import com.espfor.demo.dto.relatorio.TipoRelatorioInfoResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.model.CertificadoPalestra;
import com.espfor.demo.model.Curso;
import com.espfor.demo.model.Frequencia;
import com.espfor.demo.model.InscricaoCurso;
import com.espfor.demo.model.InscricaoPalestra;
import com.espfor.demo.model.MatriculaTurma;
import com.espfor.demo.model.Nota;
import com.espfor.demo.model.Palestra;
import com.espfor.demo.model.SolicitacaoDocumento;
import com.espfor.demo.model.Turma;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusInscricaoCurso;
import com.espfor.demo.model.enums.StatusPresencaPalestra;
import com.espfor.demo.model.enums.StatusSolicitacaoDocumento;
import com.espfor.demo.model.enums.TipoRelatorio;
import com.espfor.demo.repository.CertificadoPalestraRepository;
import com.espfor.demo.repository.FrequenciaRepository;
import com.espfor.demo.repository.InscricaoCursoRepository;
import com.espfor.demo.repository.InscricaoPalestraRepository;
import com.espfor.demo.repository.MatriculaTurmaRepository;
import com.espfor.demo.repository.NotaRepository;
import com.espfor.demo.repository.PalestraRepository;
import com.espfor.demo.repository.SolicitacaoDocumentoRepository;
import com.espfor.demo.repository.TurmaRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RelatorioService {

    private final InscricaoCursoRepository inscricaoCursoRepository;
    private final MatriculaTurmaRepository matriculaTurmaRepository;
    private final TurmaRepository turmaRepository;
    private final FrequenciaRepository frequenciaRepository;
    private final NotaRepository notaRepository;
    private final SolicitacaoDocumentoRepository solicitacaoDocumentoRepository;
    private final CertificadoPalestraRepository certificadoPalestraRepository;
    private final PalestraRepository palestraRepository;
    private final InscricaoPalestraRepository inscricaoPalestraRepository;
    private final DashboardService dashboardService;

    public record FiltroRelatorio(
            LocalDate dataInicio,
            LocalDate dataFim,
            Long cursoId,
            Long projetoId,
            Long unidadeSaudeId,
            String status
    ) {
    }

    public List<TipoRelatorioInfoResponse> listarTiposDisponiveis(PerfilUsuario perfil) {
        return Arrays.stream(TipoRelatorio.values())
                .filter(t -> t.isPermitidoPara(perfil))
                .map(TipoRelatorioInfoResponse::fromEnum)
                .toList();
    }

    @Transactional(readOnly = true)
    public RelatorioResponse gerar(TipoRelatorio tipo, PerfilUsuario perfil, FiltroRelatorio filtro) {
        if (!tipo.isPermitidoPara(perfil)) {
            throw new ForbiddenOperationException(
                    "Seu perfil (" + perfil + ") nao possui permissao para emitir o relatorio " + tipo.name() + "."
            );
        }
        validarPeriodo(filtro.dataInicio(), filtro.dataFim());

        return switch (tipo) {
            case INSCRICOES_CURSOS -> gerarInscricoesCursos(filtro);
            case OCUPACAO_DESEMPENHO_TURMAS -> gerarOcupacaoDesempenhoTurmas(filtro);
            case DOCUMENTOS_CERTIFICADOS -> gerarDocumentosCertificados(filtro);
            case PARTICIPACAO_PALESTRAS -> gerarParticipacaoPalestras(filtro);
            case CONSOLIDADO_GERENCIAL -> gerarConsolidadoGerencial(filtro);
        };
    }

    private RelatorioResponse gerarInscricoesCursos(FiltroRelatorio filtro) {
        List<InscricaoCurso> inscricoes = inscricaoCursoRepository.findAllByOrderByCriadoEmDesc().stream()
                .filter(i -> dentroDoPeriodo(i.getCriadoEm(), filtro.dataInicio(), filtro.dataFim()))
                .filter(i -> filtro.cursoId() == null || i.getCurso().getId().equals(filtro.cursoId()))
                .filter(i -> filtro.projetoId() == null
                        || (i.getCurso().getProjeto() != null && i.getCurso().getProjeto().getId().equals(filtro.projetoId())))
                .filter(i -> filtro.unidadeSaudeId() == null
                        || (i.getAluno().getUnidadeSaude() != null
                                && i.getAluno().getUnidadeSaude().getId().equals(filtro.unidadeSaudeId())))
                .filter(i -> correspondeStatus(i.getStatus().name(), filtro.status()))
                .toList();

        Map<Long, MatriculaTurma> matriculaPorInscricao = matriculaTurmaRepository.findAllByOrderByMatriculadoEmDesc().stream()
                .collect(Collectors.toMap(m -> m.getInscricao().getId(), m -> m, (a, b) -> a));

        List<String> colunas = List.of(
                "Inscricao ID", "Curso", "Projeto", "Aluno", "CPF", "Unidade de Saude",
                "Status", "Enturmado", "Turma", "Solicitado Em", "Analisado Em"
        );

        List<Map<String, Object>> registros = new ArrayList<>();
        long aprovadas = 0;
        long pendentes = 0;
        long recusadas = 0;
        long enturmados = 0;

        for (InscricaoCurso i : inscricoes) {
            if (i.getStatus() == StatusInscricaoCurso.APROVADA) {
                aprovadas++;
            } else if (i.getStatus() == StatusInscricaoCurso.PENDENTE) {
                pendentes++;
            } else if (i.getStatus() == StatusInscricaoCurso.RECUSADA) {
                recusadas++;
            }
            MatriculaTurma mat = matriculaPorInscricao.get(i.getId());
            boolean temMatricula = mat != null;
            if (temMatricula) {
                enturmados++;
            }

            Map<String, Object> linha = new LinkedHashMap<>();
            linha.put("Inscricao ID", i.getId());
            linha.put("Curso", i.getCurso().getNome());
            linha.put("Projeto", i.getCurso().getProjeto() != null ? i.getCurso().getProjeto().getNome() : "-");
            linha.put("Aluno", i.getAluno().getNome());
            linha.put("CPF", i.getAluno().getCpf());
            linha.put("Unidade de Saude", i.getAluno().getUnidadeSaude() != null ? i.getAluno().getUnidadeSaude().getNome() : "-");
            linha.put("Status", i.getStatus().name());
            linha.put("Enturmado", temMatricula ? "SIM" : "NAO");
            linha.put("Turma", temMatricula ? mat.getTurma().getNome() : "-");
            linha.put("Solicitado Em", formatarDataHora(i.getCriadoEm()));
            linha.put("Analisado Em", formatarDataHora(i.getAnalisadoEm()));
            registros.add(linha);
        }

        Map<String, Object> resumo = new LinkedHashMap<>();
        resumo.put("totalInscricoes", inscricoes.size());
        resumo.put("aprovadas", aprovadas);
        resumo.put("pendentes", pendentes);
        resumo.put("recusadas", recusadas);
        resumo.put("alunosEnturmados", enturmados);

        return construirResposta(TipoRelatorio.INSCRICOES_CURSOS, filtro, resumo, colunas, registros);
    }

    private RelatorioResponse gerarOcupacaoDesempenhoTurmas(FiltroRelatorio filtro) {
        LocalDate hoje = LocalDate.now();
        List<Turma> turmas = turmaRepository.findAllByOrderByDataInicioDescNomeAsc().stream()
                .filter(t -> dentroDoPeriodo(t.getDataInicio(), filtro.dataInicio(), filtro.dataFim()))
                .filter(t -> filtro.cursoId() == null || t.getCurso().getId().equals(filtro.cursoId()))
                .filter(t -> filtro.projetoId() == null
                        || (t.getCurso().getProjeto() != null && t.getCurso().getProjeto().getId().equals(filtro.projetoId())))
                .filter(t -> correspondeStatusTurma(t, hoje, filtro.status()))
                .toList();

        Map<Long, List<MatriculaTurma>> matriculasPorTurma = matriculaTurmaRepository.findAllByOrderByMatriculadoEmDesc()
                .stream()
                .filter(m -> filtro.unidadeSaudeId() == null
                        || (m.getAluno().getUnidadeSaude() != null
                                && m.getAluno().getUnidadeSaude().getId().equals(filtro.unidadeSaudeId())))
                .collect(Collectors.groupingBy(m -> m.getTurma().getId()));

        Map<Long, List<Frequencia>> freqsPorTurma = frequenciaRepository.findAllByOrderByDataAulaDesc().stream()
                .collect(Collectors.groupingBy(f -> f.getTurma().getId()));

        Map<Long, List<Nota>> notasPorTurma = notaRepository.findAllByOrderByLancadoEmDesc().stream()
                .collect(Collectors.groupingBy(n -> n.getTurma().getId()));

        List<String> colunas = List.of(
                "Turma ID", "Turma", "Curso", "Professor", "Periodo", "Situacao",
                "Limite Vagas", "Matriculados", "Ocupacao (%)", "Frequencia Media (%)", "Media Notas"
        );

        List<Map<String, Object>> registros = new ArrayList<>();
        long somaVagas = 0;
        long somaMatriculados = 0;
        long somaPresencas = 0;
        long somaRegistrosFreq = 0;

        for (Turma t : turmas) {
            List<MatriculaTurma> mats = matriculasPorTurma.getOrDefault(t.getId(), List.of());
            if (filtro.unidadeSaudeId() != null && mats.isEmpty()) {
                continue;
            }
            List<Frequencia> freqs = freqsPorTurma.getOrDefault(t.getId(), List.of());
            List<Nota> notas = notasPorTurma.getOrDefault(t.getId(), List.of());

            long matriculados = mats.size();
            long limite = t.getLimiteVagas() != null ? t.getLimiteVagas() : 0L;
            double ocupacao = limite == 0 ? 0.0 : arredondar((matriculados * 100.0) / limite);

            long presencas = freqs.stream().filter(f -> Boolean.TRUE.equals(f.getPresente())).count();
            double freqMedia = freqs.isEmpty() ? 0.0 : arredondar((presencas * 100.0) / freqs.size());

            List<Double> valoresNumericos = notas.stream()
                    .map(Nota::getValorNumerico)
                    .filter(Objects::nonNull)
                    .toList();
            String mediaNotasStr = valoresNumericos.isEmpty()
                    ? "-"
                    : String.valueOf(arredondar(valoresNumericos.stream().mapToDouble(Double::doubleValue).average().orElse(0.0)));

            somaVagas += limite;
            somaMatriculados += matriculados;
            somaPresencas += presencas;
            somaRegistrosFreq += freqs.size();

            Map<String, Object> linha = new LinkedHashMap<>();
            linha.put("Turma ID", t.getId());
            linha.put("Turma", t.getNome());
            linha.put("Curso", t.getCurso().getNome());
            linha.put("Professor", t.getProfessor() != null ? t.getProfessor().getNome() : "-");
            linha.put("Periodo", t.getDataInicio() + " a " + t.getDataFim());
            linha.put("Situacao", situacaoTurma(t, hoje));
            linha.put("Limite Vagas", limite);
            linha.put("Matriculados", matriculados);
            linha.put("Ocupacao (%)", ocupacao);
            linha.put("Frequencia Media (%)", freqMedia);
            linha.put("Media Notas", mediaNotasStr);
            registros.add(linha);
        }

        Map<String, Object> resumo = new LinkedHashMap<>();
        resumo.put("totalTurmas", registros.size());
        resumo.put("totalVagas", somaVagas);
        resumo.put("totalMatriculados", somaMatriculados);
        resumo.put("taxaOcupacaoGeralPercentual", somaVagas == 0 ? 0.0 : arredondar((somaMatriculados * 100.0) / somaVagas));
        resumo.put("frequenciaMediaGeralPercentual", somaRegistrosFreq == 0 ? 0.0 : arredondar((somaPresencas * 100.0) / somaRegistrosFreq));

        return construirResposta(TipoRelatorio.OCUPACAO_DESEMPENHO_TURMAS, filtro, resumo, colunas, registros);
    }

    private RelatorioResponse gerarDocumentosCertificados(FiltroRelatorio filtro) {
        List<String> colunas = List.of(
                "Origem", "Tipo Documento", "Participante", "CPF", "Evento/Curso",
                "Status", "Codigo Autenticidade", "Data Emissao/Solicitacao"
        );
        List<Map<String, Object>> registros = new ArrayList<>();

        long totalCursosAprovados = 0;
        long totalCursosPendentes = 0;
        long totalCursosRecusados = 0;
        long totalPalestrasEmitidos = 0;

        List<SolicitacaoDocumento> solicitacoes = solicitacaoDocumentoRepository.findAllByOrderBySolicitadoEmDesc().stream()
                .filter(s -> dentroDoPeriodo(s.getAnalisadoEm() != null ? s.getAnalisadoEm() : s.getSolicitadoEm(),
                        filtro.dataInicio(), filtro.dataFim()))
                .filter(s -> filtro.cursoId() == null || s.getCurso().getId().equals(filtro.cursoId()))
                .filter(s -> filtro.projetoId() == null
                        || (s.getCurso().getProjeto() != null && s.getCurso().getProjeto().getId().equals(filtro.projetoId())))
                .filter(s -> filtro.unidadeSaudeId() == null
                        || (s.getAluno().getUnidadeSaude() != null
                                && s.getAluno().getUnidadeSaude().getId().equals(filtro.unidadeSaudeId())))
                .filter(s -> correspondeStatus(s.getStatus().name(), filtro.status()))
                .toList();

        for (SolicitacaoDocumento s : solicitacoes) {
            if (s.getStatus() == StatusSolicitacaoDocumento.APROVADA) {
                totalCursosAprovados++;
            } else if (s.getStatus() == StatusSolicitacaoDocumento.PENDENTE) {
                totalCursosPendentes++;
            } else {
                totalCursosRecusados++;
            }

            Map<String, Object> linha = new LinkedHashMap<>();
            linha.put("Origem", "CURSO");
            linha.put("Tipo Documento", s.getTipo().name());
            linha.put("Participante", s.getAluno().getNome());
            linha.put("CPF", s.getAluno().getCpf());
            linha.put("Evento/Curso", s.getCurso().getNome());
            linha.put("Status", s.getStatus().name());
            linha.put("Codigo Autenticidade", s.getCodigoAutenticidade() != null ? s.getCodigoAutenticidade() : "-");
            linha.put("Data Emissao/Solicitacao", formatarDataHora(s.getAnalisadoEm() != null ? s.getAnalisadoEm() : s.getSolicitadoEm()));
            registros.add(linha);
        }

        // Certificados de palestra entram quando nao ha filtro exclusivo de curso/projeto
        if (filtro.cursoId() == null && filtro.projetoId() == null) {
            List<CertificadoPalestra> certs = certificadoPalestraRepository.findAllByOrderByEmitidoEmDesc().stream()
                    .filter(c -> dentroDoPeriodo(c.getEmitidoEm(), filtro.dataInicio(), filtro.dataFim()))
                    .filter(c -> filtro.unidadeSaudeId() == null
                            || (c.getUsuario().getUnidadeSaude() != null
                                    && c.getUsuario().getUnidadeSaude().getId().equals(filtro.unidadeSaudeId())))
                    .filter(c -> filtro.status() == null || filtro.status().isBlank()
                            || "EMITIDO".equalsIgnoreCase(filtro.status().trim())
                            || "APROVADA".equalsIgnoreCase(filtro.status().trim()))
                    .toList();

            for (CertificadoPalestra c : certs) {
                totalPalestrasEmitidos++;
                Map<String, Object> linha = new LinkedHashMap<>();
                linha.put("Origem", "PALESTRA");
                linha.put("Tipo Documento", "CERTIFICADO_" + c.getPapel().name());
                linha.put("Participante", c.getUsuario().getNome());
                linha.put("CPF", c.getUsuario().getCpf());
                linha.put("Evento/Curso", c.getPalestra().getTitulo());
                linha.put("Status", "EMITIDO");
                linha.put("Codigo Autenticidade", c.getCodigoAutenticidade());
                linha.put("Data Emissao/Solicitacao", formatarDataHora(c.getEmitidoEm()));
                registros.add(linha);
            }
        }

        Map<String, Object> resumo = new LinkedHashMap<>();
        resumo.put("totalDocumentos", registros.size());
        resumo.put("documentosCursosAprovados", totalCursosAprovados);
        resumo.put("documentosCursosPendentes", totalCursosPendentes);
        resumo.put("documentosCursosRecusados", totalCursosRecusados);
        resumo.put("certificadosPalestrasEmitidos", totalPalestrasEmitidos);

        return construirResposta(TipoRelatorio.DOCUMENTOS_CERTIFICADOS, filtro, resumo, colunas, registros);
    }

    private RelatorioResponse gerarParticipacaoPalestras(FiltroRelatorio filtro) {
        List<Palestra> palestras = palestraRepository.findAllByOrderByDataEventoDescHorarioInicioDesc().stream()
                .filter(p -> dentroDoPeriodo(p.getDataEvento(), filtro.dataInicio(), filtro.dataFim()))
                .filter(p -> correspondeStatus(p.getStatus().name(), filtro.status()))
                .toList();

        Map<Long, List<InscricaoPalestra>> inscricoesPorPalestra = inscricaoPalestraRepository
                .findAllByOrderByCriadoEmDesc().stream()
                .filter(i -> filtro.unidadeSaudeId() == null
                        || (i.getUnidadeSaude() != null && i.getUnidadeSaude().getId().equals(filtro.unidadeSaudeId())))
                .collect(Collectors.groupingBy(i -> i.getPalestra().getId()));

        Map<Long, Long> certsPorPalestra = certificadoPalestraRepository.findAllByOrderByEmitidoEmDesc().stream()
                .collect(Collectors.groupingBy(c -> c.getPalestra().getId(), Collectors.counting()));

        List<String> colunas = List.of(
                "Palestra ID", "Titulo", "Data", "Palestrante", "Status",
                "Vagas", "Inscritos", "Presentes", "Ausentes", "Taxa Presenca (%)", "Certificados Emitidos"
        );

        List<Map<String, Object>> registros = new ArrayList<>();
        long totalInscritos = 0;
        long totalPresentes = 0;
        long totalCertificados = 0;

        for (Palestra p : palestras) {
            List<InscricaoPalestra> inscs = inscricoesPorPalestra.getOrDefault(p.getId(), List.of());
            if (filtro.unidadeSaudeId() != null && inscs.isEmpty()) {
                continue;
            }
            long qtdInscritos = inscs.size();
            long qtdPresentes = inscs.stream().filter(i -> i.getStatusPresenca() == StatusPresencaPalestra.PRESENTE).count();
            long qtdAusentes = inscs.stream().filter(i -> i.getStatusPresenca() == StatusPresencaPalestra.AUSENTE).count();
            double taxa = qtdInscritos == 0 ? 0.0 : arredondar((qtdPresentes * 100.0) / qtdInscritos);
            long qtdCerts = certsPorPalestra.getOrDefault(p.getId(), 0L);

            totalInscritos += qtdInscritos;
            totalPresentes += qtdPresentes;
            totalCertificados += qtdCerts;

            Map<String, Object> linha = new LinkedHashMap<>();
            linha.put("Palestra ID", p.getId());
            linha.put("Titulo", p.getTitulo());
            linha.put("Data", p.getDataEvento().toString());
            linha.put("Palestrante", p.getPalestrante() != null ? p.getPalestrante().getNome() : "-");
            linha.put("Status", p.getStatus().name());
            linha.put("Vagas", p.getLimiteVagas());
            linha.put("Inscritos", qtdInscritos);
            linha.put("Presentes", qtdPresentes);
            linha.put("Ausentes", qtdAusentes);
            linha.put("Taxa Presenca (%)", taxa);
            linha.put("Certificados Emitidos", qtdCerts);
            registros.add(linha);
        }

        Map<String, Object> resumo = new LinkedHashMap<>();
        resumo.put("totalPalestras", registros.size());
        resumo.put("totalInscritos", totalInscritos);
        resumo.put("totalPresentes", totalPresentes);
        resumo.put("taxaMediaPresencaPercentual", totalInscritos == 0 ? 0.0 : arredondar((totalPresentes * 100.0) / totalInscritos));
        resumo.put("totalCertificadosEmitidos", totalCertificados);

        return construirResposta(TipoRelatorio.PARTICIPACAO_PALESTRAS, filtro, resumo, colunas, registros);
    }

    private RelatorioResponse gerarConsolidadoGerencial(FiltroRelatorio filtro) {
        AdminDashboardResponse dash = dashboardService.obterDashboardAdmin(filtro.dataInicio(), filtro.dataFim());

        List<String> colunas = List.of(
                "Mes", "Inscricoes Cursos", "Matriculas Turmas", "Palestras",
                "Certificados Cursos", "Certificados Palestras"
        );
        List<Map<String, Object>> registros = new ArrayList<>();
        for (ComparativoMensalResponse item : dash.comparativoMensal()) {
            Map<String, Object> linha = new LinkedHashMap<>();
            linha.put("Mes", item.mes());
            linha.put("Inscricoes Cursos", item.inscricoesCursos());
            linha.put("Matriculas Turmas", item.matriculasTurmas());
            linha.put("Palestras", item.palestrasRealizadas());
            linha.put("Certificados Cursos", item.certificadosCursosEmitidos());
            linha.put("Certificados Palestras", item.certificadosPalestrasEmitidos());
            registros.add(linha);
        }

        Map<String, Object> resumo = new LinkedHashMap<>();
        resumo.put("totalUsuarios", dash.totalUsuarios());
        resumo.put("totalProjetos", dash.totalProjetos());
        resumo.put("totalCursos", dash.totalCursos());
        resumo.put("cursosAtivos", dash.cursosAtivos());
        resumo.put("totalTurmas", dash.totalTurmas());
        resumo.put("totalPalestras", dash.totalPalestras());
        resumo.put("totalInscricoesCursos", dash.totalInscricoesCursos());
        resumo.put("inscricoesCursosAprovadas", dash.inscricoesCursosAprovadas());
        resumo.put("totalMatriculasTurmas", dash.totalMatriculasTurmas());
        resumo.put("taxaMediaPresencaCursosPercentual", dash.taxaMediaPresencaCursosPercentual());
        resumo.put("taxaMediaPresencaPalestrasPercentual", dash.taxaMediaPresencaPalestrasPercentual());
        resumo.put("totalCertificadosCursosEmitidos", dash.totalCertificadosCursosEmitidos());
        resumo.put("totalDeclaracoesCursosEmitidas", dash.totalDeclaracoesCursosEmitidas());
        resumo.put("totalCertificadosPalestrasEmitidos", dash.totalCertificadosPalestrasEmitidos());
        resumo.put("totalAlunosCertificadosUnicos", dash.totalAlunosCertificadosUnicos());

        return construirResposta(TipoRelatorio.CONSOLIDADO_GERENCIAL, filtro, resumo, colunas, registros);
    }

    private RelatorioResponse construirResposta(
            TipoRelatorio tipo,
            FiltroRelatorio filtro,
            Map<String, Object> resumo,
            List<String> colunas,
            List<Map<String, Object>> registros
    ) {
        Map<String, Object> filtrosAplicados = new LinkedHashMap<>();
        if (filtro.dataInicio() != null) {
            filtrosAplicados.put("dataInicio", filtro.dataInicio().toString());
        }
        if (filtro.dataFim() != null) {
            filtrosAplicados.put("dataFim", filtro.dataFim().toString());
        }
        if (filtro.cursoId() != null) {
            filtrosAplicados.put("cursoId", filtro.cursoId());
        }
        if (filtro.projetoId() != null) {
            filtrosAplicados.put("projetoId", filtro.projetoId());
        }
        if (filtro.unidadeSaudeId() != null) {
            filtrosAplicados.put("unidadeSaudeId", filtro.unidadeSaudeId());
        }
        if (filtro.status() != null && !filtro.status().isBlank()) {
            filtrosAplicados.put("status", filtro.status().trim().toUpperCase(Locale.ROOT));
        }

        return new RelatorioResponse(
                tipo,
                tipo.getTitulo(),
                tipo.getDescricao(),
                LocalDateTime.now().withNano(0),
                filtrosAplicados,
                resumo,
                colunas,
                registros.size(),
                registros
        );
    }

    private void validarPeriodo(LocalDate inicio, LocalDate fim) {
        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            throw new BusinessException("A data final do relatorio nao pode ser anterior a data inicial.");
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

    private boolean correspondeStatus(String valor, String filtroStatus) {
        if (filtroStatus == null || filtroStatus.isBlank()) {
            return true;
        }
        return valor != null && valor.equalsIgnoreCase(filtroStatus.trim());
    }

    private boolean correspondeStatusTurma(Turma t, LocalDate hoje, String filtroStatus) {
        if (filtroStatus == null || filtroStatus.isBlank()) {
            return true;
        }
        return situacaoTurma(t, hoje).equalsIgnoreCase(filtroStatus.trim());
    }

    private String situacaoTurma(Turma t, LocalDate hoje) {
        if (t.getDataInicio() != null && hoje.isBefore(t.getDataInicio())) {
            return "PREVISTA";
        }
        if (t.getDataFim() != null && hoje.isAfter(t.getDataFim())) {
            return "ENCERRADA";
        }
        return "EM_ANDAMENTO";
    }

    private String formatarDataHora(LocalDateTime dt) {
        return dt == null ? "-" : dt.withNano(0).toString();
    }

    private double arredondar(double valor) {
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
