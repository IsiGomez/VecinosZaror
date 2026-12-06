package cl.zaror.usuarios.dto.request;

/** Solo dígitos, + - ( ) espacio, con 8 a 11 dígitos. Vacío es válido. */
public final class TelefonoPatron {

    public static final String REGEX = "^(|(?=(?:\\D*\\d){8,11}\\D*$)[0-9+\\-() ]+)$";

    private TelefonoPatron() {}

}
