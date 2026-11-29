package com.coldwatch.backend.model;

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

    public String nombreVisible() {
        return email != null ? email : uid;
    }
}
