package br.com.multaja.gateway.config;

import br.com.multaja.gateway.limite.LimitadorRequisicoes;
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

    @Bean
    public LimitadorRequisicoes limiteGeral(@Value("${limite.geral.requisicoes-por-minuto}") int porMinuto) {
        return new LimitadorRequisicoes(porMinuto, Duration.ofMinutes(1));
    }

    @Bean
    public LimitadorRequisicoes limiteFalhasLogin(@Value("${limite.login.falhas-por-minuto}") int porMinuto) {
        return new LimitadorRequisicoes(porMinuto, Duration.ofMinutes(1));
    }
}
