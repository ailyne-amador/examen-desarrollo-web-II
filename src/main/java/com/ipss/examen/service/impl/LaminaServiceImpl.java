package com.ipss.examen.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.ipss.examen.dto.request.LaminaColeccionRequest;
import com.ipss.examen.dto.request.LaminaRequest;
import com.ipss.examen.dto.request.LoteLaminasRequest;
import com.ipss.examen.dto.response.LaminaResponse;
import com.ipss.examen.dto.response.LaminasRepetidasResponse;
import com.ipss.examen.exception.RecursoNoEncontradoException;
import com.ipss.examen.exception.ReglaNegocioException;
import com.ipss.examen.mapper.LaminaMapper;
import com.ipss.examen.model.Album;
import com.ipss.examen.model.Lamina;
import com.ipss.examen.repository.AlbumRepository;
import com.ipss.examen.repository.LaminaRepository;
import com.ipss.examen.repository.LaminaImagenRepository;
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
    private final LaminaImagenRepository laminaImagenRepository;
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
        return laminaMapper.toResponse(lamina, false);
    }

    @Override
    public List<LaminaResponse> crearLote(Long albumId, LoteLaminasRequest request) {
        Album album = albumRepository.findByIdForUpdate(albumId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El álbum con id " + albumId + " no existe"));
        if (laminaRepository.countByAlbum_Id(albumId) + request.laminas().size() > album.getTotalLaminas()) {
            throw new ReglaNegocioException("El álbum ya no tiene espacio para todas las láminas del lote");
        }

        Set<String> numeros = new HashSet<>(request.laminas().size());
        for (LaminaRequest lamina : request.laminas()) {
            if (!numeros.add(lamina.numero().toLowerCase(Locale.ROOT))) {
                throw new ReglaNegocioException("El lote contiene números de lámina duplicados");
            }
        }
        if (!laminaRepository.findExistingNumbers(albumId, numeros).isEmpty()) {
            throw new ReglaNegocioException("Una o más láminas del lote ya existen en el álbum");
        }

        List<Lamina> nuevas = request.laminas().stream()
                .map(lamina -> laminaMapper.toEntity(album, lamina))
                .toList();
        return laminaRepository.saveAllAndFlush(nuevas).stream()
                .map(lamina -> laminaMapper.toResponse(lamina, false))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LaminaResponse> listarPorAlbum(Long albumId) {
        validarAlbumExiste(albumId);
        return mapearRespuestas(albumId, laminaRepository.findAllByAlbum_Id(albumId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<LaminaResponse> listarFaltantes(Long albumId) {
        validarAlbumExiste(albumId);
        return mapearRespuestas(albumId, laminaRepository.findAllByAlbum_IdAndObtenidaFalse(albumId));
    }

    @Override
    @Transactional(readOnly = true)
    public LaminasRepetidasResponse listarRepetidas(Long albumId) {
        validarAlbumExiste(albumId);
        List<Lamina> repetidas = laminaRepository.findAllByAlbum_IdAndCantidadRepetidasGreaterThan(albumId, 0);
        long totalRepetidas = repetidas.stream().mapToLong(Lamina::getCantidadRepetidas).sum();
        return new LaminasRepetidasResponse(mapearRespuestas(albumId, repetidas), totalRepetidas);
    }

    @Override
    @Transactional(readOnly = true)
    public LaminaResponse obtenerPorId(Long id) {
        Lamina lamina = buscarPorId(id);
        return laminaMapper.toResponse(lamina, laminaImagenRepository.existsByLamina_Id(id));
    }

    @Override
    public LaminaResponse actualizar(Long id, LaminaRequest request) {
        Lamina lamina = buscarPorId(id);
        validarNumeroDisponible(lamina.getAlbum().getId(), request.numero(), id);
        laminaMapper.updateEntity(lamina, request);
        return laminaMapper.toResponse(
                laminaRepository.saveAndFlush(lamina), laminaImagenRepository.existsByLamina_Id(id));
    }

    @Override
    public LaminaResponse actualizarColeccion(Long id, LaminaColeccionRequest request) {
        Lamina lamina = buscarPorId(id);
        laminaMapper.updateColeccion(lamina, request);
        return laminaMapper.toResponse(
                laminaRepository.saveAndFlush(lamina), laminaImagenRepository.existsByLamina_Id(id));
    }

    @Override
    public void eliminar(Long id) {
        Lamina lamina = buscarPorId(id);
        laminaImagenRepository.findByLamina_Id(id).ifPresent(imagen -> {
            laminaImagenRepository.delete(imagen);
            laminaImagenRepository.flush();
        });
        laminaRepository.delete(lamina);
    }

    private void validarAlbumExiste(Long albumId) {
        if (!albumRepository.existsById(albumId)) {
            throw new RecursoNoEncontradoException("El álbum con id " + albumId + " no existe");
        }
    }

    private List<LaminaResponse> mapearRespuestas(Long albumId, List<Lamina> laminas) {
        Set<Long> conImagen = new HashSet<>(
                laminaImagenRepository.findLaminaIdsWithImagesByAlbumId(albumId));
        return laminas.stream()
                .map(lamina -> laminaMapper.toResponse(lamina, conImagen.contains(lamina.getId())))
                .toList();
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
