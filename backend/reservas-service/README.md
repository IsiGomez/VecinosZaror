# reservas-service

Solicitudes de arriendo de recintos. Puerto `8083`, base de datos `db_reservas` (MySQL, migraciones con Flyway).

Se accede **a través del gateway** (`http://localhost:8080`). Confía en los headers `X-User-*` que pone el gateway
después de validar el token, y no debe publicarse directo.

## Endpoints

| Método | Ruta | Quién |
|---|---|---|
| POST | `/api/reservas` | `RESERVA_SOLICITAR` |
| GET | `/api/reservas` | `RESERVA_VER_TODAS` |
| GET | `/api/reservas/mias` | `RESERVA_VER_PROPIAS` |
| GET | `/api/reservas/ocupacion?recintoId=&desde=&hasta=` | `RESERVA_VERIFICAR_DISPONIBILIDAD` |
| GET | `/api/reservas/{id}` | Su dueño (`RESERVA_VER_PROPIAS`) o `RESERVA_VER_TODAS` |
| PUT | `/api/reservas/{id}/confirmar` | `RESERVA_GESTIONAR` |
| PUT | `/api/reservas/{id}/rechazar` | `RESERVA_GESTIONAR` |
| PUT | `/api/reservas/{id}/cancelar` | Su dueño (`RESERVA_CANCELAR_PROPIA`) o `RESERVA_GESTIONAR` |
| GET | `/internal/reservas/{id}`, `/internal/reservas?ids=1&ids=2` | Solo servicio a servicio (finanzas). El gateway no lo expone |

Las fechas van en milisegundos (epoch). `confirmar`, `rechazar` y `cancelar` aceptan un body
opcional de `{ "observacion": "..." }`.

Swagger: `http://localhost:8080/reservas/swagger-ui/index.html`

### Códigos de error al solicitar

| Código | Cuándo |
|---|---|
| 400 | Datos inválidos (por ejemplo, término antes del inicio) |
| 422 | El recinto no existe o está inactivo. O se excede su capacidad |
| 409 | El horario ya está ocupado por una reserva PENDIENTE o CONFIRMADA |
| 503 | recintos-service no respondió |

## Reglas

- El monto de la reserva es la tarifa del recinto al momento de solicitar.
- Solo ocupan el recinto las reservas PENDIENTE y CONFIRMADA.
- Confirmar o rechazar: solo si está PENDIENTE (si no, 409). Cancelar: PENDIENTE o CONFIRMADA.
- Al rechazar o cancelar se devuelven los pagos (finanzas-service). Si finanzas falla, el cambio de estado se
  revierte y responde 503.
- Se avisa al vecino al confirmar, rechazar, o cuando cancela otra persona. Si notificaciones-service falla, la
  operación sigue igual.
- Dos solicitudes simultáneas por el mismo horario: una gana y la otra recibe 409. Dos gestores respondiendo la
  misma reserva a la vez: igual, la segunda recibe 409.
- Una reserva nunca se borra: no existe `DELETE`, solo cambia de estado. Si se borra una a mano en `db_reservas`, sus pagos
  (finanzas-service) y sus avisos (notificaciones-service) quedan sin reserva.

## Llamadas a otros servicios (Feign)

| Servicio | Para qué |
|---|---|
| recintos-service | Validar que el recinto exista, esté activo y la capacidad. Y mostrarlo en el detalle |
| usuarios-service | Mostrar el solicitante (una sola llamada por listado) |
| finanzas-service | Devolver los pagos al rechazar o cancelar (`POST /internal/pagos/devolver`) |
| notificaciones-service | Avisar al vecino (`POST /internal/notificaciones`) |

Si usuarios o recintos no responden al armar un listado, las reservas se entregan igual con `solicitante` o
`recinto` en `null`.

## Variables de entorno

| Variable | Uso |
|---|---|
| `DB_USERNAME`, `DB_PASSWORD` | Credenciales de MySQL (perfil `dev` por defecto: `root` sin clave) |
| `INTEGRACION_FINANZAS` | `true` para devolver los pagos al rechazar o cancelar (finanzas-service ya existe, en el compose va en `true`). Por defecto `false` |
| `INTEGRACION_NOTIFICACIONES` | `true` cuando notificaciones-service ya existe (por defecto `false`: no envía avisos; en el compose va en `true`) |