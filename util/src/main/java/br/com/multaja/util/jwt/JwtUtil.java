package br.com.multaja.util.jwt;

import br.com.multaja.api.enums.Perfil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;

public class JwtUtil {

    private static final String CLAIM_NOME = "nome";
    private static final String CLAIM_PERFIL = "perfil";
    private static final String CLAIM_UNIDADES = "unidades";

    private final SecretKey chave;
    private final Duration validade;

    public JwtUtil(String segredo, Duration validade) {
        if (segredo == null || segredo.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("O segredo do JWT deve ter pelo menos 32 caracteres.");
        }
        this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
        this.validade = validade;
    }

    public String gerar(Long id, String nome, Perfil perfil, List<Long> unidades) {
        Instant agora = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(id))
                .claim(CLAIM_NOME, nome)
                .claim(CLAIM_PERFIL, perfil.name())
                .claim(CLAIM_UNIDADES, unidades)
                .issuedAt(Date.from(agora))
                .expiration(Date.from(agora.plus(validade)))
                .signWith(chave, Jwts.SIG.HS256)
                .compact();
    }

    public DadosToken validar(String token) {
        Claims claims = Jwts.parser().verifyWith(chave).build().parseSignedClaims(token).getPayload();
        List<?> brutas = claims.get(CLAIM_UNIDADES, List.class);
        List<Long> unidades = brutas == null
                ? List.of()
                : brutas.stream().map(valor -> ((Number) valor).longValue()).toList();
        return new DadosToken(
                Long.valueOf(claims.getSubject()),
                claims.get(CLAIM_NOME, String.class),
                Perfil.valueOf(claims.get(CLAIM_PERFIL, String.class)),
                unidades);
    }
}
