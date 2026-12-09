package br.com.multaja.api.enums;

public enum StatusNotificacao {
    PENDENTE("Pendente"),
    CONTESTADA("Contestada"),
    ENCERRADA("Encerrada");

    private final String rotulo;

    StatusNotificacao(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
