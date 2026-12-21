package com.ipss.examen.dto.response;

import java.time.Instant;

public record LaminaResponse(
        Long id,
        Long albumId,
        String numero,
        String nombre,
        String rareza,
        boolean obtenida,
        int cantidadRepetidas,
        boolean tieneImagen,
        Instant createdAt,
        Instant updatedAt) {
}
