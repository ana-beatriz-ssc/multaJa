package br.com.multaja.gateway.filtro;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** Escreve erros do gateway no mesmo formato {status, mensagem, timestamp} usado pelos servicos. */
final class RespostaErro {

    private RespostaErro() {
    }

    static Mono<Void> escrever(ServerWebExchange exchange, ObjectMapper objectMapper, HttpStatus status, String mensagem) {
        ServerHttpResponse resposta = exchange.getResponse();
        resposta.setStatusCode(status);
        resposta.getHeaders().setContentType(new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8));
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("status", status.value());
        corpo.put("mensagem", mensagem);
        corpo.put("timestamp", OffsetDateTime.now().toString());
        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(corpo);
        } catch (JsonProcessingException e) {
            bytes = ("{\"status\":" + status.value() + "}").getBytes(StandardCharsets.UTF_8);
        }
        return resposta.writeWith(Mono.just(resposta.bufferFactory().wrap(bytes)));
    }
}
