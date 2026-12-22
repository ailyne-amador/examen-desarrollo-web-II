package com.ipss.examen.dto.response;

import java.math.BigDecimal;

public record AlbumProgresoResponse(
        long registradas,
        long obtenidas,
        long faltantes,
        long sinRegistrar,
        long totalRepetidas,
        BigDecimal porcentaje) {
}
