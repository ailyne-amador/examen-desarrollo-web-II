package com.ipss.examen.dto.request;

import java.time.Year;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AlbumRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150, message = "El nombre no puede superar 150 caracteres")
        String nombre,
        @Size(max = 100, message = "La editorial no puede superar 100 caracteres")
        String editorial,
        @NotNull(message = "El total de láminas es obligatorio")
        @Min(value = 1, message = "El total de láminas debe ser al menos 1")
        Integer totalLaminas,
        Integer anioLanzamiento,
        @Size(max = 80, message = "La categoría no puede superar 80 caracteres")
        String categoria) {

    @AssertTrue(message = "El año de lanzamiento debe estar entre 1900 y el próximo año")
    public boolean isAnioLanzamientoValido() {
        return anioLanzamiento == null
                || (anioLanzamiento >= 1900 && anioLanzamiento <= Year.now().getValue() + 1);
    }
}
