package com.ipss.examen.dto.response;

import java.time.Instant;

public record LaminaHistorialDatosResponse(
        Long id,
        Long albumId,
        String numero,
        String nombre,
        String rareza,
        boolean obtenida,
        int cantidadRepetidas,
        Instant createdAt,
        Instant updatedAt) {
}
