package com.espfor.demo;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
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
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Etapa3ExecucaoAcademicaIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + tempDir.resolve("etapa3-academico.db") + "?foreign_keys=on&journal_mode=WAL&busy_timeout=5000");
        registry.add("app.storage.base-dir", () -> tempDir.resolve("storage").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fluxoCompletoFrequenciasNotasMateriaisDesempenhoEProtecaoAntiIdor() throws Exception {
        String adminToken = login("admin@espfor.local", "Admin@123");

        // Setup de usuarios ativos
        criarUsuarioAtivo(adminToken, "Coordenadora Lia", "coord.e3@espfor.local", "10101010101", "Coord@123", "COORDENADOR");
        criarUsuarioAtivo(adminToken, "Secretaria Bia", "sec.e3@espfor.local", "20202020202", "Sec@1234", "SECRETARIA");
        long profAId = criarUsuarioAtivo(adminToken, "Prof Andre", "profA.e3@espfor.local", "30303030303", "Prof@123", "PROFESSOR");
        long profBId = criarUsuarioAtivo(adminToken, "Prof Bruno", "profB.e3@espfor.local", "40404040404", "Prof@123", "PROFESSOR");
        long aluno1Id = criarUsuarioAtivo(adminToken, "Aluno Matriculado", "aluno1.e3@espfor.local", "50505050505", "Aluno@123", "ALUNO");
        long aluno2Id = criarUsuarioAtivo(adminToken, "Aluno Outra Turma", "aluno2.e3@espfor.local", "60606060606", "Aluno@123", "ALUNO");

        String coordToken = login("coord.e3@espfor.local", "Coord@123");
        String secToken = login("sec.e3@espfor.local", "Sec@1234");
        String profAToken = login("profA.e3@espfor.local", "Prof@123");
        String profBToken = login("profB.e3@espfor.local", "Prof@123");
        String aluno1Token = login("aluno1.e3@espfor.local", "Aluno@123");
        String aluno2Token = login("aluno2.e3@espfor.local", "Aluno@123");

        // Setup de tipos de avaliacao: NUMERICA (0-10) e APTO_INAPTO
        long tipoNumericaId = criarTipoAvaliacao(adminToken, "Prova Numerica 0-10", "NUMERICA", 0.0, 10.0);
        long tipoAptoId = criarTipoAvaliacao(adminToken, "Avaliacao Pratica Apto/Inapto", "APTO_INAPTO", null, null);

        // Setup de curso e matricula do aluno1 na turmaNumerica (Prof A) e aluno2 na turmaApto (Prof B)
        long cursoId = criarCurso(coordToken, "Atencao Primaria Avancada", 10);
        matricularComDocumentoValidado(secToken, aluno1Token, cursoId);
        matricularComDocumentoValidado(secToken, aluno2Token, cursoId);

        long turmaNumericaId = criarTurma(coordToken, cursoId, "Turma A - Numerica", profAId, tipoNumericaId, List.of(aluno1Id));
        long turmaAptoId = criarTurma(coordToken, cursoId, "Turma B - Pratica", profBId, tipoAptoId, List.of(aluno2Id));

        // 1. Professor A visualiza apenas suas proprias turmas
        mockMvc.perform(get("/api/professor/turmas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(turmaNumericaId));

        // 2. HUpr-01: Professor A registra frequencias em duas datas e retifica uma delas (upsert idempotente)
        LocalDate aula1 = LocalDate.now().minusDays(2);
        LocalDate aula2 = LocalDate.now().minusDays(1);

        mockMvc.perform(put("/api/professor/turmas/" + turmaNumericaId + "/frequencias")
                        .param("data", aula1.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "registros", List.of(Map.of("alunoId", aluno1Id, "presente", false, "observacao", "Atraso"))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].presente").value(false));

        // Retificacao idempotente na mesma data
        mockMvc.perform(put("/api/professor/turmas/" + turmaNumericaId + "/frequencias")
                        .param("data", aula1.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "registros", List.of(Map.of("alunoId", aluno1Id, "presente", true, "observacao", "Presenca retificada"))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].presente").value(true))
                .andExpect(jsonPath("$[0].observacao").value("Presenca retificada"));

        // Segunda data: falta
        mockMvc.perform(put("/api/professor/turmas/" + turmaNumericaId + "/frequencias")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "dataAula", aula2.toString(),
                                "registros", List.of(Map.of("alunoId", aluno1Id, "presente", false))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].presente").value(false));

        // Professor B NAO pode registrar ou listar frequencia na turma do Professor A (403)
        mockMvc.perform(get("/api/professor/turmas/" + turmaNumericaId + "/frequencias")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profBToken))
                .andExpect(status().isForbidden());

        // Aluno nao matriculado no lote retorna 400
        mockMvc.perform(put("/api/professor/turmas/" + turmaNumericaId + "/frequencias")
                        .param("data", aula2.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "registros", List.of(Map.of("alunoId", aluno2Id, "presente", true))
                        ))))
                .andExpect(status().isBadRequest());

        // 3. HUpr-02: Lancamento de notas conforme tipo de avaliacao (NUMERICA e APTO_INAPTO)
        // Nota fora do intervalo [0, 10] rejeitada com 400
        mockMvc.perform(post("/api/professor/turmas/" + turmaNumericaId + "/notas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "alunoId", aluno1Id,
                                "descricaoAvaliacao", "Prova 1",
                                "valorNumerico", 12.5
                        ))))
                .andExpect(status().isBadRequest());

        // Conceito em turma NUMERICA rejeitado com 400
        mockMvc.perform(post("/api/professor/turmas/" + turmaNumericaId + "/notas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "alunoId", aluno1Id,
                                "descricaoAvaliacao", "Prova 1",
                                "conceito", "A"
                        ))))
                .andExpect(status().isBadRequest());

        // Lanca duas notas validas (8.0 e 9.0 -> media 8.5), edita a segunda para 10.0 -> media 9.0
        MvcResult nota1Res = mockMvc.perform(post("/api/professor/turmas/" + turmaNumericaId + "/notas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "alunoId", aluno1Id,
                                "descricaoAvaliacao", "Prova 1",
                                "valorNumerico", 8.0,
                                "observacao", "Bom desempenho"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valorNumerico").value(8.0))
                .andReturn();
        long nota1Id = objectMapper.readTree(nota1Res.getResponse().getContentAsString()).get("id").asLong();

        MvcResult nota2Res = mockMvc.perform(post("/api/professor/turmas/" + turmaNumericaId + "/notas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "alunoId", aluno1Id,
                                "descricaoAvaliacao", "Trabalho Final",
                                "valorNumerico", 9.0
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long nota2Id = objectMapper.readTree(nota2Res.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/professor/turmas/" + turmaNumericaId + "/notas/" + nota2Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "descricaoAvaliacao", "Trabalho Final Revisado",
                                "valorNumerico", 10.0
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valorNumerico").value(10.0));

        // Lanca e exclui uma nota extra
        MvcResult notaExtraRes = mockMvc.perform(post("/api/professor/turmas/" + turmaNumericaId + "/notas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "alunoId", aluno1Id,
                                "descricaoAvaliacao", "Lancamento Equivocado",
                                "valorNumerico", 5.0
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long notaExtraId = objectMapper.readTree(notaExtraRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/professor/turmas/" + turmaNumericaId + "/notas/" + notaExtraId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken))
                .andExpect(status().isNoContent());

        // Professor B testa escala APTO_INAPTO na Turma B (rejeita invalido e normaliza "apto" -> "APTO")
        mockMvc.perform(post("/api/professor/turmas/" + turmaAptoId + "/notas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "alunoId", aluno2Id,
                                "descricaoAvaliacao", "Pratica 1",
                                "conceito", "TALVEZ"
                        ))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/professor/turmas/" + turmaAptoId + "/notas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "alunoId", aluno2Id,
                                "descricaoAvaliacao", "Pratica 1",
                                "conceito", "apto"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.conceito").value("APTO"));

        // Professor B nao pode lancar ou alterar notas da turma do Professor A (403)
        mockMvc.perform(put("/api/professor/turmas/" + turmaNumericaId + "/notas/" + nota1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "descricaoAvaliacao", "Invasao",
                                "valorNumerico", 1.0
                        ))))
                .andExpect(status().isForbidden());

        // 4. HUpr-03: Professor A anexa material didatico (PDF) e testa rejeicao de extensao invalida
        byte[] pdfBytes = "%PDF-1.4\nApostila Aula 01 ESPFOR\n".getBytes();
        MockMultipartFile pdfFile = new MockMultipartFile("arquivo", "apostila-aula1.pdf", "application/pdf", pdfBytes);

        MvcResult matRes = mockMvc.perform(multipart("/api/professor/turmas/" + turmaNumericaId + "/materiais")
                        .file(pdfFile)
                        .param("titulo", "Apostila Aula 01")
                        .param("descricao", "Conteudo introdutorio de Atencao Primaria")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo").value("Apostila Aula 01"))
                .andExpect(jsonPath("$.cursoId").value(cursoId))
                .andExpect(jsonPath("$.turmaId").value(turmaNumericaId))
                .andReturn();
        long materialId = objectMapper.readTree(matRes.getResponse().getContentAsString()).get("id").asLong();

        MockMultipartFile exeFile = new MockMultipartFile("arquivo", "virus.exe", "application/octet-stream", "MZ".getBytes());
        mockMvc.perform(multipart("/api/professor/turmas/" + turmaNumericaId + "/materiais")
                        .file(exeFile)
                        .param("titulo", "Arquivo Proibido")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken))
                .andExpect(status().isBadRequest());

        // Professor B nao pode anexar nem remover material da turma do Professor A (403)
        mockMvc.perform(delete("/api/professor/turmas/" + turmaNumericaId + "/materiais/" + materialId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profBToken))
                .andExpect(status().isForbidden());

        // 5. HUal-05: Aluno 1 consulta seu desempenho consolidado (1 presenca, 1 falta = 50.0%; media (8+10)/2 = 9.0)
        mockMvc.perform(get("/api/alunos/me/desempenho")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].cursoId").value(cursoId))
                .andExpect(jsonPath("$[0].turmaId").value(turmaNumericaId))
                .andExpect(jsonPath("$[0].emAndamento").value(true))
                .andExpect(jsonPath("$[0].totalAulasRegistradas").value(2))
                .andExpect(jsonPath("$[0].totalPresencas").value(1))
                .andExpect(jsonPath("$[0].totalFaltas").value(1))
                .andExpect(jsonPath("$[0].percentualFrequencia").value(50.0))
                .andExpect(jsonPath("$[0].mediaNumerica").value(9.0))
                .andExpect(jsonPath("$[0].frequencias.length()").value(2))
                .andExpect(jsonPath("$[0].notas.length()").value(2));

        // Anti-IDOR no desempenho: Aluno 2 tentando filtrar pela turma do Aluno 1 recebe 403
        mockMvc.perform(get("/api/alunos/me/desempenho")
                        .param("turmaId", String.valueOf(turmaNumericaId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno2Token))
                .andExpect(status().isForbidden());

        // 6. HUal-07: Aluno 1 matriculado lista e baixa o material com sucesso
        mockMvc.perform(get("/api/alunos/me/turmas/" + turmaNumericaId + "/materiais")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(materialId))
                .andExpect(jsonPath("$[0].downloadUrl")
                        .value("/api/alunos/me/turmas/" + turmaNumericaId + "/materiais/" + materialId + "/download"));

        mockMvc.perform(get("/api/alunos/me/materiais")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/alunos/me/turmas/" + turmaNumericaId + "/materiais/" + materialId + "/download")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("apostila-aula1.pdf")))
                .andExpect(content().bytes(pdfBytes));

        // Anti-IDOR em materiais: Aluno 2 NAO matriculado na turma recebe 403 tanto ao listar quanto ao baixar!
        mockMvc.perform(get("/api/alunos/me/turmas/" + turmaNumericaId + "/materiais")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno2Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/alunos/me/turmas/" + turmaNumericaId + "/materiais/" + materialId + "/download")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno2Token))
                .andExpect(status().isForbidden());

        // Professor A consegue baixar e depois excluir o material
        mockMvc.perform(get("/api/professor/turmas/" + turmaNumericaId + "/materiais/" + materialId + "/download")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken))
                .andExpect(status().isOk())
                .andExpect(content().bytes(pdfBytes));

        mockMvc.perform(delete("/api/professor/turmas/" + turmaNumericaId + "/materiais/" + materialId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/alunos/me/turmas/" + turmaNumericaId + "/materiais")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // 7. RBAC cruzado: Aluno nao acessa rotas de professor (403) e Professor nao acessa rotas de aluno (403)
        mockMvc.perform(get("/api/professor/turmas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/alunos/me/desempenho")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken))
                .andExpect(status().isForbidden());

        // 8. Validacao de escala CONCEITO e turma sem tipoAvaliacao configurado
        long tipoConceitoId = criarTipoAvaliacao(adminToken, "Conceito A-E", "CONCEITO", null, null);
        long curso2Id = criarCurso(coordToken, "Gestao Hospitalar", 5);
        matricularComDocumentoValidado(secToken, aluno1Token, curso2Id);

        // Turma sem tipoAvaliacao -> tentativa de lancar nota retorna 400
        MvcResult turmaSemTipoRes = mockMvc.perform(post("/api/cursos/" + curso2Id + "/turmas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Turma Sem Tipo",
                                "diasSemana", "Sexta",
                                "horarios", "08:00 - 12:00",
                                "dataInicio", LocalDate.now().toString(),
                                "dataFim", LocalDate.now().plusDays(15).toString(),
                                "limiteVagas", 5,
                                "professorId", profAId,
                                "alunoIds", List.of(aluno1Id)
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long turmaSemTipoId = objectMapper.readTree(turmaSemTipoRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/professor/turmas/" + turmaSemTipoId + "/notas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "alunoId", aluno1Id,
                                "descricaoAvaliacao", "Avaliacao 1",
                                "conceito", "A"
                        ))))
                .andExpect(status().isBadRequest());

        // Coordenador configura tipo CONCEITO na turma -> professor lanca conceito com sucesso
        mockMvc.perform(put("/api/turmas/" + turmaSemTipoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Turma Com Conceito",
                                "diasSemana", "Sexta",
                                "horarios", "08:00 - 12:00",
                                "dataInicio", LocalDate.now().toString(),
                                "dataFim", LocalDate.now().plusDays(15).toString(),
                                "limiteVagas", 5,
                                "professorId", profAId,
                                "tipoAvaliacaoId", tipoConceitoId
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/professor/turmas/" + turmaSemTipoId + "/notas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "alunoId", aluno1Id,
                                "descricaoAvaliacao", "Seminario",
                                "conceito", "Excelente"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.conceito").value("Excelente"))
                .andExpect(jsonPath("$.escalaTipo").value("CONCEITO"));
    }

    private String login(String email, String senha) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "senha", senha))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asString();
    }

    private long criarUsuarioAtivo(String adminToken, String nome, String email, String cpf, String senha, String perfil) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/admin/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", nome,
                                "email", email,
                                "cpf", cpf,
                                "senha", senha,
                                "perfil", perfil
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long criarTipoAvaliacao(String adminToken, String nome, String escalaTipo, Double min, Double max) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("nome", nome);
        body.put("escalaTipo", escalaTipo);
        if (min != null) {
            body.put("valorMinimo", min);
        }
        if (max != null) {
            body.put("valorMaximo", max);
        }
        MvcResult res = mockMvc.perform(post("/api/auxiliares/tipos-avaliacao")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long criarCurso(String coordToken, String nome, int vagas) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/cursos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", nome,
                                "cargaHoraria", 40,
                                "quantidadeVagas", vagas,
                                "descricaoCatalogo", "Curso de capacitacao em saude",
                                "dataInicio", LocalDate.now().minusDays(5).toString(),
                                "dataFim", LocalDate.now().plusDays(30).toString(),
                                "diasHorarios", "Terca e Quinta 14h-18h",
                                "inscricaoInicio", LocalDate.now().minusDays(10).toString(),
                                "inscricaoFim", LocalDate.now().plusDays(5).toString()
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private void matricularComDocumentoValidado(String secToken, String alunoToken, long cursoId) throws Exception {
        MockMultipartFile rg = new MockMultipartFile("arquivo", "rg.pdf", "application/pdf", "%PDF-1.4 RG".getBytes());
        MvcResult docRes = mockMvc.perform(multipart("/api/alunos/me/documentos")
                        .file(rg)
                        .param("tipo", "RG")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isCreated())
                .andReturn();
        long docId = objectMapper.readTree(docRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/documentos-identificacao/" + docId + "/validar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk());

        MvcResult inscRes = mockMvc.perform(post("/api/cursos/" + cursoId + "/inscricoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isCreated())
                .andReturn();
        long inscId = objectMapper.readTree(inscRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/inscricoes/" + inscId + "/aprovar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk());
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
                                "diasSemana", "Terca e Quinta",
                                "horarios", "14:00 - 18:00",
                                "salaAmbiente", "Sala 202",
                                "dataInicio", LocalDate.now().minusDays(3).toString(),
                                "dataFim", LocalDate.now().plusDays(25).toString(),
                                "limiteVagas", 10,
                                "professorId", professorId,
                                "tipoAvaliacaoId", tipoAvaliacaoId,
                                "alunoIds", alunoIds
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }
}
