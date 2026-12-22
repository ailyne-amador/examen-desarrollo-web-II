package com.ipss.examen.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.ipss.examen.dto.request.AlbumRequest;
import com.ipss.examen.dto.response.AlbumProgresoResponse;
import com.ipss.examen.dto.response.AlbumResponse;
import com.ipss.examen.exception.RecursoNoEncontradoException;
import com.ipss.examen.exception.ReglaNegocioException;
import com.ipss.examen.mapper.AlbumMapper;
import com.ipss.examen.model.Album;
import com.ipss.examen.model.LaminaImagen;
import com.ipss.examen.repository.AlbumRepository;
import com.ipss.examen.repository.LaminaRepository;
import com.ipss.examen.repository.LaminaImagenRepository;
import com.ipss.examen.service.AlbumService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AlbumServiceImpl implements AlbumService {

    private final AlbumRepository albumRepository;
    private final LaminaRepository laminaRepository;
    private final LaminaImagenRepository laminaImagenRepository;
    private final AlbumMapper albumMapper;

    @Override
    public AlbumResponse crear(AlbumRequest request) {
        Album album = albumRepository.saveAndFlush(albumMapper.toEntity(request));
        return albumMapper.toResponse(album);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AlbumResponse> listar() {
        return albumRepository.findAll().stream()
                .map(albumMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AlbumResponse obtenerPorId(Long id) {
        return albumMapper.toResponse(buscarPorId(id));
    }

    @Override
    @Transactional(readOnly = true)
    public AlbumProgresoResponse progreso(Long id) {
        Album album = buscarPorId(id);
        long registradas = laminaRepository.countByAlbum_Id(id);
        long obtenidas = laminaRepository.countByAlbum_IdAndObtenidaTrue(id);
        long totalLaminas = album.getTotalLaminas();
        long totalRepetidas = laminaRepository.sumCantidadRepetidasByAlbum_Id(id).orElse(0L);
        BigDecimal porcentaje = BigDecimal.valueOf(obtenidas)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalLaminas), 2, RoundingMode.HALF_UP);
        return new AlbumProgresoResponse(
                registradas, obtenidas, totalLaminas - obtenidas, totalLaminas - registradas,
                totalRepetidas, porcentaje);
    }

    @Override
    public AlbumResponse actualizar(Long id, AlbumRequest request) {
        Album album = buscarPorIdParaActualizar(id);
        long laminasRegistradas = laminaRepository.countByAlbum_Id(id);
        if (request.totalLaminas() < laminasRegistradas) {
            throw new ReglaNegocioException(
                    "El total de láminas no puede ser menor que las láminas registradas");
        }
        albumMapper.updateEntity(album, request);
        return albumMapper.toResponse(albumRepository.saveAndFlush(album));
    }

    @Override
    public void eliminar(Long id) {
        Album album = buscarPorId(id);
        List<LaminaImagen> imagenes = laminaImagenRepository.findAllByLamina_Album_Id(id);
        if (!imagenes.isEmpty()) {
            laminaImagenRepository.deleteAll(imagenes);
            laminaImagenRepository.flush();
        }
        albumRepository.delete(album);
    }

    private Album buscarPorIdParaActualizar(Long id) {
        return albumRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El álbum con id " + id + " no existe"));
    }

    private Album buscarPorId(Long id) {
        return albumRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El álbum con id " + id + " no existe"));
    }
}
