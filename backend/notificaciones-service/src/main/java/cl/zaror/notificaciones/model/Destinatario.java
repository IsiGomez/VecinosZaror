package cl.zaror.notificaciones.model;

import java.util.List;

public enum Destinatario {

    TODOS(List.of("VECINO", "SECRETARIA", "TESORERIA", "DIRECTIVA")),
    VECINOS(List.of("VECINO")),
    DIRECTIVA(List.of("SECRETARIA", "TESORERIA", "DIRECTIVA"));

    private final List<String> roles;

    Destinatario(List<String> roles) {
        this.roles = roles;
    }

    public List<String> getRoles() {
        return roles;
    }

}
