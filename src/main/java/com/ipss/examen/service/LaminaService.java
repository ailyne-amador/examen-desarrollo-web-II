package com.ipss.examen.service;

import java.util.List;

import com.ipss.examen.dto.request.LaminaColeccionRequest;
import com.ipss.examen.dto.request.LaminaRequest;
import com.ipss.examen.dto.request.LoteLaminasRequest;
import com.ipss.examen.dto.response.LaminaResponse;
import com.ipss.examen.dto.response.LaminasRepetidasResponse;

public interface LaminaService {

    LaminaResponse crear(Long albumId, LaminaRequest request);

    List<LaminaResponse> crearLote(Long albumId, LoteLaminasRequest request);

    List<LaminaResponse> listarPorAlbum(Long albumId);

    List<LaminaResponse> listarFaltantes(Long albumId);

    LaminasRepetidasResponse listarRepetidas(Long albumId);

    LaminaResponse obtenerPorId(Long id);

    LaminaResponse actualizar(Long id, LaminaRequest request);

    LaminaResponse actualizarColeccion(Long id, LaminaColeccionRequest request);

    void eliminar(Long id);
}
