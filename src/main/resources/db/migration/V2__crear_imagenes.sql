CREATE TABLE lamina_imagenes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    lamina_id BIGINT NOT NULL,
    nombre_archivo VARCHAR(255) NOT NULL,
    content_type VARCHAR(50) NOT NULL,
    tamano_bytes BIGINT NOT NULL,
    datos MEDIUMBLOB NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_lamina_imagenes_lamina UNIQUE (lamina_id),
    CONSTRAINT fk_lamina_imagenes_lamina FOREIGN KEY (lamina_id) REFERENCES laminas (id)
) ENGINE=InnoDB;

CREATE TABLE lamina_imagenes_aud (
    id BIGINT NOT NULL,
    rev BIGINT NOT NULL,
    revtype TINYINT NOT NULL,
    lamina_id BIGINT,
    nombre_archivo VARCHAR(255),
    content_type VARCHAR(50),
    tamano_bytes BIGINT,
    created_at TIMESTAMP(6),
    updated_at TIMESTAMP(6),
    PRIMARY KEY (id, rev),
    CONSTRAINT fk_lamina_imagenes_aud_rev FOREIGN KEY (rev) REFERENCES revisiones (rev)
) ENGINE=InnoDB;
