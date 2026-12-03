package com.espfor.demo.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI espforOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ESPFOR — API REST de Gestao Academica, Administrativa e de Eventos")
                        .description("""
                                API REST completa do backend ESPFOR (Spring Boot + SQLite 3 + Flyway + JWT), \
                                cobrindo todas as 53 historias de usuario dos 6 perfis (ADMIN, COORDENADOR, \
                                SECRETARIA, PROFESSOR, PALESTRANTE e ALUNO). \
                                Autentique-se em POST /api/auth/login e informe o token JWT no botao Authorize.""")
                        .version("1.0.0")
                        .contact(new Contact().name("Equipe ESPFOR")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME_NAME, new SecurityScheme()
                                .name(BEARER_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Informe o token JWT retornado por /api/auth/login")));
    }
}
