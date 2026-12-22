package com.ipss.examen.controller;

import java.util.List;

import com.ipss.examen.dto.request.AlbumRequest;
import com.ipss.examen.dto.response.AlbumProgresoResponse;
import com.ipss.examen.dto.response.AlbumResponse;
import com.ipss.examen.dto.response.HistorialResponse;
import com.ipss.examen.service.AlbumService;
import com.ipss.examen.service.HistorialService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/albumes")
@RequiredArgsConstructor
public class AlbumController {

    private final AlbumService albumService;
    private final HistorialService historialService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AlbumResponse crear(@Valid @RequestBody AlbumRequest request) {
        return albumService.crear(request);
    }

    @GetMapping
    public List<AlbumResponse> listar() {
        return albumService.listar();
    }

    @GetMapping("/{id}")
    public AlbumResponse obtenerPorId(@PathVariable Long id) {
        return albumService.obtenerPorId(id);
    }

    @GetMapping("/{id}/progreso")
    public AlbumProgresoResponse progreso(@PathVariable Long id) {
        return albumService.progreso(id);
    }

    @GetMapping("/{id}/historial")
    public List<HistorialResponse<AlbumResponse>> historial(@PathVariable Long id) {
        return historialService.historialAlbum(id);
    }

    @PutMapping("/{id}")
    public AlbumResponse actualizar(@PathVariable Long id, @Valid @RequestBody AlbumRequest request) {
        return albumService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        albumService.eliminar(id);
    }
}
