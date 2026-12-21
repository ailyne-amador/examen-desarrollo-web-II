package com.ipss.examen.repository;

import java.util.List;

import com.ipss.examen.model.Lamina;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LaminaRepository extends JpaRepository<Lamina, Long> {

    List<Lamina> findAllByAlbum_Id(Long albumId);

    long countByAlbum_Id(Long albumId);

    boolean existsByAlbum_IdAndNumeroIgnoreCase(Long albumId, String numero);

    boolean existsByAlbum_IdAndNumeroIgnoreCaseAndIdNot(Long albumId, String numero, Long id);
}
