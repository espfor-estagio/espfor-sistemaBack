package com.espfor.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.espfor.demo.model.enums.AcaoAuditoria;
import com.espfor.demo.repository.AuditLogRepository;
import java.nio.file.Path;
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
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Etapa1AdminEPerfilIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + tempDir.resolve("admin-perfil-test.db") + "?foreign_keys=on&journal_mode=WAL&busy_timeout=5000");
        registry.add("app.storage.base-dir", () -> tempDir.resolve("storage").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    void adminGerenciaContasStatusPerfilESenhaEProfessorAtualizaProprioPerfil() throws Exception {
        String adminToken = login("admin@espfor.local", "Admin@123");

        // HUadm-02: Criar professor e atualizar dados
        MvcResult criadoRes = mockMvc.perform(post("/api/admin/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Prof Roberto",
                                "email", "roberto@espfor.local",
                                "cpf", "77788899900",
                                "senha", "Prof@123",
                                "perfil", "PROFESSOR"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long profId = objectMapper.readTree(criadoRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/admin/usuarios/" + profId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Prof Roberto Silva",
                                "email", "roberto@espfor.local",
                                "cpf", "77788899900",
                                "telefone", "85999990000"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Prof Roberto Silva"));

        // HUpr-04: Professor consulta, atualiza perfil proprio e altera senha
        String profToken = login("roberto@espfor.local", "Prof@123");

        mockMvc.perform(put("/api/perfil")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Prof Roberto S.",
                                "email", "roberto@espfor.local",
                                "telefone", "85988887777"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.telefone").value("85988887777"));

        mockMvc.perform(patch("/api/perfil/senha")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "senhaAtual", "Prof@123",
                                "novaSenha", "NovaProf@456"
                        ))))
                .andExpect(status().isNoContent());

        // Login com a nova senha funciona
        String profTokenNovo = login("roberto@espfor.local", "NovaProf@456");

        // HUadm-03: Admin bloqueia o usuario -> token existente passa a falhar imediatamente e login e bloqueado
        mockMvc.perform(patch("/api/admin/usuarios/" + profId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "BLOQUEADO"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOQUEADO"));

        mockMvc.perform(get("/api/perfil")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + profTokenNovo))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "roberto@espfor.local",
                                "senha", "NovaProf@456"
                        ))))
                .andExpect(status().isForbidden());

        // HUadm-03: Admin reativa, altera perfil para PALESTRANTE e redefine senha
        mockMvc.perform(patch("/api/admin/usuarios/" + profId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ATIVO"))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/admin/usuarios/" + profId + "/perfil")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("perfil", "PALESTRANTE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("PALESTRANTE"));

        mockMvc.perform(patch("/api/admin/usuarios/" + profId + "/redefinir-senha")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("novaSenha", "Reset@789"))))
                .andExpect(status().isNoContent());

        // HUpa07: Agora como PALESTRANTE com senha redefinida, consegue logar e acessar perfil
        String palestranteToken = login("roberto@espfor.local", "Reset@789");
        mockMvc.perform(get("/api/perfil")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + palestranteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("PALESTRANTE"));

        // Admin nao pode bloquear a propria conta (id 1)
        mockMvc.perform(patch("/api/admin/usuarios/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "BLOQUEADO"))))
                .andExpect(status().isBadRequest());

        assertThat(auditLogRepository.findByAcaoOrderByCriadoEmDesc(AcaoAuditoria.ALTERACAO_STATUS_USUARIO)).hasSize(2);
        assertThat(auditLogRepository.findByAcaoOrderByCriadoEmDesc(AcaoAuditoria.ALTERACAO_PERFIL_USUARIO)).hasSize(1);
        assertThat(auditLogRepository.findByAcaoOrderByCriadoEmDesc(AcaoAuditoria.REDEFINICAO_SENHA_USUARIO)).hasSize(1);
    }

    private String login(String email, String senha) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "senha", senha))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asString();
    }
}
