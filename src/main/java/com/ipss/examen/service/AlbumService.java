package com.ipss.examen.service;

import java.util.List;

import com.ipss.examen.dto.request.AlbumRequest;
import com.ipss.examen.dto.response.AlbumProgresoResponse;
import com.ipss.examen.dto.response.AlbumResponse;

public interface AlbumService {

    AlbumResponse crear(AlbumRequest request);

    List<AlbumResponse> listar();

    AlbumResponse obtenerPorId(Long id);

    AlbumProgresoResponse progreso(Long id);

    AlbumResponse actualizar(Long id, AlbumRequest request);

    void eliminar(Long id);
}
