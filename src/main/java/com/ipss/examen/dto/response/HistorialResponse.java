package com.ipss.examen.dto.response;

import java.time.Instant;

public record HistorialResponse<T>(
        Long revision,
        Instant fecha,
        String tipoCambio,
        T datos) {
}
