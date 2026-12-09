package br.com.multaja.api.enums;

public enum TipoInfracao {
    BARULHO("Barulho"),
    ANIMAIS("Animais"),
    LIXO("Lixo"),
    OUTRO("Outro");

    private final String rotulo;

    TipoInfracao(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
