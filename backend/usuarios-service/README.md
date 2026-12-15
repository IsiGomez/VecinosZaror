# usuarios-service

Usuarios, roles, permisos y autenticación (JWT) de VecinosZaror. Puerto `8081`, base de datos `db_usuarios`.

Se accede **a través del gateway** (`http://localhost:8080`). Este servicio no debe publicarse directo: confía en los
headers `X-User-Id`, `X-User-Name`, `X-User-Rol` y `X-User-Permisos` que pone el gateway después de validar el token.

## Endpoints

| Método | Ruta | Quién |
|---|---|---|
| POST | `/api/auth/login` | Público |
| GET | `/api/usuarios?rol=&permiso=&soloActivos=` | `USUARIO_GESTIONAR` |
| GET | `/api/usuarios/ids?rol=&permiso=` | Autenticado (solo ids de activos) |
| GET | `/api/usuarios/{id}` | El propio usuario o `USUARIO_GESTIONAR` |
| GET | `/api/usuarios/{id}/resumen` | Autenticado |
| GET | `/api/usuarios/resumenes?ids=1&ids=2` | Autenticado (varios resúmenes en una consulta) |
| POST | `/api/usuarios` | `USUARIO_GESTIONAR` |
| PUT | `/api/usuarios/{id}` | `USUARIO_GESTIONAR` |
| PUT | `/api/usuarios/{id}/perfil` | Solo el propio usuario |
| PUT | `/api/usuarios/{id}/clave` | Solo el propio usuario |
| GET | `/api/roles`, `/api/roles/{id}`, `/api/permisos` | Autenticado |
| PUT / DELETE | `/api/roles/{rolId}/permisos/{permisoId}` | `ROL_PERMISO_GESTIONAR` |
| GET | `/internal/usuarios/ids`, `/internal/usuarios/{id}/resumen`, `/internal/usuarios/por-email?email=` | Solo servicio a servicio (finanzas, notificaciones). El gateway no lo expone |

Swagger: `http://localhost:8080/usuarios/swagger-ui/index.html`

## Probar
POST http://localhost:8080/api/auth/login
```json
{
  "email":"directiva@zaror.test",
  "clave":"demo1234"
}
```

Usuarios de demostración (clave `demo1234`): `vecino@`, `secretaria@`, `tesoreria@` y `directiva@zaror.test`.

## Variables de entorno

| Variable | Uso |
|---|---|
| `JWT_SECRET` | Base64 de al menos 32 bytes. Debe ser el mismo que usa el gateway. En el compose se toma de `backend/.env` |
| `DB_USERNAME`, `DB_PASSWORD` | Credenciales de MySQL (perfil `dev` por defecto: `root` sin clave) |
| `SPRING_PROFILES_ACTIVE` | `dev` (por defecto)|
