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

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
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
class Etapa1ConfiguracoesEAuxiliaresIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + tempDir.resolve("config-aux-test.db") + "?foreign_keys=on&journal_mode=WAL&busy_timeout=5000");
        registry.add("app.storage.base-dir", () -> tempDir.resolve("storage").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void sqliteDeveTerForeignKeysHabilitadas() {
        Integer fkEnabled = jdbcTemplate.queryForObject("PRAGMA foreign_keys", Integer.class);
        assertThat(fkEnabled).isEqualTo(1);
    }

    @Test
    void adminConfiguraParametrosInstitucionaisUploadLogoAssinaturaETabelasAuxiliares() throws Exception {
        String adminToken = login("admin@espfor.local", "Admin@123");

        // Cria usuario Secretaria para testar RBAC (somente leitura)
        mockMvc.perform(post("/api/admin/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Secretaria Teste",
                                "email", "secretaria@espfor.local",
                                "cpf", "12312312312",
                                "senha", "Sec@1234",
                                "perfil", "SECRETARIA"
                        ))))
                .andExpect(status().isCreated());
        String secToken = login("secretaria@espfor.local", "Sec@1234");

        // HUadm-04: Secretaria nao pode alterar parametros institucionais (403)
        mockMvc.perform(put("/api/admin/parametros-institucionais")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("nomeInstituicao", "Nao Permitido"))))
                .andExpect(status().isForbidden());

        // HUadm-04: Admin atualiza parametros institucionais + upload de logo e assinatura
        mockMvc.perform(put("/api/admin/parametros-institucionais")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nomeInstituicao", "Escola de Saude Publica de Fortaleza - ESPFOR",
                                "siglaInstituicao", "ESPFOR",
                                "nomeDiretor", "Dr. Jose Gestor",
                                "cargoDiretor", "Diretor Geral",
                                "templateCabecalho", "<header>ESPFOR Oficial</header>",
                                "templateRodape", "<footer>Fortaleza - CE</footer>"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeDiretor").value("Dr. Jose Gestor"));

        byte[] fakePng = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile logoFile = new MockMultipartFile("arquivo", "logo.png", "image/png", fakePng);
        mockMvc.perform(multipart("/api/admin/parametros-institucionais/logo")
                        .file(logoFile)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.possuiLogo").value(true))
                .andExpect(jsonPath("$.logoUrl").value("/api/parametros-institucionais/logo"));

        // Upload de arquivo malicioso (.exe) rejeitado com 400
        MockMultipartFile badFile = new MockMultipartFile("arquivo", "script.exe", "application/octet-stream", "bad".getBytes());
        mockMvc.perform(multipart("/api/admin/parametros-institucionais/assinatura")
                        .file(badFile)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        MockMultipartFile assinaturaFile = new MockMultipartFile("arquivo", "assinatura.png", "image/png", fakePng);
        mockMvc.perform(multipart("/api/admin/parametros-institucionais/assinatura")
                        .file(assinaturaFile)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.possuiAssinatura").value(true));

        // Secretaria autenticada consegue consultar parametros e baixar logo/assinatura
        mockMvc.perform(get("/api/parametros-institucionais")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.siglaInstituicao").value("ESPFOR"));

        mockMvc.perform(get("/api/parametros-institucionais/logo")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(content().bytes(fakePng));

        // HUadm-05: Tabelas auxiliares - Unidade de Saude, Categoria Profissional e Tipo de Avaliacao
        MvcResult ubsRes = mockMvc.perform(post("/api/auxiliares/unidades-saude")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "UAPS Centro",
                                "sigla", "UAPS-CTR",
                                "endereco", "Rua Central, 100"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ativo").value(true))
                .andReturn();
        long ubsId = objectMapper.readTree(ubsRes.getResponse().getContentAsString()).get("id").asLong();

        // Inativar unidade -> some da listagem publica, aparece apenas para Admin com incluirInativos=true
        mockMvc.perform(patch("/api/auxiliares/unidades-saude/" + ubsId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("ativo", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        mockMvc.perform(get("/api/auxiliares/unidades-saude"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/auxiliares/unidades-saude?incluirInativos=true")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/auxiliares/unidades-saude?incluirInativos=true")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Categoria Profissional: escrita bloqueada para Secretaria (403), permitida para Admin (201)
        mockMvc.perform(post("/api/auxiliares/categorias-profissionais")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("nome", "Enfermagem"))))
                .andExpect(status().isForbidden());

        MvcResult catRes = mockMvc.perform(post("/api/auxiliares/categorias-profissionais")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("nome", "Enfermagem", "descricao", "Enfermeiros da rede"))))
                .andExpect(status().isCreated())
                .andReturn();
        long catId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/auxiliares/categorias-profissionais"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Enfermagem"));

        mockMvc.perform(delete("/api/auxiliares/categorias-profissionais/" + catId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // Tipo de Avaliacao: valida intervalo minimo <= maximo
        mockMvc.perform(post("/api/auxiliares/tipos-avaliacao")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Invalida",
                                "escalaTipo", "NUMERICA",
                                "valorMinimo", 10.0,
                                "valorMaximo", 5.0
                        ))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auxiliares/tipos-avaliacao")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", "Nota 0 a 10",
                                "escalaTipo", "NUMERICA",
                                "valorMinimo", 0.0,
                                "valorMaximo", 10.0
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.escalaTipo").value("NUMERICA"));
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
