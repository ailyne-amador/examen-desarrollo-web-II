package com.ipss.examen.mapper;

import com.ipss.examen.dto.request.LaminaColeccionRequest;
import com.ipss.examen.dto.request.LaminaRequest;
import com.ipss.examen.dto.response.LaminaHistorialDatosResponse;
import com.ipss.examen.dto.response.LaminaResponse;
import com.ipss.examen.model.Album;
import com.ipss.examen.model.Lamina;
import org.springframework.stereotype.Component;

@Component
public class LaminaMapper {

    public Lamina toEntity(Album album, LaminaRequest request) {
        return Lamina.builder()
                .album(album)
                .numero(request.numero())
                .nombre(request.nombre())
                .rareza(request.rareza())
                .obtenida(request.obtenida())
                .cantidadRepetidas(request.cantidadRepetidas())
                .build();
    }

    public void updateEntity(Lamina lamina, LaminaRequest request) {
        lamina.setNumero(request.numero());
        lamina.setNombre(request.nombre());
        lamina.setRareza(request.rareza());
        lamina.setObtenida(request.obtenida());
        lamina.setCantidadRepetidas(request.cantidadRepetidas());
    }

    public void updateColeccion(Lamina lamina, LaminaColeccionRequest request) {
        lamina.setObtenida(request.obtenida());
        lamina.setCantidadRepetidas(request.cantidadRepetidas());
    }

    public LaminaResponse toResponse(Lamina lamina, boolean tieneImagen) {
        return new LaminaResponse(
                lamina.getId(),
                lamina.getAlbum().getId(),
                lamina.getNumero(),
                lamina.getNombre(),
                lamina.getRareza(),
                lamina.isObtenida(),
                lamina.getCantidadRepetidas(),
                tieneImagen,
                lamina.getCreatedAt(),
                lamina.getUpdatedAt());
    }

    public LaminaHistorialDatosResponse toHistorialDatos(Lamina lamina) {
        return new LaminaHistorialDatosResponse(
                lamina.getId(),
                lamina.getAlbum().getId(),
                lamina.getNumero(),
                lamina.getNombre(),
                lamina.getRareza(),
                lamina.isObtenida(),
                lamina.getCantidadRepetidas(),
                lamina.getCreatedAt(),
                lamina.getUpdatedAt());
    }

}
