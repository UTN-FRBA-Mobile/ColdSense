package com.coldwatch.backend.dto;

import com.coldwatch.backend.model.Heladera;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

/**
 * Una heladera como la recibe la app: los mismos campos que Heladera, más si es del usuario
 * que la pide o si la ve porque se la compartieron.
 *
 * @param propia false si es de otro usuario que lo invitó (no la puede compartir ni eliminar)
 */
public record HeladeraVista(
        @JsonUnwrapped Heladera heladera,
        boolean propia
) {
}
