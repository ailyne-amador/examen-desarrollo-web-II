package com.ipss.examen.model;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "albumes")
@Audited
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Album extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre", nullable = false, length = 150)
    private String nombre;

    @Column(name = "editorial", length = 100)
    private String editorial;

    @Column(name = "total_laminas", nullable = false)
    private Integer totalLaminas;

    @Column(name = "anio_lanzamiento")
    private Integer anioLanzamiento;

    @Column(name = "categoria", length = 80)
    private String categoria;

    @OneToMany(mappedBy = "album", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Lamina> laminas = new ArrayList<>();

    @Builder
    public Album(String nombre, String editorial, Integer totalLaminas, Integer anioLanzamiento, String categoria) {
        this.nombre = nombre;
        this.editorial = editorial;
        this.totalLaminas = totalLaminas;
        this.anioLanzamiento = anioLanzamiento;
        this.categoria = categoria;
    }
}
