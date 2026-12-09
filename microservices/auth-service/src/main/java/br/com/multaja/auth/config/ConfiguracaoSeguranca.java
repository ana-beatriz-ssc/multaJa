package br.com.multaja.auth.config;

import br.com.multaja.util.jwt.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;

@Configuration
public class ConfiguracaoSeguranca {

    @Bean
    public JwtUtil jwtUtil(@Value("${jwt.segredo}") String segredo,
                           @Value("${jwt.validade-horas:8}") long validadeHoras) {
        return new JwtUtil(segredo, Duration.ofHours(validadeHoras));
    }

    @Bean
    public PasswordEncoder codificadorSenha() {
        return new BCryptPasswordEncoder();
    }
}
