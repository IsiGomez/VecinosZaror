CREATE TABLE reserva (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    usuario_id        BIGINT       NOT NULL,
    recinto_id        BIGINT       NOT NULL,
    fecha_hora_inicio BIGINT       NOT NULL,
    fecha_hora_fin    BIGINT       NOT NULL,
    motivo            VARCHAR(255) NOT NULL,
    numero_asistentes INT          NOT NULL,
    estado            VARCHAR(20)  NOT NULL,
    monto_total       BIGINT       NOT NULL DEFAULT 0,
    gestionada_por_id BIGINT       NULL,
    observacion       VARCHAR(500) NULL,
    fecha_solicitud   BIGINT       NOT NULL,
    version           BIGINT       NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    INDEX idx_reserva_usuario (usuario_id),
    INDEX idx_reserva_recinto_horario (recinto_id, fecha_hora_inicio, fecha_hora_fin)
);
