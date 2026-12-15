# notificaciones-service

Bandeja de avisos de cada usuario, avisos generales y avisos automáticos de otros servicios.
Puerto `8085`, base de datos `db_notificaciones` (MySQL, migraciones con Flyway).

Se accede **a través del gateway** (`http://localhost:8080`). Confía en los headers `X-User-*` que pone el gateway
después de validar el token, y no debe publicarse directo.

## Endpoints

| Método | Ruta | Quién |
|---|---|---|
| GET | `/api/notificaciones` | Autenticado: mis avisos, los más recientes primero (hasta 200) |
| GET | `/api/notificaciones/no-leidas/cantidad` | Autenticado: `{ "total": n }` |
| PUT | `/api/notificaciones/{id}/leida` | Autenticado (404 si el aviso es de otra persona) |
| PUT | `/api/notificaciones/leidas` | Autenticado: marca todos los míos; devuelve `{ "total": n }` cambiados |
| POST | `/api/notificaciones/avisos` | `AVISO_ENVIAR`: aviso general a `TODOS`, `VECINOS` o `DIRECTIVA` |
| POST | `/api/auth/olvido-clave` body `{ "email": "..." }` | **Público** (sin token). El gateway lo enruta a este servicio |
| POST | `/internal/notificaciones` | Solo servicio a servicio (reservas, finanzas). El gateway no lo expone |

Swagger: `http://localhost:8080/notificaciones/swagger-ui/index.html`

## Reglas

- Los tipos de aviso son `RESERVA_CONFIRMADA`, `RESERVA_RECHAZADA`, `RESERVA_CANCELADA`, `PAGO_REGISTRADO`,
  `PAGO_DEVUELTO`, `RECORDATORIO`, `INFORME_PUBLICADO` y `GENERAL`.
- Aviso general: título de hasta 60 caracteres y mensaje de hasta 300. Los grupos son `TODOS` (los 4 roles), `VECINOS`
  y `DIRECTIVA` (Secretaría, Tesorería y Directiva). **No se envía a quien lo manda.** Si no queda nadie, responde 422.
- Cada persona solo ve y marca como leídos sus propios avisos.
- **Olvidé mi clave:** si el correo existe y el usuario está activo, se avisa (tipo `GENERAL`, "Solicitud de nueva
  contraseña") a quienes tienen `USUARIO_GESTIONAR`, menos a la misma persona. La respuesta es **siempre la misma**
  (202), exista o no el correo, para no revelar quién está registrado. Si la misma persona lo pide otra vez dentro de
  10 minutos, no se repite el aviso a esos administradores.
- Los avisos quedan en `db_notificaciones` aunque la reserva o el pago al que se refieren ya no exista en su servicio.

## Llamadas a otros servicios (Feign)

| Servicio | Para qué |
|---|---|
| usuarios-service | Resolver destinatarios por rol o permiso y buscar un usuario por correo (`/internal/usuarios`) |

Las llamadas **hacia** este servicio (reservas y finanzas) son "al mejor esfuerzo": si este servicio cae, esas
operaciones siguen y solo queda un warning en su log.

## Variables de entorno

| Variable | Uso |
|---|---|
| `DB_USERNAME`, `DB_PASSWORD` | Credenciales de MySQL (perfil `dev` por defecto: `root` sin clave) |
| `SPRING_PROFILES_ACTIVE` | `dev` (por defecto) |
