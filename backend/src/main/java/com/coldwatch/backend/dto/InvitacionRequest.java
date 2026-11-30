package com.coldwatch.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Body para invitar a un usuario a una heladera (POST /heladeras/{id}/invitaciones). */
public record InvitacionRequest(
        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no es válido")
        String email
) {
}
