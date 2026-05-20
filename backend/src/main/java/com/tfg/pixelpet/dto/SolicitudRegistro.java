package com.tfg.pixelpet.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SolicitudRegistro(
    @Email
    @NotBlank
    @Size(max = 180)
    String email,

    @NotBlank
    @Size(min = 3, max = 80)
    String username,

    @NotBlank
    @Size(min = 8, max = 72)
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).+$",
        message = "La contraseña debe tener una mayúscula, una minúscula, un número y un símbolo."
    )
    String password,

    @Size(max = 60)
    String preferredPetSpecies
) {
}
