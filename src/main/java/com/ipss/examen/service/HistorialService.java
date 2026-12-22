package com.ipss.examen.service;

import java.util.List;

import com.ipss.examen.dto.response.AlbumResponse;
import com.ipss.examen.dto.response.HistorialResponse;
import com.ipss.examen.dto.response.LaminaHistorialDatosResponse;

public interface HistorialService {

    List<HistorialResponse<AlbumResponse>> historialAlbum(Long id);

    List<HistorialResponse<LaminaHistorialDatosResponse>> historialLamina(Long id);
}
