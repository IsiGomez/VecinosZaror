# recintos-service

Recintos que se pueden arrendar y su tarifa. Puerto `8082`, base de datos `db_recintos` (MySQL, migraciones con Flyway).

Se accede **a través del gateway** (`http://localhost:8080`). Confía en los headers `X-User-*` que pone el gateway
después de validar el token, y no debe publicarse directo.

## Endpoints

| Método | Ruta | Quién |
|---|---|---|
| GET | `/api/recintos` | Autenticado (incluye inactivos) |
| GET | `/api/recintos/{id}` | Autenticado |
| POST | `/api/recintos` | `RECINTO_GESTIONAR` (409 si el nombre ya existe) |
| PUT | `/api/recintos/{id}` | `RECINTO_GESTIONAR` (409 si el nombre ya existe) |

No hay `DELETE`: un recinto se da de baja editándolo con `activo=false`, porque las reservas lo referencian por id
y viven en otra base de datos.

La forma del JSON es la misma que ya consume la app:
`{ id, nombre, descripcion, capacidadPersonas, tarifaBase, activo }`.

Swagger: `http://localhost:8080/recintos/swagger-ui/index.html`

## Variables de entorno

| Variable | Uso |
|---|---|
| `DB_USERNAME`, `DB_PASSWORD` | Credenciales de MySQL (perfil `dev` por defecto: `root` sin clave) |
| `SPRING_PROFILES_ACTIVE` | `dev` (por defecto) |
