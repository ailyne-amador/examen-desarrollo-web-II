package com.ipss.examen.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LaminaRequest(
        @NotBlank(message = "El número es obligatorio")
        @Size(max = 20, message = "El número no puede superar 20 caracteres")
        String numero,
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150, message = "El nombre no puede superar 150 caracteres")
        String nombre,
        @Size(max = 50, message = "La rareza no puede superar 50 caracteres")
        String rareza,
        Boolean obtenida,
        @Min(value = 0, message = "La cantidad de repetidas no puede ser negativa")
        Integer cantidadRepetidas) {

    public LaminaRequest {
        obtenida = Boolean.TRUE.equals(obtenida);
        cantidadRepetidas = cantidadRepetidas == null ? 0 : cantidadRepetidas;
    }

    @AssertTrue(message = "Si la lámina no está obtenida, la cantidad de repetidas debe ser 0")
    public boolean isColeccionValida() {
        return obtenida || cantidadRepetidas == 0;
    }
}
