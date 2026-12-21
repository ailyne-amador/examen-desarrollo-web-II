package com.ipss.examen.dto.response;

import java.time.Instant;

public record AlbumResponse(
        Long id,
        String nombre,
        String editorial,
        Integer totalLaminas,
        Integer anioLanzamiento,
        String categoria,
        Instant createdAt,
        Instant updatedAt) {
}
