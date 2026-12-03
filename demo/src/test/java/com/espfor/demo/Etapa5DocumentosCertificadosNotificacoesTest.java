package com.espfor.demo;

import static org.junit.jupiter.api.Assertions.*;

import com.espfor.demo.dto.documento.*;
import com.espfor.demo.dto.palestra.EmitirCertificadosPalestraRequest;
import com.espfor.demo.model.*;
import com.espfor.demo.model.enums.*;
import com.espfor.demo.repository.*;
import com.espfor.demo.service.*;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class Etapa5DocumentosCertificadosNotificacoesTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void configureTestProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () ->
            "jdbc:sqlite:" + tempDir.resolve("espfor-etapa5-test.db").toAbsolutePath() + "?foreign_keys=on&journal_mode=WAL&busy_timeout=5000");
        registry.add("app.storage.base-dir", () ->
            tempDir.resolve("storage").toAbsolutePath().toString());
    }

    @Autowired private ModeloDocumentoService modeloService;
    @Autowired private SolicitacaoDocumentoService solicService;
    @Autowired private CertificadoPalestraService certPalestraService;
    @Autowired private NotificacaoService notifService;
    @Autowired private FileStorageService storageService;
    @Autowired private UsuarioRepository usuarioRepo;
    @Autowired private CursoRepository cursoRepo;
    @Autowired private PalestraRepository palestraRepo;
    @Autowired private InscricaoPalestraRepository inscPalestraRepo;
    @Autowired private UnidadeSaudeRepository unidadeSaudeRepo;

    @Test
    void deveAprovarSolicitacaoGerarPdfENotificarAluno() {
        Usuario secretaria = salvarUsuario("Sec Teste", "sec5@espfor.br", "11122233344", PerfilUsuario.SECRETARIA);
        Usuario aluno = salvarUsuario("Aluno Teste", "aluno5@espfor.br", "55566677788", PerfilUsuario.ALUNO);
        Curso curso = cursoRepo.save(Curso.builder()
            .nome("Urgência Clínica").cargaHoraria(40).quantidadeVagas(30)
            .dataInicio(LocalDate.now()).dataFim(LocalDate.now().plusDays(10)).ativo(true).build());

        var modelo = modeloService.criar(new ModeloDocumentoRequest(
            "Certificado Curso Padrão", TipoModeloDocumento.CERTIFICADO_CURSO,
            "<p>Certificamos que <b>{{NOME_ALUNO}}</b> (CPF {{CPF}}) concluiu {{CURSO}} ({{CARGA_HORARIA}}h).</p>", true
        ), secretaria);

        var solic = solicService.solicitar(new CriarSolicitacaoDocumentoRequest(curso.getId(), null, TipoSolicitacaoDocumento.CERTIFICADO), aluno);
        var aprovada = solicService.aprovar(solic.id(), new AprovarSolicitacaoDocumentoRequest(modelo.id()), secretaria);

        assertEquals(StatusSolicitacaoDocumento.APROVADA, aprovada.status());
        assertNotNull(aprovada.codigoAutenticidade());

        var docSalvo = solicService.buscarParaDownload(solic.id(), aluno);
        assertTrue(storageService.carregarComoResource(docSalvo.getArquivoPdfPath()).exists());

        var central = notifService.listarMinhas(aluno.getId());
        assertEquals(1, central.naoLidas());
        assertEquals("SOLICITACAO_DOCUMENTO", central.itens().get(0).anexoTipo());
    }

    @Test
    void deveEmitirCertificadoPalestraApenasParaPalestranteEAlunosPresentes() {
        Usuario secretaria = salvarUsuario("Sec Eventos", "secev@espfor.br", "10101010101", PerfilUsuario.SECRETARIA);
        Usuario palestrante = salvarUsuario("Dr. Palestrante", "pal@espfor.br", "20202020202", PerfilUsuario.PALESTRANTE);
        Usuario alunoPresente = salvarUsuario("Aluno Presente", "pres@espfor.br", "30303030303", PerfilUsuario.ALUNO);
        Usuario alunoAusente = salvarUsuario("Aluno Ausente", "aus@espfor.br", "40404040404", PerfilUsuario.ALUNO);

        var modelo = modeloService.criar(new ModeloDocumentoRequest(
            "Certificado Palestra", TipoModeloDocumento.CERTIFICADO_PALESTRA_ALUNO,
            "<p>Certificamos {{NOME_PARTICIPANTE}} como {{PAPEL}} na palestra {{PALESTRA}}.</p>", true
        ), secretaria);

        Palestra palestra = palestraRepo.save(Palestra.builder()
            .titulo("Saúde Coletiva")
            .dataEvento(LocalDate.now())
            .horarioInicio(LocalTime.of(14, 0))
            .horarioFim(LocalTime.of(16, 0))
            .localOuLink("Auditório")
            .limiteVagas(50)
            .palestrante(palestrante)
            .status(StatusPalestra.ENCERRADA)
            .pinLiberado(false)
            .criadoPor(secretaria)
            .criadoEm(LocalDateTime.now())
            .build());

        UnidadeSaude unidade = unidadeSaudeRepo.findAll().stream().findFirst()
            .orElseGet(() -> unidadeSaudeRepo.save(UnidadeSaude.builder().nome("UBS Teste").ativo(true).build()));

        inscPalestraRepo.save(InscricaoPalestra.builder()
            .palestra(palestra).aluno(alunoPresente).cpfAluno(alunoPresente.getCpf())
            .unidadeSaude(unidade).statusPresenca(StatusPresencaPalestra.PRESENTE).confirmadoViaPin(false).build());
        inscPalestraRepo.save(InscricaoPalestra.builder()
            .palestra(palestra).aluno(alunoAusente).cpfAluno(alunoAusente.getCpf())
            .unidadeSaude(unidade).statusPresenca(StatusPresencaPalestra.AUSENTE).confirmadoViaPin(false).build());

        int emitidos = certPalestraService.emitirEmLote(palestra.getId(), new EmitirCertificadosPalestraRequest(modelo.id(), modelo.id()), secretaria);

        assertEquals(2, emitidos);
        assertEquals(1, certPalestraService.listarMeus(palestrante.getId()).size());
        assertEquals(1, certPalestraService.listarMeus(alunoPresente.getId()).size());
        assertTrue(certPalestraService.listarMeus(alunoAusente.getId()).isEmpty());
    }

    private Usuario salvarUsuario(String nome, String email, String cpf, PerfilUsuario perfil) {
        return usuarioRepo.save(Usuario.builder()
            .nome(nome).email(email).cpf(cpf).senhaHash("hash")
            .perfil(perfil).status(StatusUsuario.ATIVO).build());
    }
}