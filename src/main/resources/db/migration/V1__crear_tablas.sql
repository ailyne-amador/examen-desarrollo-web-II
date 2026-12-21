CREATE TABLE revisiones (
    rev BIGINT NOT NULL AUTO_INCREMENT,
    revtstmp BIGINT NOT NULL,
    PRIMARY KEY (rev)
) ENGINE=InnoDB;

CREATE TABLE albumes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(150) NOT NULL,
    editorial VARCHAR(100),
    total_laminas INT NOT NULL,
    anio_lanzamiento INT,
    categoria VARCHAR(80),
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

CREATE TABLE laminas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    album_id BIGINT NOT NULL,
    numero VARCHAR(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
    nombre VARCHAR(150) NOT NULL,
    rareza VARCHAR(50),
    obtenida BIT(1) NOT NULL DEFAULT b'0',
    cantidad_repetidas INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_laminas_album_numero UNIQUE (album_id, numero),
    CONSTRAINT fk_laminas_album FOREIGN KEY (album_id) REFERENCES albumes (id)
) ENGINE=InnoDB;

CREATE TABLE albumes_aud (
    id BIGINT NOT NULL,
    rev BIGINT NOT NULL,
    revtype TINYINT NOT NULL,
    nombre VARCHAR(150),
    editorial VARCHAR(100),
    total_laminas INT,
    anio_lanzamiento INT,
    categoria VARCHAR(80),
    created_at TIMESTAMP(6),
    updated_at TIMESTAMP(6),
    PRIMARY KEY (id, rev),
    CONSTRAINT fk_albumes_aud_rev FOREIGN KEY (rev) REFERENCES revisiones (rev)
) ENGINE=InnoDB;

CREATE TABLE laminas_aud (
    id BIGINT NOT NULL,
    rev BIGINT NOT NULL,
    revtype TINYINT NOT NULL,
    album_id BIGINT,
    numero VARCHAR(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci,
    nombre VARCHAR(150),
    rareza VARCHAR(50),
    obtenida BIT(1),
    cantidad_repetidas INT,
    created_at TIMESTAMP(6),
    updated_at TIMESTAMP(6),
    PRIMARY KEY (id, rev),
    CONSTRAINT fk_laminas_aud_rev FOREIGN KEY (rev) REFERENCES revisiones (rev)
) ENGINE=InnoDB;
