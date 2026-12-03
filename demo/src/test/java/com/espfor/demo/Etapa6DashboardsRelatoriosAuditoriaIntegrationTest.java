package com.espfor.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Etapa6DashboardsRelatoriosAuditoriaIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + tempDir.resolve("etapa6-e2e.db") + "?foreign_keys=on&journal_mode=WAL&busy_timeout=5000");
        registry.add("app.storage.base-dir", () -> tempDir.resolve("storage").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fluxoCompleto6PerfisDashboardsRelatoriosCsvPdfAuditoriaBackupEOpenApi() throws Exception {
        String adminToken = login("admin@espfor.local", "Admin@123");

        // 1. Setup tabelas auxiliares e contas dos 6 perfis
        long unidadeId = criarUnidadeSaude(adminToken, "UAPS Messejana & Saude", "UAPS-MS");
        long tipoAvalId = criarTipoAvaliacao(adminToken, "Nota 0-10 E6");

        long coordId = criarUsuarioAtivo(adminToken, "Coordenador E6", "coord.e6@espfor.local", "11100011100", "Coord@123", "COORDENADOR", unidadeId);
        long secId = criarUsuarioAtivo(adminToken, "Secretaria E6", "sec.e6@espfor.local", "22200022200", "Sec@1234", "SECRETARIA", unidadeId);
        long profId = criarUsuarioAtivo(adminToken, "Professor E6", "prof.e6@espfor.local", "33300033300", "Prof@123", "PROFESSOR", unidadeId);
        long palestranteId = criarUsuarioAtivo(adminToken, "Dra. Palestrante E6", "pal.e6@espfor.local", "44400044400", "Pal@1234", "PALESTRANTE", unidadeId);
        long aluno1Id = criarUsuarioAtivo(adminToken, "Aluno Certificado & Ativo", "aluno1.e6@espfor.local", "55500055500", "Aluno@123", "ALUNO", unidadeId);
        criarUsuarioAtivo(adminToken, "Aluno Pendente Insc", "aluno2.e6@espfor.local", "66600066600", "Aluno@123", "ALUNO", unidadeId);

        // Auto-cadastro pendente para testar cartao de cadastros pendentes no dashboard do coordenador
        registrarPendente("Aluno Aguardando", "pend.e6@espfor.local", "77700077700", "Aluno@123", "ALUNO");

        String coordToken = login("coord.e6@espfor.local", "Coord@123");
        String secToken = login("sec.e6@espfor.local", "Sec@1234");
        String profToken = login("prof.e6@espfor.local", "Prof@123");
        String palToken = login("pal.e6@espfor.local", "Pal@1234");
        String aluno1Token = login("aluno1.e6@espfor.local", "Aluno@123");
        String aluno2Token = login("aluno2.e6@espfor.local", "Aluno@123");

        // 2. Coordenador cria Projeto, Curso e Turma; Alunos enviam documentos e se inscrevem
        long projetoId = criarProjeto(coordToken, "Projeto Saude Digital");
        long cursoId = criarCurso(coordToken, projetoId, "Urgencia & Emergencia E6", 10);

        long doc1Id = enviarDocumento(aluno1Token, "RG");
        enviarDocumento(aluno2Token, "CNH"); // deixa pendente para o dashboard
        mockMvc.perform(patch("/api/documentos-identificacao/" + doc1Id + "/validar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk());

        long insc1Id = solicitarInscricaoCurso(aluno1Token, cursoId);
        solicitarInscricaoCurso(aluno2Token, cursoId); // deixa pendente para o dashboard

        mockMvc.perform(patch("/api/inscricoes/" + insc1Id + "/aprovar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk());

        long turmaId = criarTurma(coordToken, cursoId, "Turma E6 Unica", profId, tipoAvalId, List.of(aluno1Id));

        // 3. Professor registra frequencias (1 presenca, 1 falta -> 50%) e nota (9.0)
        mockMvc.perform(post("/api/professor/turmas/" + turmaId + "/notas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "alunoId", aluno1Id,
                                "descricaoAvaliacao", "Avaliacao Final",
                                "valorNumerico", 9.0
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/professor/turmas/" + turmaId + "/frequencias")
                        .param("data", LocalDate.now().minusDays(1).toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "registros", List.of(Map.of("alunoId", aluno1Id, "presente", true))
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/professor/turmas/" + turmaId + "/frequencias")
                        .param("data", LocalDate.now().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "registros", List.of(Map.of("alunoId", aluno1Id, "presente", false))
                        ))))
                .andExpect(status().isOk());

        // 4. Fluxo HTTP completo da Etapa 5 (Modelos, Solicitacao + PDF, Palestra + PIN + Certificados + Sininho)
        long modeloCursoId = criarModeloDocumento(
                secToken,
                "Certificado Curso E6",
                "CERTIFICADO_CURSO",
                "<p>Certificamos que <b>{{NOME_ALUNO}}</b> (CPF {{CPF}}) concluiu {{CURSO}} com {{CARGA_HORARIA}}h. Codigo: {{CODIGO_VALIDACAO}}</p>"
        );
        long modeloPalestraId = criarModeloDocumento(
                secToken,
                "Certificado Palestra E6",
                "CERTIFICADO_PALESTRA_ALUNO",
                "<p>Certificamos {{NOME_PARTICIPANTE}} ({{PAPEL}}) na palestra {{PALESTRA}}. Codigo: {{CODIGO_VALIDACAO}}</p>"
        );

        MvcResult solicRes = mockMvc.perform(post("/api/alunos/me/solicitacoes-documentos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "cursoId", cursoId,
                                "turmaId", turmaId,
                                "tipo", "CERTIFICADO"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long solicId = objectMapper.readTree(solicRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/solicitacoes-documentos/" + solicId + "/aprovar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("modeloId", modeloCursoId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADA"))
                .andExpect(jsonPath("$.percentualFrequencia").value(50.0));

        // Download do PDF de certificado de curso pelo aluno
        byte[] certCursoPdf = mockMvc.perform(get("/api/alunos/me/solicitacoes-documentos/" + solicId + "/download")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, containsString("application/pdf")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(certCursoPdf, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");

        // Palestra, inscricao, PIN, presenca e emissao de certificados via HTTP
        long palestraId = criarPalestra(secToken, "Simposio Epidemiologia & Gestao", palestranteId);

        mockMvc.perform(post("/api/palestras/" + palestraId + "/divulgar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notificados").value(2));

        mockMvc.perform(post("/api/palestras/" + palestraId + "/inscricoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("unidadeSaudeId", unidadeId))))
                .andExpect(status().isCreated());

        MvcResult pinRes = mockMvc.perform(post("/api/palestras/" + palestraId + "/pin/gerar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("liberar", true))))
                .andExpect(status().isOk())
                .andReturn();
        String pin = objectMapper.readTree(pinRes.getResponse().getContentAsString()).get("codigoPin").asString();

        mockMvc.perform(post("/api/palestras/" + palestraId + "/presenca/pin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("codigoPin", pin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusPresenca").value("PRESENTE"));

        mockMvc.perform(post("/api/palestras/" + palestraId + "/emitir-certificados")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "modeloAlunoId", modeloPalestraId,
                                "modeloPalestranteId", modeloPalestraId
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.certificadosEmitidos").value(2));

        // Palestrante baixa certificado e Aluno baixa anexo direto pela central de notificacoes (sininho)
        MvcResult certsPalRes = mockMvc.perform(get("/api/me/certificados-palestras")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + palToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andReturn();
        long certPalId = objectMapper.readTree(certsPalRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        byte[] certPalPdf = mockMvc.perform(get("/api/me/certificados-palestras/" + certPalId + "/download")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + palToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(certPalPdf, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");

        MvcResult notifRes = mockMvc.perform(get("/api/me/notificacoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.naoLidas", greaterThanOrEqualTo(3)))
                .andReturn();
        JsonNode notifItens = objectMapper.readTree(notifRes.getResponse().getContentAsString()).get("itens");
        long notifComAnexoId = -1;
        for (JsonNode item : notifItens) {
            if (!item.get("anexoTipo").isNull()) {
                notifComAnexoId = item.get("id").asLong();
                break;
            }
        }
        assertThat(notifComAnexoId).isPositive();

        byte[] anexoPdf = mockMvc.perform(get("/api/me/notificacoes/" + notifComAnexoId + "/download-anexo")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(anexoPdf, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");

        // =========================================================================
        // 5. HUco-01: Dashboard do Coordenador + RBAC
        // =========================================================================
        mockMvc.perform(get("/api/coordenador/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProjetos").value(1))
                .andExpect(jsonPath("$.totalCursos").value(1))
                .andExpect(jsonPath("$.cursosAtivos").value(1))
                .andExpect(jsonPath("$.cursosComInscricoesAbertas").value(1))
                .andExpect(jsonPath("$.totalTurmas").value(1))
                .andExpect(jsonPath("$.turmasEmAndamento").value(1))
                .andExpect(jsonPath("$.totalVagasCursos").value(10))
                .andExpect(jsonPath("$.vagasPreenchidasCursos").value(1))
                .andExpect(jsonPath("$.vagasDisponiveisCursos").value(9))
                .andExpect(jsonPath("$.taxaOcupacaoCursosPercentual").value(10.0))
                .andExpect(jsonPath("$.totalAlunosEnturmados").value(1))
                .andExpect(jsonPath("$.cadastrosPendentesTotal").value(1))
                .andExpect(jsonPath("$.cadastrosPendentesPorPerfil.ALUNO").value(1))
                .andExpect(jsonPath("$.documentosIdentificacaoPendentes").value(1))
                .andExpect(jsonPath("$.inscricoesPendentes").value(1));

        // RBAC: Secretaria, Admin e Aluno recebem 403 em /api/coordenador/dashboard
        mockMvc.perform(get("/api/coordenador/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/coordenador/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isForbidden());

        // =========================================================================
        // 6. HUadm-07: Dashboard do Administrador por periodo + RBAC
        // =========================================================================
        mockMvc.perform(get("/api/admin/dashboard")
                        .param("inicio", LocalDate.now().minusMonths(1).toString())
                        .param("fim", LocalDate.now().plusMonths(1).toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsuarios").value(8)) // 1 admin seed + 6 ativos + 1 pendente
                .andExpect(jsonPath("$.totalProjetos").value(1))
                .andExpect(jsonPath("$.totalCursos").value(1))
                .andExpect(jsonPath("$.totalTurmas").value(1))
                .andExpect(jsonPath("$.totalPalestras").value(1))
                .andExpect(jsonPath("$.totalInscricoesCursos").value(2))
                .andExpect(jsonPath("$.inscricoesCursosAprovadas").value(1))
                .andExpect(jsonPath("$.totalMatriculasTurmas").value(1))
                .andExpect(jsonPath("$.totalInscricoesPalestras").value(1))
                .andExpect(jsonPath("$.totalPresentesPalestras").value(1))
                .andExpect(jsonPath("$.taxaMediaPresencaCursosPercentual").value(50.0))
                .andExpect(jsonPath("$.taxaMediaPresencaPalestrasPercentual").value(100.0))
                .andExpect(jsonPath("$.totalCertificadosCursosEmitidos").value(1))
                .andExpect(jsonPath("$.totalCertificadosPalestrasEmitidos").value(2))
                .andExpect(jsonPath("$.totalAlunosCertificadosUnicos").value(1))
                .andExpect(jsonPath("$.comparativoMensal.length()", greaterThanOrEqualTo(1)));

        // Periodo invalido -> 400
        mockMvc.perform(get("/api/admin/dashboard")
                        .param("inicio", LocalDate.now().plusDays(5).toString())
                        .param("fim", LocalDate.now().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // RBAC: Coordenador nao acessa dashboard admin (403)
        mockMvc.perform(get("/api/admin/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isForbidden());

        // =========================================================================
        // 7. HUco-11, HUse-07, HUadm-07: Relatorios JSON, Filtros, RBAC, CSV e PDF
        // =========================================================================
        mockMvc.perform(get("/api/relatorios/tipos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));

        mockMvc.perform(get("/api/relatorios/tipos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));

        // Escopo por perfil: Coordenador e Secretaria recebem 403 em CONSOLIDADO_GERENCIAL; Aluno recebe 403 em qualquer relatorio
        mockMvc.perform(get("/api/relatorios/CONSOLIDADO_GERENCIAL")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/relatorios/CONSOLIDADO_GERENCIAL")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/relatorios/INSCRICOES_CURSOS")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isForbidden());

        // Relatorio 1: INSCRICOES_CURSOS com filtro status=APROVADA e projetoId (usando kebab-case)
        mockMvc.perform(get("/api/relatorios/inscricoes-cursos")
                        .param("projetoId", String.valueOf(projetoId))
                        .param("cursoId", String.valueOf(cursoId))
                        .param("unidadeSaudeId", String.valueOf(unidadeId))
                        .param("status", "APROVADA")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("INSCRICOES_CURSOS"))
                .andExpect(jsonPath("$.totalRegistros").value(1))
                .andExpect(jsonPath("$.resumo.aprovadas").value(1))
                .andExpect(jsonPath("$.resumo.alunosEnturmados").value(1));

        // Relatorio 2: OCUPACAO_DESEMPENHO_TURMAS
        mockMvc.perform(get("/api/relatorios/OCUPACAO_DESEMPENHO_TURMAS")
                        .param("cursoId", String.valueOf(cursoId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRegistros").value(1))
                .andExpect(jsonPath("$.resumo.frequenciaMediaGeralPercentual").value(50.0))
                .andExpect(jsonPath("$.registros[0]['Media Notas']").value("9.0"));

        // Relatorio 3: DOCUMENTOS_CERTIFICADOS (Secretaria)
        mockMvc.perform(get("/api/relatorios/DOCUMENTOS_CERTIFICADOS")
                        .param("inicio", LocalDate.now().minusDays(1).toString())
                        .param("fim", LocalDate.now().plusDays(1).toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resumo.documentosCursosAprovados").value(1))
                .andExpect(jsonPath("$.resumo.certificadosPalestrasEmitidos").value(2))
                .andExpect(jsonPath("$.totalRegistros").value(3));

        // Relatorio 4: PARTICIPACAO_PALESTRAS
        mockMvc.perform(get("/api/relatorios/PARTICIPACAO_PALESTRAS")
                        .param("unidadeSaudeId", String.valueOf(unidadeId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRegistros").value(1))
                .andExpect(jsonPath("$.resumo.taxaMediaPresencaPercentual").value(100.0))
                .andExpect(jsonPath("$.resumo.totalCertificadosEmitidos").value(2));

        // Relatorio 5: CONSOLIDADO_GERENCIAL (Admin)
        mockMvc.perform(get("/api/relatorios/CONSOLIDADO_GERENCIAL")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resumo.totalCursos").value(1))
                .andExpect(jsonPath("$.resumo.totalPalestras").value(1))
                .andExpect(jsonPath("$.resumo.totalAlunosCertificadosUnicos").value(1));

        // Exportacao CSV
        byte[] csvBytes = mockMvc.perform(get("/api/relatorios/INSCRICOES_CURSOS/exportar")
                        .param("formato", "CSV")
                        .param("inicio", LocalDate.now().minusDays(1).toString())
                        .param("fim", LocalDate.now().plusDays(1).toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, containsString("text/csv")))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("relatorio-inscricoes-cursos.csv")))
                .andReturn().getResponse().getContentAsByteArray();
        String csvText = new String(csvBytes, StandardCharsets.UTF_8);
        assertThat(csvText).contains("Inscricao ID;Curso;Projeto;Aluno");
        assertThat(csvText).contains("Urgencia & Emergencia E6");

        // Exportacao PDF (reutilizando cabecalho/rodape institucional e escapando '&')
        byte[] pdfRelatorio = mockMvc.perform(get("/api/relatorios/DOCUMENTOS_CERTIFICADOS/exportar")
                        .param("formato", "PDF")
                        .param("inicio", LocalDate.now().minusDays(1).toString())
                        .param("fim", LocalDate.now().plusDays(1).toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, containsString("application/pdf")))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("relatorio-documentos-certificados.pdf")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(pdfRelatorio.length).isGreaterThan(500);
        assertThat(new String(pdfRelatorio, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");

        // =========================================================================
        // 8. HUadm-06: Painel de Auditoria paginado e filtrado + RBAC
        // =========================================================================
        mockMvc.perform(get("/api/admin/auditoria")
                        .param("page", "0")
                        .param("size", "5")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(10)))
                .andExpect(jsonPath("$.content.length()").value(5));

        mockMvc.perform(get("/api/admin/auditoria")
                        .param("acao", "EMISSAO_CERTIFICADO_CURSO")
                        .param("autorId", String.valueOf(secId))
                        .param("inicio", LocalDate.now().toString())
                        .param("fim", LocalDate.now().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].acao").value("EMISSAO_CERTIFICADO_CURSO"))
                .andExpect(jsonPath("$.content[0].autorEmail").value("sec.e6@espfor.local"));

        // Filtro agrupado EMISSAO_CERTIFICADO retorna tanto curso (1) quanto palestra (2) = 3
        mockMvc.perform(get("/api/admin/auditoria")
                        .param("acao", "EMISSAO_CERTIFICADO")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));

        mockMvc.perform(get("/api/admin/auditoria/acoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(10)));

        // RBAC: Secretaria e Coordenador nao acessam auditoria (403)
        mockMvc.perform(get("/api/admin/auditoria")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/auditoria")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isForbidden());

        // =========================================================================
        // 9. Backup Online Seguro do SQLite via VACUUM INTO + RBAC
        // =========================================================================
        MvcResult backupRes = mockMvc.perform(post("/api/admin/sistema/backup")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.arquivo", containsString("espfor-backup-")))
                .andExpect(jsonPath("$.tamanhoBytes", greaterThanOrEqualTo(4096)))
                .andReturn();
        String backupFile = objectMapper.readTree(backupRes.getResponse().getContentAsString()).get("arquivo").asString();

        mockMvc.perform(get("/api/admin/sistema/backups")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].arquivo").value(backupFile));

        byte[] dbBytes = mockMvc.perform(get("/api/admin/sistema/backups/" + backupFile + "/download")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(dbBytes, 0, 15, StandardCharsets.US_ASCII)).isEqualTo("SQLite format 3");

        // RBAC: Coordenador nao pode acionar backup (403)
        mockMvc.perform(post("/api/admin/sistema/backup")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isForbidden());

        // =========================================================================
        // 10. OpenAPI 3 / Swagger publicado com endpoints da Etapa 6
        // =========================================================================
        MvcResult apiDocsRes = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();
        String apiDocs = apiDocsRes.getResponse().getContentAsString();
        assertThat(apiDocs).contains("/api/coordenador/dashboard");
        assertThat(apiDocs).contains("/api/admin/dashboard");
        assertThat(apiDocs).contains("/api/relatorios/{tipo}");
        assertThat(apiDocs).contains("/api/relatorios/{tipo}/exportar");
        assertThat(apiDocs).contains("/api/admin/auditoria");
        assertThat(apiDocs).contains("/api/admin/sistema/backup");
        assertThat(coordId).isPositive();
    }

    private String login(String email, String senha) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "senha", senha))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asString();
    }

    private long criarUnidadeSaude(String adminToken, String nome, String sigla) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auxiliares/unidades-saude")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("nome", nome, "sigla", sigla))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long criarTipoAvaliacao(String adminToken, String nome) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auxiliares/tipos-avaliacao")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", nome,
                                "escalaTipo", "NUMERICA",
                                "valorMinimo", 0.0,
                                "valorMaximo", 10.0
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long criarUsuarioAtivo(
            String adminToken,
            String nome,
            String email,
            String cpf,
            String senha,
            String perfil,
            long unidadeId
    ) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/admin/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", nome,
                                "email", email,
                                "cpf", cpf,
                                "senha", senha,
                                "perfil", perfil,
                                "unidadeSaudeId", unidadeId
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private void registrarPendente(String nome, String email, String cpf, String senha, String perfil) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", nome,
                                "email", email,
                                "cpf", cpf,
                                "senha", senha,
                                "perfil", perfil
                        ))))
                .andExpect(status().isCreated());
    }

    private long criarProjeto(String coordToken, String nome) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/projetos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", nome,
                                "responsavel", "Dra. Coord",
                                "descricao", "Projeto integrador",
                                "dataInicio", LocalDate.now().minusDays(5).toString(),
                                "dataFim", LocalDate.now().plusMonths(3).toString()
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long criarCurso(String coordToken, long projetoId, String nome, int vagas) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/cursos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projetoId", projetoId,
                                "nome", nome,
                                "cargaHoraria", 40,
                                "quantidadeVagas", vagas,
                                "descricaoCatalogo", "Curso completo",
                                "dataInicio", LocalDate.now().minusDays(2).toString(),
                                "dataFim", LocalDate.now().plusDays(30).toString(),
                                "inscricaoInicio", LocalDate.now().minusDays(5).toString(),
                                "inscricaoFim", LocalDate.now().plusDays(10).toString(),
                                "ativo", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long enviarDocumento(String alunoToken, String tipo) throws Exception {
        MockMultipartFile file = new MockMultipartFile("arquivo", "rg.pdf", "application/pdf", "%PDF-1.4 rg".getBytes());
        MvcResult res = mockMvc.perform(multipart("/api/alunos/me/documentos")
                        .file(file)
                        .param("tipo", tipo)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long solicitarInscricaoCurso(String alunoToken, long cursoId) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/cursos/" + cursoId + "/inscricoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long criarTurma(
            String coordToken,
            long cursoId,
            String nome,
            long professorId,
            long tipoAvaliacaoId,
            List<Long> alunoIds
    ) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/cursos/" + cursoId + "/turmas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", nome,
                                "diasSemana", "Segunda e Quarta",
                                "horarios", "08:00 - 12:00",
                                "salaAmbiente", "Auditorio 1",
                                "dataInicio", LocalDate.now().minusDays(2).toString(),
                                "dataFim", LocalDate.now().plusDays(20).toString(),
                                "limiteVagas", 10,
                                "professorId", professorId,
                                "tipoAvaliacaoId", tipoAvaliacaoId,
                                "alunoIds", alunoIds
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long criarModeloDocumento(String secToken, String nome, String tipo, String html) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/modelos-documento")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", nome,
                                "tipo", tipo,
                                "conteudoHtml", html,
                                "ativo", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long criarPalestra(String secToken, String titulo, long palestranteId) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/palestras")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "titulo", titulo,
                                "descricao", "Evento cientifico E6",
                                "dataEvento", LocalDate.now().plusDays(1).toString(),
                                "horarioInicio", "09:00",
                                "horarioFim", "11:00",
                                "localOuLink", "Auditorio ESPFOR",
                                "limiteVagas", 50,
                                "palestranteId", palestranteId,
                                "status", "ABERTA"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }
}
