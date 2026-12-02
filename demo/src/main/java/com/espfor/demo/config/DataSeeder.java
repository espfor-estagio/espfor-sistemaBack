package com.espfor.demo.config;

import com.espfor.demo.model.ParametroInstitucional;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusUsuario;
import com.espfor.demo.repository.ParametroInstitucionalRepository;
import com.espfor.demo.repository.UsuarioRepository;
import com.espfor.demo.service.CpfUtils;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private final AppProperties appProperties;
    private final UsuarioRepository usuarioRepository;
    private final ParametroInstitucionalRepository parametroInstitucionalRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedInitialAdmin();
        seedParametrosInstitucionais();
    }

    private void seedInitialAdmin() {
        AppProperties.Seed.Admin adminCfg = appProperties.getSeed().getAdmin();
        if (!adminCfg.isEnabled()) {
            return;
        }
        if (usuarioRepository.existsByPerfil(PerfilUsuario.ADMIN)) {
            return;
        }

        String normalizedEmail = adminCfg.getEmail().trim().toLowerCase(Locale.ROOT);
        String normalizedCpf = CpfUtils.normalize(adminCfg.getCpf());

        Usuario admin = Usuario.builder()
                .nome(adminCfg.getNome().trim())
                .email(normalizedEmail)
                .cpf(normalizedCpf)
                .senhaHash(passwordEncoder.encode(adminCfg.getSenha()))
                .perfil(PerfilUsuario.ADMIN)
                .status(StatusUsuario.ATIVO)
                .build();

        usuarioRepository.save(admin);
        log.info("Administrador inicial criado via seed: {}", normalizedEmail);
    }

    private void seedParametrosInstitucionais() {
        if (parametroInstitucionalRepository.findFirstByOrderByIdAsc().isPresent()) {
            return;
        }
        ParametroInstitucional parametros = ParametroInstitucional.builder()
                .nomeInstituicao("Escola de Saude Publica de Fortaleza")
                .siglaInstituicao("ESPFOR")
                .templateCabecalho("<header><h1>{{NOME_INSTITUICAO}}</h1></header>")
                .templateRodape("<footer><p>{{NOME_INSTITUICAO}} — Documento oficial emitido eletronicamente</p></footer>")
                .build();
        parametroInstitucionalRepository.save(parametros);
        log.info("Parametros institucionais padrao inicializados.");
    }
}
