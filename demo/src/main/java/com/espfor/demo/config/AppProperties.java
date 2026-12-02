package com.espfor.demo.config;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Cors cors = new Cors();
    private Storage storage = new Storage();
    private Seed seed = new Seed();

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private long expirationMs = 86400000L;
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class Storage {
        private String baseDir = "./storage";
    }

    @Getter
    @Setter
    public static class Seed {
        private Admin admin = new Admin();

        @Getter
        @Setter
        public static class Admin {
            private boolean enabled = true;
            private String nome = "Administrador ESPFOR";
            private String email = "admin@espfor.local";
            private String cpf = "00000000000";
            private String senha = "Admin@123";
        }
    }
}
