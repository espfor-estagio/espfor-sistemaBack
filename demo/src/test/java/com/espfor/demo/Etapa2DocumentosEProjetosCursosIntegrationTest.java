package com.espfor.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
class Etapa2DocumentosEProjetosCursosIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + tempDir.resolve("etapa2-docs-projetos.db") + "?foreign_keys=on&journal_mode=WAL&busy_timeout=5000");
        registry.add("app.storage.base-dir", () -> tempDir.resolve("storage").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    void fluxoDocumentosIdentificacaoComReenvioAuditoriaEAntiIdor() throws Exception {
        String adminToken = login("admin@espfor.local", "Admin@123");
        criarUsuarioAtivo(adminToken, "Coordenador Silva", "coord.doc@espfor.local", "10110110110", "Coord@123", "COORDENADOR");
        criarUsuarioAtivo(adminToken, "Secretaria Souza", "sec.doc@espfor.local", "20220220220", "Sec@1234", "SECRETARIA");
        criarUsuarioAtivo(adminToken, "Aluno Primeiro", "aluno1.doc@espfor.local", "30330330330", "Aluno@123", "ALUNO");
        criarUsuarioAtivo(adminToken, "Aluno Segundo", "aluno2.doc@espfor.local", "40440440440", "Aluno@123", "ALUNO");

        String coordToken = login("coord.doc@espfor.local", "Coord@123");
        String secToken = login("sec.doc@espfor.local", "Sec@1234");
        String aluno1Token = login("aluno1.doc@espfor.local", "Aluno@123");
        String aluno2Token = login("aluno2.doc@espfor.local", "Aluno@123");

        // HUal-03: Aluno 1 envia RG em PDF
        byte[] pdfBytes = "%PDF-1.4 documento rg teste".getBytes();
        MockMultipartFile rgFile = new MockMultipartFile("arquivo", "rg-frente.pdf", "application/pdf", pdfBytes);
        MvcResult envioRes = mockMvc.perform(multipart("/api/alunos/me/documentos")
                        .file(rgFile)
                        .param("tipo", "RG")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.tipo").value("RG"))
                .andReturn();
        long docId = objectMapper.readTree(envioRes.getResponse().getContentAsString()).get("id").asLong();

        // Anti-IDOR: Aluno 2 nao pode baixar nem reenviar documento do Aluno 1
        mockMvc.perform(get("/api/alunos/me/documentos/" + docId + "/arquivo")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno2Token))
                .andExpect(status().isForbidden());

        // Aluno nao pode validar o proprio documento
        mockMvc.perform(patch("/api/documentos-identificacao/" + docId + "/validar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isForbidden());

        // HUse-04: Secretaria recusa documento sem justificativa -> 400; com justificativa -> 200 RECUSADO
        mockMvc.perform(patch("/api/documentos-identificacao/" + docId + "/recusar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("justificativa", ""))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/documentos-identificacao/" + docId + "/recusar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("justificativa", "Imagem ilegivel"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECUSADO"))
                .andExpect(jsonPath("$.justificativaRecusa").value("Imagem ilegivel"));

        // HUal-03: Aluno visualiza recusa e reenvia documento atualizado via PUT
        mockMvc.perform(get("/api/alunos/me/documentos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("RECUSADO"))
                .andExpect(jsonPath("$[0].justificativaRecusa").value("Imagem ilegivel"));

        byte[] pngBytes = new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10};
        MockMultipartFile rgNovo = new MockMultipartFile("arquivo", "rg-nitido.png", "image/png", pngBytes);
        mockMvc.perform(multipart("/api/alunos/me/documentos/" + docId)
                        .file(rgNovo)
                        .param("tipo", "CNH")
                        .with(req -> {
                            req.setMethod("PUT");
                            return req;
                        })
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.tipo").value("CNH"))
                .andExpect(jsonPath("$.justificativaRecusa").isEmpty());

        // HUco-10: Coordenador baixa arquivo e valida documento
        mockMvc.perform(get("/api/documentos-identificacao/" + docId + "/arquivo")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(pngBytes));

        mockMvc.perform(patch("/api/documentos-identificacao/" + docId + "/validar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VALIDADO"));

        List<AuditLog> logs = auditLogRepository.findAll();
        assertThat(logs).anyMatch(l -> l.getAcao() == AcaoAuditoria.RECUSA_DOCUMENTO && l.getEntidadeId().equals(docId));
        assertThat(logs).anyMatch(l -> l.getAcao() == AcaoAuditoria.VALIDACAO_DOCUMENTO && l.getEntidadeId().equals(docId));
    }

    @Test
    void fluxoProjetosCursosCatalogoEPermissoesSomenteLeituraSecretaria() throws Exception {
        String adminToken = login("admin@espfor.local", "Admin@123");
        criarUsuarioAtivo(adminToken, "Coordenador Projetos", "coord.proj@espfor.local", "50550550550", "Coord@123", "COORDENADOR");
        criarUsuarioAtivo(adminToken, "Secretaria Leitura", "sec.proj@espfor.local", "60660660660", "Sec@1234", "SECRETARIA");
        criarUsuarioAtivo(adminToken, "Aluno Catalogo", "aluno.proj@espfor.local", "70770770770", "Aluno@123", "ALUNO");

        String coordToken = login("coord.proj@espfor.local", "Coord@123");
        String secToken = login("sec.proj@espfor.local", "Sec@1234");
        String alunoToken = login("aluno.proj@espfor.local", "Aluno@123");

        // HUco-02: Coordenador cria projeto
        MvcResult projRes = mockMvc.perform(post("/api/projetos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Qualificacao em Atencao Basica",
                                "responsavel", "Dra. Helena",
                                "descricao", "Trilha formativa municipal",
                                "dataInicio", LocalDate.now().toString(),
                                "dataFim", LocalDate.now().plusMonths(6).toString()
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Qualificacao em Atencao Basica"))
                .andReturn();
        long projetoId = objectMapper.readTree(projRes.getResponse().getContentAsString()).get("id").asLong();

        // HUco-04: Coordenador cadastra curso sem projeto inicialmente e outro inativo
        MvcResult cursoRes = mockMvc.perform(post("/api/cursos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Urgencia e Emergencia na APS",
                                "cargaHoraria", 40,
                                "quantidadeVagas", 30,
                                "descricaoCatalogo", "Curso pratico para equipes de saude",
                                "dataInicio", LocalDate.now().plusDays(10).toString(),
                                "dataFim", LocalDate.now().plusDays(40).toString(),
                                "diasHorarios", "Tercas e Quintas 14h-18h",
                                "ativo", true
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.inscricoesAbertas").value(false))
                .andReturn();
        long cursoId = objectMapper.readTree(cursoRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/cursos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Curso Rascunho Inativo",
                                "cargaHoraria", 20,
                                "quantidadeVagas", 10,
                                "dataInicio", LocalDate.now().plusDays(5).toString(),
                                "dataFim", LocalDate.now().plusDays(10).toString(),
                                "ativo", false
                        ))))
                .andExpect(status().isCreated());

        // HUco-03: Vincular curso ao projeto
        mockMvc.perform(post("/api/projetos/" + projetoId + "/cursos/" + cursoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cursosVinculados.length()").value(1))
                .andExpect(jsonPath("$.cursosVinculados[0].id").value(cursoId));

        // HUco-05: Definir periodo de inscricao do curso
        mockMvc.perform(patch("/api/cursos/" + cursoId + "/periodo-inscricao")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "inscricaoInicio", LocalDate.now().minusDays(1).toString(),
                                "inscricaoFim", LocalDate.now().plusDays(7).toString(),
                                "ativo", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inscricoesAbertas").value(true))
                .andExpect(jsonPath("$.projetoId").value(projetoId));

        // HUse-01: Secretaria consulta projetos e cursos, mas recebe 403 ao tentar criar ou editar
        mockMvc.perform(get("/api/projetos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/cursos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(post("/api/projetos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Bloqueado",
                                "responsavel", "Sec",
                                "dataInicio", LocalDate.now().toString(),
                                "dataFim", LocalDate.now().plusDays(10).toString()
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/cursos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Bloqueado",
                                "cargaHoraria", 10,
                                "quantidadeVagas", 10,
                                "dataInicio", LocalDate.now().toString(),
                                "dataFim", LocalDate.now().plusDays(5).toString()
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/cursos/" + cursoId + "/periodo-inscricao")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "inscricaoInicio", LocalDate.now().toString(),
                                "inscricaoFim", LocalDate.now().plusDays(5).toString()
                        ))))
                .andExpect(status().isForbidden());

        // Aluno ve apenas cursos ativos no catalogo e recebe 403 em /api/projetos
        mockMvc.perform(get("/api/cursos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(cursoId));

        mockMvc.perform(get("/api/projetos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());

        // HUco-03: Desvincular curso do projeto
        mockMvc.perform(delete("/api/projetos/" + projetoId + "/cursos/" + cursoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/projetos/" + projetoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cursosVinculados.length()").value(0));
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
