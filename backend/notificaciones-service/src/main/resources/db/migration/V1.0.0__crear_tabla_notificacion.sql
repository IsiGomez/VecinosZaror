CREATE TABLE notificacion (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    usuario_id     BIGINT       NOT NULL,
    tipo           VARCHAR(30)  NOT NULL,
    titulo         VARCHAR(100) NOT NULL,
    mensaje        VARCHAR(500) NOT NULL,
    reserva_id     BIGINT       NULL,
    leida          BOOLEAN      NOT NULL DEFAULT FALSE,
    fecha_creacion BIGINT       NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_notificacion_usuario_fecha (usuario_id, fecha_creacion),
    INDEX idx_notificacion_usuario_leida (usuario_id, leida)
);
