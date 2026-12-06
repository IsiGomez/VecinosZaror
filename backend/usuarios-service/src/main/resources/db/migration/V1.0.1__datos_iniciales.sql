INSERT INTO rol (nombre, descripcion) VALUES
    ('VECINO',     'Vecino o vecina: solicita arriendos y consulta información financiera'),
    ('SECRETARIA', 'Secretaría: verifica disponibilidad y gestiona reservas'),
    ('TESORERIA',  'Tesorería: registra pagos y gastos, y prepara informes'),
    ('DIRECTIVA',  'Directiva: hace seguimiento de gastos y recursos, y publica informes');

INSERT INTO permiso (codigo, descripcion, modulo) VALUES
    ('RESERVA_SOLICITAR',              'Solicitar el arriendo de un recinto',               'RESERVAS'),
    ('RESERVA_VER_PROPIAS',            'Ver las reservas propias',                          'RESERVAS'),
    ('RESERVA_CANCELAR_PROPIA',        'Cancelar una reserva propia',                       'RESERVAS'),
    ('RESERVA_VER_TODAS',              'Ver todas las reservas',                            'RESERVAS'),
    ('RESERVA_VERIFICAR_DISPONIBILIDAD','Verificar disponibilidad de fechas y horarios',    'RESERVAS'),
    ('RESERVA_GESTIONAR',              'Confirmar, rechazar o cancelar reservas',           'RESERVAS'),
    ('PAGO_REGISTRAR',                 'Registrar pagos de arriendo',                       'FINANZAS'),
    ('GASTO_REGISTRAR',                'Registrar gastos y consumos básicos',               'FINANZAS'),
    ('FINANZAS_VER_DETALLE',           'Ver el detalle de ingresos y gastos',               'FINANZAS'),
    ('INFORME_GENERAR',                'Generar informes y rendiciones de cuentas',         'INFORMES'),
    ('INFORME_PUBLICAR',               'Publicar informes para los vecinos',                'INFORMES'),
    ('INFORME_VER_PUBLICADOS',         'Ver informes publicados',                           'INFORMES'),
    ('AVISO_ENVIAR',                   'Enviar avisos a los vecinos y a la directiva',      'AVISOS'),
    ('USUARIO_GESTIONAR',              'Administrar usuarios',                              'ADMINISTRACION'),
    ('ROL_PERMISO_GESTIONAR',          'Administrar roles y permisos',                      'ADMINISTRACION'),
    ('RECINTO_GESTIONAR',              'Administrar recintos y tarifas',                    'ADMINISTRACION');

INSERT INTO rol_permiso (rol_id, permiso_id)
SELECT r.id, p.id FROM rol r JOIN permiso p
WHERE r.nombre = 'VECINO' AND p.codigo IN
    ('RESERVA_SOLICITAR', 'RESERVA_VER_PROPIAS', 'RESERVA_CANCELAR_PROPIA', 'INFORME_VER_PUBLICADOS');

INSERT INTO rol_permiso (rol_id, permiso_id)
SELECT r.id, p.id FROM rol r JOIN permiso p
WHERE r.nombre = 'SECRETARIA' AND p.codigo IN
    ('RESERVA_SOLICITAR', 'RESERVA_VER_PROPIAS', 'RESERVA_CANCELAR_PROPIA', 'RESERVA_VER_TODAS',
     'RESERVA_VERIFICAR_DISPONIBILIDAD', 'RESERVA_GESTIONAR', 'INFORME_VER_PUBLICADOS', 'AVISO_ENVIAR');

INSERT INTO rol_permiso (rol_id, permiso_id)
SELECT r.id, p.id FROM rol r JOIN permiso p
WHERE r.nombre = 'TESORERIA' AND p.codigo IN
    ('RESERVA_VER_TODAS', 'PAGO_REGISTRAR', 'GASTO_REGISTRAR', 'FINANZAS_VER_DETALLE',
     'INFORME_GENERAR', 'INFORME_VER_PUBLICADOS');

INSERT INTO rol_permiso (rol_id, permiso_id)
SELECT r.id, p.id FROM rol r JOIN permiso p
WHERE r.nombre = 'DIRECTIVA' AND p.codigo IN
    ('RESERVA_VER_TODAS', 'RESERVA_VERIFICAR_DISPONIBILIDAD', 'RESERVA_GESTIONAR', 'FINANZAS_VER_DETALLE',
     'INFORME_PUBLICAR', 'INFORME_VER_PUBLICADOS', 'AVISO_ENVIAR', 'USUARIO_GESTIONAR',
     'ROL_PERMISO_GESTIONAR', 'RECINTO_GESTIONAR');

-- Usuarios de prueba (clave: demo1234)
INSERT INTO usuario (nombre, apellido, email, telefono, clave_hash, rol_id, activo, fecha_creacion)
SELECT u.nombre, u.apellido, u.email, NULL,
       '$2b$10$Sh/5B.vYglPlIV9rsmD./eh64J2fUX4vIZ5B5p0GirlwNj32JVDcm',
       r.id, TRUE, UNIX_TIMESTAMP() * 1000
FROM (
    SELECT 'Vecina'     AS nombre, 'Demo' AS apellido, 'vecino@zaror.test'     AS email, 'VECINO'     AS rol
    UNION ALL SELECT 'Secretaria', 'Demo', 'secretaria@zaror.test', 'SECRETARIA'
    UNION ALL SELECT 'Tesorero',   'Demo', 'tesoreria@zaror.test',  'TESORERIA'
    UNION ALL SELECT 'Directiva',  'Demo', 'directiva@zaror.test',  'DIRECTIVA'
) u
JOIN rol r ON r.nombre = u.rol;
