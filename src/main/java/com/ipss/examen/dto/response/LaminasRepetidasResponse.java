package com.ipss.examen.dto.response;

import java.util.List;

public record LaminasRepetidasResponse(List<LaminaResponse> laminas, long totalRepetidas) {
}
