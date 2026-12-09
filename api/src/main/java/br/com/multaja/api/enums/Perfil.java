package br.com.multaja.api.enums;

public enum Perfil {
    ADMIN("Administrador"),
    PROPRIETARIO("Proprietário");

    private final String rotulo;

    Perfil(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
