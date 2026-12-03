package com.espfor.demo;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Etapa4PalestrasEPinIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + tempDir.resolve("etapa4-palestras.db") + "?foreign_keys=on&journal_mode=WAL&busy_timeout=5000");
        registry.add("app.storage.base-dir", () -> tempDir.resolve("storage").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fluxoCompletoPalestrasInscricaoRapidaPinESlides() throws Exception {
        String adminToken = login("admin@espfor.local", "Admin@123");

        // Setup auxiliar: duas unidades de saude ativas e uma inativa
        long unidade1Id = criarUnidadeSaude(adminToken, "Hospital Gonzaguinha Messejana", "HGM");
        long unidade2Id = criarUnidadeSaude(adminToken, "Posto de Saude Central", "PSC");

        // Setup de usuarios ativos
        criarUsuarioAtivo(adminToken, "Secretaria Carla", "sec.e4@espfor.local", "11122233344", "Sec@1234", "SECRETARIA");
        long palestrante1Id = criarUsuarioAtivo(adminToken, "Dra. Helena Silva", "palestrante1.e4@espfor.local", "22233344455", "Pal@1234", "PALESTRANTE");
        criarUsuarioAtivo(adminToken, "Dr. Marcos Lima", "palestrante2.e4@espfor.local", "33344455566", "Pal@1234", "PALESTRANTE");
        long aluno1Id = criarUsuarioAtivo(adminToken, "Aluno Joao", "aluno1.e4@espfor.local", "44455566677", "Aluno@123", "ALUNO");
        criarUsuarioAtivo(adminToken, "Aluna Maria", "aluno2.e4@espfor.local", "55566677788", "Aluno@123", "ALUNO");
        criarUsuarioAtivo(adminToken, "Aluno Excedente", "aluno3.e4@espfor.local", "66677788899", "Aluno@123", "ALUNO");

        // Palestrante pendente (auto-cadastro ainda nao aprovado)
        long palestrantePendenteId = registrarPendente("Palestrante Pendente", "pend.e4@espfor.local", "77788899900", "Pal@1234", "PALESTRANTE");

        String secToken = login("sec.e4@espfor.local", "Sec@1234");
        String pal1Token = login("palestrante1.e4@espfor.local", "Pal@1234");
        String pal2Token = login("palestrante2.e4@espfor.local", "Pal@1234");
        String aluno1Token = login("aluno1.e4@espfor.local", "Aluno@123");
        String aluno2Token = login("aluno2.e4@espfor.local", "Aluno@123");
        String aluno3Token = login("aluno3.e4@espfor.local", "Aluno@123");

        // 1. HUse-09: Validacoes de cadastro de palestra e RBAC
        mockMvc.perform(get("/api/palestras/palestrantes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Nao permite vincular usuario com perfil ALUNO ou PALESTRANTE PENDENTE (400)
        mockMvc.perform(post("/api/palestras")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(palestraPayload(
                                "Palestra Invalida Aluno", LocalDate.now().plusDays(3), "09:00", "11:00", 10, aluno1Id, "ABERTA"
                        ))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/palestras")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(palestraPayload(
                                "Palestra Pendente", LocalDate.now().plusDays(3), "09:00", "11:00", 10, palestrantePendenteId, "ABERTA"
                        ))))
                .andExpect(status().isBadRequest());

        // Horario de termino anterior ao inicio -> 400
        mockMvc.perform(post("/api/palestras")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(palestraPayload(
                                "Horario Invalido", LocalDate.now().plusDays(3), "14:00", "12:00", 10, palestrante1Id, "ABERTA"
                        ))))
                .andExpect(status().isBadRequest());

        // Aluno nao pode criar palestra (403)
        mockMvc.perform(post("/api/palestras")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(palestraPayload(
                                "Palestra Nao Autorizada", LocalDate.now().plusDays(3), "09:00", "11:00", 10, palestrante1Id, "ABERTA"
                        ))))
                .andExpect(status().isForbidden());

        // Secretaria cria: 1 palestra ABERTA futura (2 vagas), 1 RASCUNHO e 1 ABERTA no passado
        long palestraAbertaId = criarPalestra(secToken, "Vigilancia Epidemiologica 2026",
                LocalDate.now().plusDays(2), "09:00", "11:30", 2, palestrante1Id, "ABERTA");
        long palestraRascunhoId = criarPalestra(secToken, "Palestra em Rascunho",
                LocalDate.now().plusDays(5), "14:00", "16:00", 30, palestrante1Id, "RASCUNHO");
        criarPalestra(secToken, "Palestra Passada",
                LocalDate.now().minusDays(2), "08:00", "10:00", 20, palestrante1Id, "ABERTA");

        // Upload e download de banner da palestra
        byte[] bannerBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile bannerFile = new MockMultipartFile("arquivo", "banner.png", "image/png", bannerBytes);
        mockMvc.perform(multipart("/api/palestras/" + palestraAbertaId + "/banner")
                        .file(bannerFile)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bannerUrl").value("/api/palestras/" + palestraAbertaId + "/banner"));

        mockMvc.perform(get("/api/palestras/" + palestraAbertaId + "/banner")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(content().bytes(bannerBytes));

        // Aluno nao ve palestra RASCUNHO diretamente (403)
        mockMvc.perform(get("/api/palestras/" + palestraRascunhoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isForbidden());

        // 2. HUal-09: Dashboard do aluno mostra apenas palestras ABERTAS e vigentes, sem vazar PIN
        mockMvc.perform(get("/api/alunos/me/dashboard/palestras-abertas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(palestraAbertaId))
                .andExpect(jsonPath("$[0].vagasRestantes").value(2))
                .andExpect(jsonPath("$[0].inscrito").value(false));

        // 3. HUal-10: Pre-carregamento e inscricao rapida com controle atomico de vagas
        mockMvc.perform(get("/api/alunos/me/dados-inscricao-rapida")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Aluno Joao"))
                .andExpect(jsonPath("$.email").value("aluno1.e4@espfor.local"))
                .andExpect(jsonPath("$.cpf").value("44455566677"));

        MvcResult insc1Res = mockMvc.perform(post("/api/palestras/" + palestraAbertaId + "/inscricoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("unidadeSaudeId", unidade1Id))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cpfAluno").value("44455566677"))
                .andExpect(jsonPath("$.unidadeSaudeNome").value("Hospital Gonzaguinha Messejana"))
                .andExpect(jsonPath("$.statusPresenca").value("INSCRITO"))
                .andReturn();
        long insc1Id = objectMapper.readTree(insc1Res.getResponse().getContentAsString()).get("id").asLong();

        // Duplicidade de inscricao pelo mesmo aluno -> 409 Conflict
        mockMvc.perform(post("/api/palestras/" + palestraAbertaId + "/inscricoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("unidadeSaudeId", unidade1Id))))
                .andExpect(status().isConflict());

        // Aluna 2 ocupa a segunda vaga
        MvcResult insc2Res = mockMvc.perform(post("/api/palestras/" + palestraAbertaId + "/inscricoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("unidadeSaudeId", unidade2Id))))
                .andExpect(status().isCreated())
                .andReturn();
        long insc2Id = objectMapper.readTree(insc2Res.getResponse().getContentAsString()).get("id").asLong();

        // Aluno 3 excede limite de vagas (2) -> 400 Bad Request
        mockMvc.perform(post("/api/palestras/" + palestraAbertaId + "/inscricoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno3Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("unidadeSaudeId", unidade1Id))))
                .andExpect(status().isBadRequest());

        // Dashboard do aluno 1 agora reflete inscrito=true e vagasRestantes=0
        mockMvc.perform(get("/api/alunos/me/dashboard/palestras-abertas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].inscrito").value(true))
                .andExpect(jsonPath("$[0].vagasRestantes").value(0))
                .andExpect(jsonPath("$[0].meuStatusPresenca").value("INSCRITO"));

        // 4. HUse-11 e HUal-11: Gerenciamento de PIN, confirmacao unica por CPF (409 duplicado) e validacao manual
        // Nao pode liberar PIN antes de gera-lo (400)
        mockMvc.perform(patch("/api/palestras/" + palestraAbertaId + "/pin/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("pinLiberado", true))))
                .andExpect(status().isBadRequest());

        // Secretaria gera PIN (ainda bloqueado)
        MvcResult pinRes = mockMvc.perform(post("/api/palestras/" + palestraAbertaId + "/pin/gerar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("liberar", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoPin").isNotEmpty())
                .andExpect(jsonPath("$.pinLiberado").value(false))
                .andReturn();
        String codigoPin = objectMapper.readTree(pinRes.getResponse().getContentAsString()).get("codigoPin").asString();

        // Aluno NAO pode ver codigoPin em GET /api/palestras/{id}; Secretaria pode
        mockMvc.perform(get("/api/palestras/" + palestraAbertaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoPin").value(nullValue()));

        mockMvc.perform(get("/api/palestras/" + palestraAbertaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoPin").value(codigoPin));

        // Aluno tentando registrar presenca com PIN ainda nao liberado -> 400
        mockMvc.perform(post("/api/palestras/" + palestraAbertaId + "/presenca/pin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("codigoPin", codigoPin))))
                .andExpect(status().isBadRequest());

        // Secretaria libera registro via PIN
        mockMvc.perform(patch("/api/palestras/" + palestraAbertaId + "/pin/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("pinLiberado", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pinLiberado").value(true));

        // Aluno 3 (nao inscrito) recebe 403
        mockMvc.perform(post("/api/palestras/" + palestraAbertaId + "/presenca/pin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno3Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("codigoPin", codigoPin))))
                .andExpect(status().isForbidden());

        // Aluno 1 envia PIN incorreto -> 400
        mockMvc.perform(post("/api/palestras/" + palestraAbertaId + "/presenca/pin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("codigoPin", "ERRADO"))))
                .andExpect(status().isBadRequest());

        // Aluno 1 envia PIN correto -> 200 PRESENTE
        mockMvc.perform(post("/api/palestras/" + palestraAbertaId + "/presenca/pin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("codigoPin", codigoPin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(insc1Id))
                .andExpect(jsonPath("$.statusPresenca").value("PRESENTE"))
                .andExpect(jsonPath("$.confirmadoViaPin").value(true));

        // Tentativa duplicada de PIN pelo mesmo CPF -> 409 Conflict
        mockMvc.perform(post("/api/palestras/" + palestraAbertaId + "/presenca/pin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("codigoPin", codigoPin))))
                .andExpect(status().isConflict());

        // Secretaria consulta lista de presencas e valida Aluna 2 manualmente como PRESENTE (e testa lote)
        mockMvc.perform(get("/api/palestras/" + palestraAbertaId + "/presencas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(patch("/api/palestras/" + palestraAbertaId + "/presencas/" + insc2Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("statusPresenca", "PRESENTE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusPresenca").value("PRESENTE"))
                .andExpect(jsonPath("$.confirmadoViaPin").value(false));

        // Ajuste em lote: Aluna 2 -> AUSENTE
        mockMvc.perform(patch("/api/palestras/" + palestraAbertaId + "/presencas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "registros", List.of(Map.of("inscricaoId", insc2Id, "statusPresenca", "AUSENTE"))
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].statusPresenca").value("AUSENTE"));

        // 5. HUpa03 e HUpa04: Card Minhas Palestras e Gestao de Slides pelo Palestrante
        mockMvc.perform(get("/api/palestrante/minhas-palestras")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pal1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[?(@.id == " + palestraAbertaId + ")].totalInscritos").value(2))
                .andExpect(jsonPath("$[?(@.id == " + palestraAbertaId + ")].totalPresentes").value(1));

        // Outro palestrante nao ve palestras do Palestrante 1
        mockMvc.perform(get("/api/palestrante/minhas-palestras")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pal2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Palestrante 1 anexa slides PDF
        byte[] slidesBytes = "%PDF-1.4\nSlides Vigilancia Epidemiologica ESPFOR\n".getBytes();
        MockMultipartFile slidesFile = new MockMultipartFile("arquivo", "slides-vigilancia.pdf", "application/pdf", slidesBytes);

        MvcResult matRes = mockMvc.perform(multipart("/api/palestras/" + palestraAbertaId + "/materiais")
                        .file(slidesFile)
                        .param("titulo", "Slides da Apresentacao")
                        .param("descricao", "Material de apoio da palestra")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pal1Token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo").value("Slides da Apresentacao"))
                .andExpect(jsonPath("$.palestraId").value(palestraAbertaId))
                .andReturn();
        long materialId = objectMapper.readTree(matRes.getResponse().getContentAsString()).get("id").asLong();

        // Palestrante 2 (nao vinculado) recebe 403 tentando anexar, listar ou remover material da palestra do Palestrante 1
        mockMvc.perform(multipart("/api/palestras/" + palestraAbertaId + "/materiais")
                        .file(slidesFile)
                        .param("titulo", "Invasao")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pal2Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/palestras/" + palestraAbertaId + "/materiais/" + materialId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pal2Token))
                .andExpect(status().isForbidden());

        // Aluno 1 (inscrito) lista e baixa o slide; Secretaria tambem baixa; Aluno 3 (nao inscrito) recebe 403
        mockMvc.perform(get("/api/palestras/" + palestraAbertaId + "/materiais")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].downloadUrl")
                        .value("/api/palestras/" + palestraAbertaId + "/materiais/" + materialId + "/download"));

        mockMvc.perform(get("/api/palestras/" + palestraAbertaId + "/materiais/" + materialId + "/download")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("slides-vigilancia.pdf")))
                .andExpect(content().bytes(slidesBytes));

        mockMvc.perform(get("/api/palestras/" + palestraAbertaId + "/materiais/" + materialId + "/download")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(content().bytes(slidesBytes));

        mockMvc.perform(get("/api/palestras/" + palestraAbertaId + "/materiais")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno3Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/palestras/" + palestraAbertaId + "/materiais/" + materialId + "/download")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno3Token))
                .andExpect(status().isForbidden());

        // Palestrante 1 exclui o material
        mockMvc.perform(delete("/api/palestras/" + palestraAbertaId + "/materiais/" + materialId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pal1Token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/palestras/" + palestraAbertaId + "/materiais")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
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

    private long registrarPendente(String nome, String email, String cpf, String senha, String perfil) throws Exception {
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
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long criarUnidadeSaude(String adminToken, String nome, String sigla) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auxiliares/unidades-saude")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nome", nome,
                                "sigla", sigla,
                                "endereco", "Rua Principal, 100"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long criarPalestra(
            String secToken,
            String titulo,
            LocalDate dataEvento,
            String inicio,
            String fim,
            int vagas,
            long palestranteId,
            String statusPalestra
    ) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/palestras")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(palestraPayload(
                                titulo, dataEvento, inicio, fim, vagas, palestranteId, statusPalestra
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private Map<String, Object> palestraPayload(
            String titulo,
            LocalDate dataEvento,
            String inicio,
            String fim,
            int vagas,
            long palestranteId,
            String statusPalestra
    ) {
        return Map.of(
                "titulo", titulo,
                "descricao", "Evento cientifico promovido pela ESPFOR",
                "dataEvento", dataEvento.toString(),
                "horarioInicio", inicio,
                "horarioFim", fim,
                "localOuLink", "Auditorio ESPFOR / https://meet.espfor.local/evento",
                "limiteVagas", vagas,
                "palestranteId", palestranteId,
                "status", statusPalestra
        );
    }
}
