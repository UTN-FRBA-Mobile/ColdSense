package com.coldwatch.backend.model;

import java.util.List;

/**
 * Usuario que hace la llamada. Lo arma FirebaseAuthenticationFilter a partir del token de Firebase.
 *
 * @param uid   id del usuario en Firebase Authentication: es lo que decide de quién es cada heladera
 * @param email solo para mostrarlo en el simulador (puede ser null, ej: si entró con el teléfono)
 */
public record Usuario(
        String uid,
        String email
) {

    /**
     * El usuario mock de los builds debug (llama sin token desde el emulador) y,
     * en modo demo, cualquiera que llame desde esta PC. Es el dueño de las heladeras de ejemplo.
     */
    public static final Usuario DEMO = new Usuario("demo", "demo@coldsense.com");

    /**
     * Segundo usuario mock, para probar las invitaciones con un solo celular y sin Firebase.
     * La app lo pide con el header X-Usuario-Demo (solo se acepta desde esta PC).
     */
    public static final Usuario DEMO_2 = new Usuario("demo2", "demo2@coldsense.com");

    public static final List<Usuario> DEMOS = List.of(DEMO, DEMO_2);

    /** El usuario mock con ese uid; si no hay ninguno, el demo. */
    public static Usuario demo(String uid) {
        return DEMOS.stream()
                .filter(usuario -> usuario.uid().equals(uid))
                .findFirst()
                .orElse(DEMO);
    }

    public String nombreVisible() {
        return email != null ? email : uid;
    }
}
