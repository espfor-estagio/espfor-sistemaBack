package com.espfor.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.espfor.demo.model.AuditLog;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.repository.AuditLogRepository;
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
class Etapa2InscricoesETurmasIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + tempDir.resolve("etapa2-inscricoes-turmas.db") + "?foreign_keys=on&journal_mode=WAL&busy_timeout=5000");
        registry.add("app.storage.base-dir", () -> tempDir.resolve("storage").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    void fluxoPontaAPontaDocumentoInscricaoVagasEnturmacaoAutomaticaEManual() throws Exception {
        String adminToken = login("admin@espfor.local", "Admin@123");
        criarUsuarioAtivo(adminToken, "Coordenadora Clara", "coord.turma@espfor.local", "11111111111", "Coord@123", "COORDENADOR");
        criarUsuarioAtivo(adminToken, "Secretaria Beatriz", "sec.turma@espfor.local", "22222222222", "Sec@1234", "SECRETARIA");
        long profId = criarUsuarioAtivo(adminToken, "Prof Marcos", "prof.turma@espfor.local", "33333333333", "Prof@123", "PROFESSOR");
        long aluno1Id = criarUsuarioAtivo(adminToken, "Aluno Um", "aluno1@espfor.local", "44444444444", "Aluno@123", "ALUNO");
        long aluno2Id = criarUsuarioAtivo(adminToken, "Aluno Dois", "aluno2@espfor.local", "55555555555", "Aluno@123", "ALUNO");
        long aluno3Id = criarUsuarioAtivo(adminToken, "Aluno Tres", "aluno3@espfor.local", "66666666666", "Aluno@123", "ALUNO");

        String coordToken = login("coord.turma@espfor.local", "Coord@123");
        String secToken = login("sec.turma@espfor.local", "Sec@1234");
        String profToken = login("prof.turma@espfor.local", "Prof@123");
        String aluno1Token = login("aluno1@espfor.local", "Aluno@123");
        String aluno2Token = login("aluno2@espfor.local", "Aluno@123");
        String aluno3Token = login("aluno3@espfor.local", "Aluno@123");

        // Cria curso com 2 vagas e periodo aberto, e curso com periodo fechado
        long cursoAbertoId = criarCurso(coordToken, "Vigilancia Epidemiologica", 2,
                LocalDate.now().minusDays(2), LocalDate.now().plusDays(5));
        long cursoFechadoId = criarCurso(coordToken, "Curso Periodo Encerrado", 10,
                LocalDate.now().minusDays(10), LocalDate.now().minusDays(1));

        // 1. Alunos enviam documentos; Secretaria valida aluno1 e aluno3 (deixa aluno2 pendente)
        long doc1 = enviarDocumento(aluno1Token, "RG");
        long doc2 = enviarDocumento(aluno2Token, "CNH");
        long doc3 = enviarDocumento(aluno3Token, "RG");

        mockMvc.perform(patch("/api/documentos-identificacao/" + doc1 + "/validar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/documentos-identificacao/" + doc3 + "/validar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk());

        // 2. HUal-04: Inscricao em curso fora do periodo retorna 400
        mockMvc.perform(post("/api/cursos/" + cursoFechadoId + "/inscricoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isBadRequest());

        // Alunos 1, 2 e 3 solicitam inscricao no curso aberto (2 vagas)
        long insc1 = solicitarInscricao(aluno1Token, cursoAbertoId);
        long insc2 = solicitarInscricao(aluno2Token, cursoAbertoId);
        long insc3 = solicitarInscricao(aluno3Token, cursoAbertoId);

        // Inscricao duplicada retorna 409 Conflict
        mockMvc.perform(post("/api/cursos/" + cursoAbertoId + "/inscricoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isConflict());

        // Aluno consulta suas inscricoes
        mockMvc.perform(get("/api/alunos/me/inscricoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("PENDENTE"));

        // 3. HUse-02: Coordenador nao pode aprovar inscricao (somente SECRETARIA)
        mockMvc.perform(patch("/api/inscricoes/" + insc1 + "/aprovar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isForbidden());

        // Secretaria tenta aprovar aluno2 antes de validar seu documento -> 400
        mockMvc.perform(patch("/api/inscricoes/" + insc2 + "/aprovar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isBadRequest());

        // Secretaria valida doc2 e aprova insc1 e insc3 (ocupa as 2 vagas do curso)
        mockMvc.perform(patch("/api/documentos-identificacao/" + doc2 + "/validar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/inscricoes/" + insc1 + "/aprovar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADA"));

        mockMvc.perform(patch("/api/inscricoes/" + insc3 + "/aprovar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADA"));

        // Tentativa de aprovar insc2 alem do limite de vagas (2) -> bloqueada (400)
        mockMvc.perform(patch("/api/inscricoes/" + insc2 + "/aprovar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isBadRequest());

        // Secretaria recusa insc2 por falta de vagas
        mockMvc.perform(patch("/api/inscricoes/" + insc2 + "/recusar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("justificativa", "Vagas esgotadas"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECUSADA"))
                .andExpect(jsonPath("$.justificativaRecusa").value("Vagas esgotadas"));

        List<AuditLog> logs = auditLogRepository.findAll();
        assertThat(logs).anyMatch(l -> l.getAcao() == AcaoAuditoria.APROVACAO_INSCRICAO_CURSO && l.getEntidadeId().equals(insc1));
        assertThat(logs).anyMatch(l -> l.getAcao() == AcaoAuditoria.RECUSA_INSCRICAO_CURSO && l.getEntidadeId().equals(insc2));

        // 4. HUco-06: Coordenador consulta candidatos aprovados disponiveis (aluno1 e aluno3)
        mockMvc.perform(get("/api/cursos/" + cursoAbertoId + "/alunos-aprovados-disponiveis")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Coordenador cria Turma A com limiteVagas = 1 sem informar alunoIds -> puxa automaticamente aluno1
        MvcResult turmaARes = mockMvc.perform(post("/api/cursos/" + cursoAbertoId + "/turmas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Turma A - Manha",
                                "diasSemana", "Segunda e Quarta",
                                "horarios", "08:00 - 12:00",
                                "salaAmbiente", "Sala 101",
                                "dataInicio", LocalDate.now().plusDays(10).toString(),
                                "dataFim", LocalDate.now().plusDays(30).toString(),
                                "limiteVagas", 1,
                                "professorId", profId
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vagasOcupadas").value(1))
                .andExpect(jsonPath("$.vagasDisponiveis").value(0))
                .andExpect(jsonPath("$.alunosMatriculados[0].alunoId").value(aluno1Id))
                .andReturn();
        long turmaAId = objectMapper.readTree(turmaARes.getResponse().getContentAsString()).get("id").asLong();

        // Disponiveis agora deve conter apenas aluno3
        mockMvc.perform(get("/api/turmas/alunos-aprovados-disponiveis")
                        .param("cursoId", String.valueOf(cursoAbertoId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].alunoId").value(aluno3Id));

        // HUco-07 / HUse-03: Secretaria e Professor visualizam turmas por curso, mas Secretaria nao pode criar turma nem alocar aluno
        mockMvc.perform(get("/api/turmas")
                        .param("cursoId", String.valueOf(cursoAbertoId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].alunosMatriculados.length()").value(1));

        mockMvc.perform(get("/api/cursos/" + cursoAbertoId + "/turmas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(post("/api/cursos/" + cursoAbertoId + "/turmas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Turma Invalida Sec",
                                "diasSemana", "Sexta",
                                "horarios", "14:00 - 18:00",
                                "dataInicio", LocalDate.now().plusDays(10).toString(),
                                "dataFim", LocalDate.now().plusDays(20).toString(),
                                "limiteVagas", 5
                        ))))
                .andExpect(status().isForbidden());

        // 5. HUco-08: Tentar alocar aluno3 na Turma A (lotada) -> 400
        mockMvc.perform(post("/api/turmas/" + turmaAId + "/alunos/" + aluno3Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isBadRequest());

        // Cria Turma B explicitamente vazia (alunoIds = []) para testar alocacao manual
        MvcResult turmaBRes = mockMvc.perform(post("/api/cursos/" + cursoAbertoId + "/turmas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Turma B - Tarde",
                                "diasSemana", "Terca e Quinta",
                                "horarios", "14:00 - 18:00",
                                "salaAmbiente", "Sala 102",
                                "dataInicio", LocalDate.now().plusDays(10).toString(),
                                "dataFim", LocalDate.now().plusDays(30).toString(),
                                "limiteVagas", 2,
                                "alunoIds", List.of()
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vagasOcupadas").value(0))
                .andReturn();
        long turmaBId = objectMapper.readTree(turmaBRes.getResponse().getContentAsString()).get("id").asLong();

        // Aluno2 (inscricao RECUSADA) nao pode ser enturmado -> 400
        mockMvc.perform(post("/api/turmas/" + turmaBId + "/alunos/" + aluno2Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isBadRequest());

        // Aluno1 (ja matriculado na Turma A do mesmo curso) nao pode ser alocado na Turma B -> 409
        mockMvc.perform(post("/api/turmas/" + turmaBId + "/alunos/" + aluno1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isConflict());

        // Alocacao manual de aluno3 na Turma B funciona -> 201
        mockMvc.perform(post("/api/turmas/" + turmaBId + "/alunos/" + aluno3Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alunoId").value(aluno3Id));

        // Nenhum candidato disponivel restante
        mockMvc.perform(get("/api/cursos/" + cursoAbertoId + "/alunos-aprovados-disponiveis")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Remocao manual de aluno3 devolve o candidato para a lista de disponiveis
        mockMvc.perform(delete("/api/turmas/" + turmaBId + "/alunos/" + aluno3Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/cursos/" + cursoAbertoId + "/alunos-aprovados-disponiveis")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].alunoId").value(aluno3Id));
    }

    private long criarCurso(
            String coordToken,
            String nome,
            int vagas,
            LocalDate inscInicio,
            LocalDate inscFim
    ) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/cursos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", nome,
                                "cargaHoraria", 40,
                                "quantidadeVagas", vagas,
                                "dataInicio", LocalDate.now().plusDays(10).toString(),
                                "dataFim", LocalDate.now().plusDays(40).toString(),
                                "inscricaoInicio", inscInicio.toString(),
                                "inscricaoFim", inscFim.toString(),
                                "ativo", true
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long enviarDocumento(String alunoToken, String tipo) throws Exception {
        MockMultipartFile file = new MockMultipartFile("arquivo", "doc.pdf", "application/pdf", "%PDF-1.4 doc".getBytes());
        MvcResult res = mockMvc.perform(multipart("/api/alunos/me/documentos")
                        .file(file)
                        .param("tipo", tipo)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long solicitarInscricao(String alunoToken, long cursoId) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/cursos/" + cursoId + "/inscricoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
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
            String perfil
    ) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/admin/usuarios")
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
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private String login(String email, String senha) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "senha", senha))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}
