package br.com.multaja.api.enums;

public enum StatusContestacao {
    AGUARDANDO_ANALISE("Aguardando análise"),
    ACEITA("Aceita"),
    REJEITADA("Rejeitada");

    private final String rotulo;

    StatusContestacao(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
