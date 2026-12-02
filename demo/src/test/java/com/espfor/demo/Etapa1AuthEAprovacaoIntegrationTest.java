package com.espfor.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.espfor.demo.model.AuditLog;
import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.repository.AuditLogRepository;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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
class Etapa1AuthEAprovacaoIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + tempDir.resolve("auth-test.db") + "?foreign_keys=on&journal_mode=WAL&busy_timeout=5000");
        registry.add("app.storage.base-dir", () -> tempDir.resolve("storage").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    void fluxoCompletoSeedAutoCadastroAprovacaoAuditoriaERbac() throws Exception {
        // 1. HUadm-01: Login do Admin inicial via seed falha com senha errada e funciona com senha correta
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@espfor.local",
                                "senha", "SenhaErrada"
                        ))))
                .andExpect(status().isUnauthorized());

        String adminToken = fazerLogin("admin@espfor.local", "Admin@123");

        // Admin cria Coordenador e Secretaria (HUadm-02)
        criarUsuarioAdmin(adminToken, "Coordenadora Maria", "coord@espfor.local", "11122233344", "Coord@123", "COORDENADOR");
        criarUsuarioAdmin(adminToken, "Secretaria Ana", "sec@espfor.local", "22233344455", "Sec@1234", "SECRETARIA");

        String coordToken = fazerLogin("coord@espfor.local", "Coord@123");
        String secToken = fazerLogin("sec@espfor.local", "Sec@1234");

        // 2. Auto-cadastro nao permite criar ADMIN
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Tentativa Admin",
                                "email", "fakeadmin@espfor.local",
                                "cpf", "33344455566",
                                "senha", "Senha@123",
                                "perfil", "ADMIN"
                        ))))
                .andExpect(status().isBadRequest());

        // 3. HUal-01 / HUpa01 / HUco-09: Auto-cadastro de Aluno, Palestrante e Professor nasce PENDENTE
        long alunoId = registrarPublico("Joao Aluno", "aluno@espfor.local", "444.555.666-77", "Aluno@123", "ALUNO");
        long palestranteId = registrarPublico("Dra Paula", "palestrante@espfor.local", "555.666.777-88", "Pales@123", "PALESTRANTE");
        long professorId = registrarPublico("Prof Carlos", "prof@espfor.local", "666.777.888-99", "Prof@123", "PROFESSOR");

        // E-mail ou CPF duplicado retorna 409 Conflict
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Duplicado",
                                "email", "outro@espfor.local",
                                "cpf", "44455566677",
                                "senha", "Senha@123",
                                "perfil", "ALUNO"
                        ))))
                .andExpect(status().isConflict());

        // Aluno e Palestrante pendentes permanecem bloqueados no login
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "aluno@espfor.local",
                                "senha", "Aluno@123"
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "palestrante@espfor.local",
                                "senha", "Pales@123"
                        ))))
                .andExpect(status().isForbidden());

        // 4. Secretaria ve apenas ALUNO pendente e recebe 403 ao tentar aprovar PALESTRANTE
        mockMvc.perform(get("/api/cadastros/pendentes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].perfil").value("ALUNO"));

        mockMvc.perform(patch("/api/cadastros/" + palestranteId + "/aprovar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isForbidden());

        // Secretaria aprova ALUNO (HUal-01)
        mockMvc.perform(patch("/api/cadastros/" + alunoId + "/aprovar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVO"));

        // HUal-02: Aluno aprovado consegue fazer login e acessar /api/perfil
        String alunoToken = fazerLogin("aluno@espfor.local", "Aluno@123");
        mockMvc.perform(get("/api/perfil")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("aluno@espfor.local"));

        // RBAC: sem token -> 401; Aluno tentando rotas administrativas ou de aprovacao -> 403
        mockMvc.perform(get("/api/perfil"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/cadastros/pendentes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());

        // 5. HUco-09: Coordenador ve Palestrante e Professor pendentes, aprova Palestrante e recusa Professor
        mockMvc.perform(get("/api/cadastros/pendentes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(patch("/api/cadastros/" + palestranteId + "/aprovar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVO"));

        // HUpa02: Palestrante aprovado realiza login
        fazerLogin("palestrante@espfor.local", "Pales@123");

        // Coordenador recusa Professor com justificativa
        mockMvc.perform(patch("/api/cadastros/" + professorId + "/recusar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + coordToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "justificativa", "Documentacao docente incompleta"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECUSADO"))
                .andExpect(jsonPath("$.justificativaRecusa").value("Documentacao docente incompleta"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "prof@espfor.local",
                                "senha", "Prof@123"
                        ))))
                .andExpect(status().isForbidden());

        // 6. Auditoria (base HUadm-06): aprovacoes e recusa gravadas em audit_logs
        List<AuditLog> aprovacoes = auditLogRepository.findByAcaoOrderByCriadoEmDesc(AcaoAuditoria.APROVACAO_CADASTRO);
        List<AuditLog> recusas = auditLogRepository.findByAcaoOrderByCriadoEmDesc(AcaoAuditoria.RECUSA_CADASTRO);
        assertThat(aprovacoes).hasSize(2);
        assertThat(recusas).hasSize(1);
        assertThat(recusas.get(0).getAutorEmail()).isEqualTo("coord@espfor.local");
    }

    private String fazerLogin(String email, String senha) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "senha", senha))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asString();
    }

    private long registrarPublico(String nome, String email, String cpf, String senha, String perfil) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", nome,
                                "email", email,
                                "cpf", cpf,
                                "senha", senha,
                                "perfil", perfil
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private void criarUsuarioAdmin(String adminToken, String nome, String email, String cpf, String senha, String perfil) throws Exception {
        mockMvc.perform(post("/api/admin/usuarios")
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
                .andExpect(jsonPath("$.status").value("ATIVO"));
    }
}
