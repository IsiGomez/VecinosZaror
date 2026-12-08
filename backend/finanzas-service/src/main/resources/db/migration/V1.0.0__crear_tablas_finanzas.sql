CREATE TABLE pago (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    reserva_id          BIGINT       NOT NULL,
    monto               BIGINT       NOT NULL,
    metodo              VARCHAR(20)  NOT NULL,
    fecha_pago          BIGINT       NOT NULL,
    comprobante_archivo VARCHAR(120) NULL,
    comprobante_tipo    VARCHAR(50)  NULL,
    observacion         VARCHAR(500) NULL,
    registrado_por_id   BIGINT       NOT NULL,
    devuelto            BOOLEAN      NOT NULL DEFAULT FALSE,
    fecha_devolucion    BIGINT       NULL,
    PRIMARY KEY (id),
    INDEX idx_pago_reserva (reserva_id),
    INDEX idx_pago_fecha (fecha_pago)
);

CREATE TABLE gasto (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    categoria           VARCHAR(20)  NOT NULL,
    descripcion         VARCHAR(255) NOT NULL,
    monto               BIGINT       NOT NULL,
    fecha_gasto         BIGINT       NOT NULL,
    comprobante_archivo VARCHAR(120) NULL,
    comprobante_tipo    VARCHAR(50)  NULL,
    registrado_por_id   BIGINT       NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_gasto_fecha (fecha_gasto)
);

CREATE TABLE informe_financiero (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    titulo            VARCHAR(150) NOT NULL,
    periodo_inicio    BIGINT       NOT NULL,
    periodo_fin       BIGINT       NOT NULL,
    total_ingresos    BIGINT       NOT NULL,
    total_gastos      BIGINT       NOT NULL,
    saldo             BIGINT       NOT NULL,
    observaciones     VARCHAR(500) NULL,
    generado_por_id   BIGINT       NOT NULL,
    fecha_generacion  BIGINT       NOT NULL,
    publicado         BOOLEAN      NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id)
);
