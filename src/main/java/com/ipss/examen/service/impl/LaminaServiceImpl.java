package com.ipss.examen.service.impl;

import java.util.List;

import com.ipss.examen.dto.request.LaminaColeccionRequest;
import com.ipss.examen.dto.request.LaminaRequest;
import com.ipss.examen.dto.response.LaminaResponse;
import com.ipss.examen.exception.RecursoNoEncontradoException;
import com.ipss.examen.exception.ReglaNegocioException;
import com.ipss.examen.mapper.LaminaMapper;
import com.ipss.examen.model.Album;
import com.ipss.examen.model.Lamina;
import com.ipss.examen.repository.AlbumRepository;
import com.ipss.examen.repository.LaminaRepository;
import com.ipss.examen.service.LaminaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class LaminaServiceImpl implements LaminaService {

    private final AlbumRepository albumRepository;
    private final LaminaRepository laminaRepository;
    private final LaminaMapper laminaMapper;

    @Override
    public LaminaResponse crear(Long albumId, LaminaRequest request) {
        Album album = albumRepository.findByIdForUpdate(albumId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El álbum con id " + albumId + " no existe"));
        validarNumeroDisponible(albumId, request.numero(), null);
        if (laminaRepository.countByAlbum_Id(albumId) >= album.getTotalLaminas()) {
            throw new ReglaNegocioException("El álbum ya alcanzó el total de láminas permitido");
        }

        Lamina lamina = laminaRepository.saveAndFlush(laminaMapper.toEntity(album, request));
        return laminaMapper.toResponse(lamina);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LaminaResponse> listarPorAlbum(Long albumId) {
        if (!albumRepository.existsById(albumId)) {
            throw new RecursoNoEncontradoException("El álbum con id " + albumId + " no existe");
        }
        return laminaRepository.findAllByAlbum_Id(albumId).stream()
                .map(laminaMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LaminaResponse obtenerPorId(Long id) {
        return laminaMapper.toResponse(buscarPorId(id));
    }

    @Override
    public LaminaResponse actualizar(Long id, LaminaRequest request) {
        Lamina lamina = buscarPorId(id);
        validarNumeroDisponible(lamina.getAlbum().getId(), request.numero(), id);
        laminaMapper.updateEntity(lamina, request);
        return laminaMapper.toResponse(laminaRepository.saveAndFlush(lamina));
    }

    @Override
    public LaminaResponse actualizarColeccion(Long id, LaminaColeccionRequest request) {
        Lamina lamina = buscarPorId(id);
        laminaMapper.updateColeccion(lamina, request);
        return laminaMapper.toResponse(laminaRepository.saveAndFlush(lamina));
    }

    @Override
    public void eliminar(Long id) {
        laminaRepository.delete(buscarPorId(id));
    }

    private void validarNumeroDisponible(Long albumId, String numero, Long laminaId) {
        boolean duplicado = laminaId == null
                ? laminaRepository.existsByAlbum_IdAndNumeroIgnoreCase(albumId, numero)
                : laminaRepository.existsByAlbum_IdAndNumeroIgnoreCaseAndIdNot(albumId, numero, laminaId);
        if (duplicado) {
            throw new ReglaNegocioException("Ya existe una lámina con el número " + numero + " en el álbum");
        }
    }

    private Lamina buscarPorId(Long id) {
        return laminaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La lámina con id " + id + " no existe"));
    }
}
