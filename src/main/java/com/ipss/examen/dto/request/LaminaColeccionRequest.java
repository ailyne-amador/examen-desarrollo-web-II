package com.ipss.examen.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record LaminaColeccionRequest(
        @NotNull(message = "Debe indicar si la lámina está obtenida")
        Boolean obtenida,
        @NotNull(message = "La cantidad de repetidas es obligatoria")
        @Min(value = 0, message = "La cantidad de repetidas no puede ser negativa")
        Integer cantidadRepetidas) {

    @AssertTrue(message = "Si la lámina no está obtenida, la cantidad de repetidas debe ser 0")
    public boolean isColeccionValida() {
        return !Boolean.FALSE.equals(obtenida)
                || cantidadRepetidas == null
                || cantidadRepetidas == 0;
    }
}
