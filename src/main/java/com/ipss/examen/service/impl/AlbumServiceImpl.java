package com.ipss.examen.service.impl;

import java.util.List;

import com.ipss.examen.dto.request.AlbumRequest;
import com.ipss.examen.dto.response.AlbumResponse;
import com.ipss.examen.exception.RecursoNoEncontradoException;
import com.ipss.examen.mapper.AlbumMapper;
import com.ipss.examen.model.Album;
import com.ipss.examen.repository.AlbumRepository;
import com.ipss.examen.service.AlbumService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AlbumServiceImpl implements AlbumService {

    private final AlbumRepository albumRepository;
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
    public AlbumResponse actualizar(Long id, AlbumRequest request) {
        Album album = buscarPorId(id);
        albumMapper.updateEntity(album, request);
        return albumMapper.toResponse(albumRepository.saveAndFlush(album));
    }

    @Override
    public void eliminar(Long id) {
        albumRepository.delete(buscarPorId(id));
    }

    private Album buscarPorId(Long id) {
        return albumRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El álbum con id " + id + " no existe"));
    }
}
