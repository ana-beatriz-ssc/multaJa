package br.com.multaja.api;

public final class CabecalhosInternos {

    // credencial compartilhada pelos microsservicos nas chamadas feign; o gateway remove este cabecalho dos clientes
    public static final String TOKEN = "X-Token-Interno";

    private CabecalhosInternos() {
    }
}
