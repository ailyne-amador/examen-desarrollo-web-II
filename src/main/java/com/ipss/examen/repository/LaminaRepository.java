package com.ipss.examen.repository;

import java.util.List;
import java.util.Set;

import com.ipss.examen.model.Lamina;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LaminaRepository extends JpaRepository<Lamina, Long> {

    List<Lamina> findAllByAlbum_Id(Long albumId);

    long countByAlbum_Id(Long albumId);

    boolean existsByAlbum_IdAndNumeroIgnoreCase(Long albumId, String numero);

    boolean existsByAlbum_IdAndNumeroIgnoreCaseAndIdNot(Long albumId, String numero, Long id);

    @Query("select lower(l.numero) from Lamina l where l.album.id = :albumId and lower(l.numero) in :numeros")
    Set<String> findExistingNumbers(@Param("albumId") Long albumId, @Param("numeros") Set<String> numeros);
}
