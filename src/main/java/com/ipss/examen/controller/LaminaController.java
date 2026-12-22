package com.ipss.examen.controller;

import java.util.List;

import com.ipss.examen.dto.request.LaminaColeccionRequest;
import com.ipss.examen.dto.request.LaminaRequest;
import com.ipss.examen.dto.request.LoteLaminasRequest;
import com.ipss.examen.dto.response.HistorialResponse;
import com.ipss.examen.dto.response.LaminaHistorialDatosResponse;
import com.ipss.examen.dto.response.LaminaResponse;
import com.ipss.examen.dto.response.LaminasRepetidasResponse;
import com.ipss.examen.service.HistorialService;
import com.ipss.examen.service.LaminaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class LaminaController {

    private final LaminaService laminaService;
    private final HistorialService historialService;

    @PostMapping("/albumes/{albumId}/laminas")
    @ResponseStatus(HttpStatus.CREATED)
    public LaminaResponse crear(@PathVariable Long albumId, @Valid @RequestBody LaminaRequest request) {
        return laminaService.crear(albumId, request);
    }

    @PostMapping("/albumes/{albumId}/laminas/lote")
    @ResponseStatus(HttpStatus.CREATED)
    public List<LaminaResponse> crearLote(
            @PathVariable Long albumId, @Valid @RequestBody LoteLaminasRequest request) {
        return laminaService.crearLote(albumId, request);
    }

    @GetMapping("/albumes/{albumId}/laminas")
    public List<LaminaResponse> listarPorAlbum(@PathVariable Long albumId) {
        return laminaService.listarPorAlbum(albumId);
    }

    @GetMapping("/albumes/{albumId}/laminas/faltantes")
    public List<LaminaResponse> listarFaltantes(@PathVariable Long albumId) {
        return laminaService.listarFaltantes(albumId);
    }

    @GetMapping("/albumes/{albumId}/laminas/repetidas")
    public LaminasRepetidasResponse listarRepetidas(@PathVariable Long albumId) {
        return laminaService.listarRepetidas(albumId);
    }

    @GetMapping("/laminas/{id}")
    public LaminaResponse obtenerPorId(@PathVariable Long id) {
        return laminaService.obtenerPorId(id);
    }

    @GetMapping("/laminas/{id}/historial")
    public List<HistorialResponse<LaminaHistorialDatosResponse>> historial(@PathVariable Long id) {
        return historialService.historialLamina(id);
    }

    @PutMapping("/laminas/{id}")
    public LaminaResponse actualizar(@PathVariable Long id, @Valid @RequestBody LaminaRequest request) {
        return laminaService.actualizar(id, request);
    }

    @PatchMapping("/laminas/{id}/coleccion")
    public LaminaResponse actualizarColeccion(
            @PathVariable Long id, @Valid @RequestBody LaminaColeccionRequest request) {
        return laminaService.actualizarColeccion(id, request);
    }

    @DeleteMapping("/laminas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        laminaService.eliminar(id);
    }
}
