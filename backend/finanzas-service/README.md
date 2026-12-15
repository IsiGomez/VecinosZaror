# finanzas-service

Pagos de arriendo, gastos de la Junta e informes de cuentas. Puerto `8084`, base de datos `db_finanzas`
(MySQL, migraciones con Flyway).

Se accede **a través del gateway** (`http://localhost:8080`). Confía en los headers `X-User-*` que pone el gateway
después de validar el token, y no debe publicarse directo.

## Endpoints

| Método | Ruta | Quién |
|---|---|---|
| POST | `/api/pagos` | `PAGO_REGISTRAR` |
| GET | `/api/pagos` | `FINANZAS_VER_DETALLE` |
| GET | `/api/pagos/total` | `FINANZAS_VER_DETALLE` |
| GET | `/api/pagos/reserva/{reservaId}` | Dueño de la reserva o personal |
| GET | `/api/pagos/reserva/{reservaId}/resumen` | Dueño de la reserva o personal |
| GET | `/api/pagos/resumenes?reservaIds=1&reservaIds=2` | Dueño o personal (omite las que no puede ver) |
| PUT | `/api/pagos/{id}/comprobante` (multipart, campo `archivo`) | `PAGO_REGISTRAR` |
| GET | `/api/pagos/{id}/comprobante` | `FINANZAS_VER_DETALLE` |
| POST | `/api/gastos` | `GASTO_REGISTRAR` |
| GET | `/api/gastos`, `/api/gastos/total` | `FINANZAS_VER_DETALLE` |
| PUT / GET | `/api/gastos/{id}/comprobante` | `GASTO_REGISTRAR` / `FINANZAS_VER_DETALLE` |
| POST | `/api/informes` | `INFORME_GENERAR` |
| GET | `/api/informes`, `/api/informes/{id}` | Quien genera o publica ve todos; los demás, solo publicados (`INFORME_VER_PUBLICADOS`) |
| PUT | `/api/informes/{id}/publicacion` body `{"publicado": true}` | `INFORME_PUBLICAR` |
| POST | `/internal/pagos/devolver` | Solo servicio a servicio (reservas). El gateway no lo expone |

"Personal" = quien tiene `RESERVA_VER_TODAS`, `FINANZAS_VER_DETALLE` o `PAGO_REGISTRAR`.
Swagger: `http://localhost:8080/finanzas/swagger-ui/index.html`


## Reglas (las mismas de la app)

- Solo se registran pagos sobre reservas PENDIENTE o CONFIRMADA (si no, 422). El monto debe ser mayor a 0 y no puede
  superar lo que falta por pagar (422). La fecha del pago la pone el servidor.
- Un pago nunca se borra: al rechazar o cancelar la reserva queda **devuelto** (con su fecha) y deja de contar en
  los ingresos. La devolución es idempotente.
- Si una reserva se borra a mano en `db_reservas` en vez de cancelarla, sus pagos siguen vigentes y cuentan como ingresos.
  Lo correcto es cancelar o rechazar la reserva: así este servicio los devuelve.
- Estado de pago de una reserva:
  - `NO_APLICA`: la reserva está rechazada o cancelada.
  - `SIN_COSTO`: la reserva cuesta $0.
  - `PAGADO`: lo pagado (sin contar devueltos) alcanza el monto.
  - `ABONADO`: se pagó algo, pero no todo.
  - `PENDIENTE`: no se ha pagado nada.
- Informe: ingresos = pagos vigentes del período; gastos = gastos del período; saldo = ingresos − gastos. Se crea como
  borrador; solo `INFORME_PUBLICAR` lo publica. Un vecino no ve los borradores.

## Avisos

| Cuándo | A quién | Tipo |
|---|---|---|
| Se registra un pago | Al vecino dueño de la reserva | `PAGO_REGISTRADO` |
| Se devuelven los pagos de una reserva | Al vecino, y por separado a Tesorería (`PAGO_REGISTRAR`) | `PAGO_DEVUELTO` |

Si notificaciones-service falla, la operación sigue igual (solo queda un warning en el log).

## Comprobantes (fotos y PDF)

La app ya no guarda una ruta local del celular: sube el archivo al servidor y se guarda en la carpeta
`COMPROBANTES_DIR` (en Docker, el volumen `comprobantes-data`). Se aceptan JPG, PNG, WEBP y PDF de hasta 5 MB; el
nombre lo genera el servidor y se revisa que el contenido coincida con el formato. Flujo desde la app:
crear el pago o gasto (`POST`) y luego subir el archivo (`PUT .../comprobante`).

## Llamadas a otros servicios (Feign)

| Servicio | Para qué |
|---|---|
| reservas-service | Ver monto y estado de la reserva (`/internal/reservas`) |
| usuarios-service | Ids de Tesorería y nombre del vecino para los avisos (`/internal/usuarios`) |
| notificaciones-service | Enviar los avisos (`POST /internal/notificaciones`) |

## Variables de entorno

| Variable | Uso |
|---|---|
| `DB_USERNAME`, `DB_PASSWORD` | Credenciales de MySQL (perfil `dev` por defecto: `root` sin clave) |
| `COMPROBANTES_DIR` | Carpeta de los comprobantes (por defecto `./comprobantes`) |
| `INTEGRACION_NOTIFICACIONES` | `true` cuando notificaciones-service ya existe (por defecto `false`: no envía avisos; en el compose va en `true`) |