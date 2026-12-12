CREATE TABLE recinto (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    nombre             VARCHAR(100) NOT NULL,
    descripcion        VARCHAR(500) NOT NULL DEFAULT '',
    capacidad_personas INT          NOT NULL,
    tarifa_base        BIGINT       NOT NULL,
    activo             BOOLEAN      NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uk_recinto_nombre UNIQUE (nombre)
);
