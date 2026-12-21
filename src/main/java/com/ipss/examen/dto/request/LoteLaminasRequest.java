package com.ipss.examen.dto.request;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LoteLaminasRequest(
        @NotEmpty(message = "El lote debe contener al menos una lámina")
        @Size(max = 1000, message = "El lote no puede superar 1000 láminas")
        List<@NotNull @Valid LaminaRequest> laminas) {
}
