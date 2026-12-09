package br.com.multaja.gateway.config;

import br.com.multaja.util.jwt.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class ConfiguracaoGateway {

    @Bean
    public JwtUtil jwtUtil(@Value("${jwt.segredo}") String segredo) {
        return new JwtUtil(segredo, Duration.ofHours(8));
    }
}
