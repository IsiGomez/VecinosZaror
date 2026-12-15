# VecinosZaror

Aplicación Android para gestionar los arriendos de las dependencias comunitarias de la **Junta de Vecinos Población Zaror** (Los Jazmines 425, Cerrillos) y dar transparencia a sus ingresos y gastos.
Proyecto académico de la asignatura **DSY1105 Desarrollo de Aplicaciones Móviles**. Todos los datos, montos y usuarios son **ficticios**.

### Equipo: Isidora Gómez Jeldres

---

## Qué puede hacer cada perfil

| Perfil | Qué hace en la app |
| --- | --- |
| **Vecino/a** | Solicitar el arriendo de un recinto, también puede cancelar sus reservas y consultar los informes financieros publicados |
| **Secretaría** | Verificar la disponibilidad, confirma, rechaza o cancela reservas, y envía avisos |
| **Tesorería** | Registrar pagos y gastos (con comprobante opcional), ve el detalle financiero y genera informes |
| **Directiva** | Dar seguimiento a reservas y finanzas, publica los informes, envía avisos y administra usuarios, recintos y roles junto a sus permisos |

### Funcionalidades

- **Reservas:** solicitud con recinto, fecha, hora, número de asistentes y motivo. El sistema impide dos reservas en el mismo recinto y horario. Incluye vista de disponibilidad por recinto y detalle de cada reserva.
- **Finanzas:** ingresos (pagos de arriendo), gastos por categoría (luz, agua, gas, internet, aseo, mantención, otro), saldo y filtros por recinto y categoría.
- **Comprobantes:** se adjuntan con la cámara del teléfono o desde la galería. El comprobante es opcional.
- **Informes:** tesorería genera el informe de un período y la directiva lo publica para que los vecinos lo vean, si no, queda como borrador.
- **Avisos:** bandeja con avisos leídos y no leídos. Las reservas confirmadas, rechazadas o canceladas y los pagos generan avisos automáticos, y secretaría y directiva pueden enviar avisos a todos, solo a los vecinos o solo a la directiva.
- **Administración:** creación, edición y desactivación de usuarios, asignación de permisos a cada rol y gestión de recintos y tarifas.
- **Cuenta:** inicio de sesión, "olvidé mi clave" (se avisa a quienes administran usuarios), perfil, edición de datos personales y cambio de clave.
- **Diseño adaptable:** el login y la navegación cambian según el tamaño de pantalla (compacto, mediano y expandido).

### Permisos por rol

Los permisos se guardan en el backend (`usuarios-service`) y se asignan a cada rol, por lo que se pueden cambiar desde la app. Los permisos iniciales por rol son:

| Permiso | Vecino | Secretaría | Tesorería | Directiva |
| --- | :---: | :---: | :---: | :---: |
| Solicitar reserva | ✓ | ✓ | | |
| Ver y cancelar reservas propias | ✓ | ✓ | | |
| Ver todas las reservas | | ✓ | ✓ | ✓ |
| Verificar disponibilidad | | ✓ | | ✓ |
| Gestionar reservas (confirmar, rechazar, cancelar) | | ✓ | | ✓ |
| Registrar pagos y gastos | | | ✓ | |
| Ver detalle financiero | | | ✓ | ✓ |
| Generar informes | | | ✓ | |
| Publicar informes | | | | ✓ |
| Ver informes publicados | ✓ | ✓ | ✓ | ✓ |
| Enviar avisos | | ✓ | | ✓ |
| Gestionar usuarios, roles y recintos | | | | ✓ |

## Tecnologías

| Área | Herramienta |
| --- | --- |
| Lenguaje | Kotlin 2.2 |
| Interfaz | Jetpack Compose y Material Design 3 |
| Arquitectura | MVVM con flujo de datos unidireccional |
| Persistencia | Room (SQLite), con KSP |
| Asincronía | Corrutinas y Flow |
| Navegación | Navigation Compose |
| Imágenes | Coil |
| Android | `minSdk` 24 · `targetSdk` 37 |
| Red | Retrofit, OkHttp y Gson |
| Backend | Microservicios Spring Boot 4.0 (Java 25) en `backend/`: API Gateway, Eureka, usuarios, recintos, reservas, finanzas y notificaciones. JWT, MySQL 8 con Flyway, OpenFeign y Docker Compose |
| Pruebas | Kotest, MockK, JUnit 5 y Compose UI Test |

## Arquitectura

Cada capa hace una sola cosa, y los datos pasan de una a otra en este orden: pantalla, ViewModel, repositorio, DAO y base de datos.

El backend es la fuente de verdad. La app lo consulta con Retrofit a través del repositorio y Room guarda una copia local (caché) de parte de los datos, como los recintos y las reservas.

```
app/src/main/java/com/example/vecinoszaror/
├── model/            Tablas de Room, enums, permisos y sesión
│   └── uistate/      Estado de cada pantalla y sus errores de validación
├── database/         AppDatabase, DatabaseInitial (datos de prueba)
│   └── dao/          Consultas SQL (un DAO por tabla)
├── remote/           Interfaces Retrofit, DTOs, token de sesión y RetrofitInstance
├── repository/       Reglas sobre los datos: combinan Room y el backend
├── viewmodel/        Estado de pantalla, validaciones y acciones
├── ui/
│   ├── screens/      Pantallas: login, reservas, finanzas, informes, avisos, gestión, perfil
│   ├── components/   Piezas reutilizables de Compose
│   └── utils/        Formatos y tamaños de pantalla
├── navigation/       Rutas y cambio entre pantallas
├── style/            Colores, tema y tipografía
└── util/             Fechas y archivos de comprobantes
```

Decisiones de diseño:

- Las validaciones viven en el ViewModel y se muestran todas a la vez.
- El inicio de sesión se valida en `usuarios-service`, que entrega un token JWT con el rol y los permisos. La app lo envía en cada llamada (`AutenticacionInterceptor`).
- Las claves nunca se guardan en texto: se almacena su hash SHA-256 y se compara contra la base de datos.
- El formulario se limpia al entrar a una pantalla y no al salir, para evitar destellos.
- Los eventos de una sola vez (por ejemplo "ya se guardó, vuelve") viajan por `Channel` y no por el estado.
- Las referencias que importan para el historial usan `RESTRICT` al borrar, para no perder reservas ni pagos por accidente.

## Modelo de datos

La base local (Room) tiene 10 tablas y 12 relaciones. Además, el backend tiene una base MySQL por servicio (`db_usuarios`, `db_recintos`, `db_reservas`, `db_finanzas` y `db_notificaciones`), con migraciones Flyway.

![Modelo relacional de VecinosZaror](docs/db_vecinos_zaror.svg)

| Tabla | Contenido |
| --- | --- |
| `rol`, `permiso`, `rol_permiso` | Perfiles, acciones permitidas y qué permisos tiene cada rol |
| `usuario` | Personas con acceso a la app; la clave se guarda como hash |
| `recinto` | Dependencias arrendables, con capacidad y tarifa base |
| `reserva` | Solicitudes de arriendo y su estado (pendiente, confirmada, rechazada, cancelada o finalizada) |
| `pago` | Pagos de cada reserva, con método y comprobante opcional |
| `gasto` | Gastos de la junta por categoría |
| `informe_financiero` | Informes de un período, con ingresos, gastos y saldo del momento en que se generaron |
| `notificacion` | Avisos para cada usuario |

### Usuarios de prueba

Todos usan la clave `demo1234`. Son datos ficticios y existen tanto en el backend (`usuarios-service`) como en la base local de la app.

| Perfil | Correo |
| --- | --- |
| Vecino/a | `vecino@zaror.test` |
| Secretaría | `secretaria@zaror.test` |
| Tesorería | `tesoreria@zaror.test` |
| Directiva | `directiva@zaror.test` |

Recintos de ejemplo: Salón Multiuso (80 personas), Sala de Reuniones (20) y Patio Techado (50). Los montos son ficticios.


## Prototipo (MVP Inicial)
![Prototipo (MVP Inicial)](docs/MVP_VecinosZaror.svg)

## Integración con servicios externos

- **API externa:** cotizaciones del dólar y el euro desde `cl.dolarapi.com`, en la pantalla de Finanzas.
- **Backend propio:** la app consume los microservicios de `backend/` a través del API Gateway con Retrofit (`remote/`). Inicia sesión con un token JWT y guarda en Room una copia local de parte de los datos (por ejemplo recintos y reservas).

Detalle de la arquitectura, los endpoints, las pruebas y la generación del APK en [docs/DOCUMENTACION_TECNICA.md](docs/DOCUMENTACION_TECNICA.md).

## Backend (microservicios)

El backend está en `backend/`. Todas las llamadas de la app entran por el **API Gateway** (puerto 8080), que valida el token y enruta al servicio que corresponde. Los servicios se registran en **Eureka** y cada uno tiene su propia base de datos en MySQL.

| Servicio | Puerto | Base de datos | Qué hace | Detalle |
| --- | :---: | --- | --- | --- |
| `api-gateway` | 8080 | — | Punto de entrada: valida el JWT y enruta | — |
| `eureka-server` | 8761 | — | Registro y descubrimiento de servicios | — |
| `usuarios-service` | 8081 | `db_usuarios` | Usuarios, roles, permisos y login (JWT) | [README](backend/usuarios-service/README.md) |
| `recintos-service` | 8082 | `db_recintos` | Recintos y tarifas | [README](backend/recintos-service/README.md) |
| `reservas-service` | 8083 | `db_reservas` | Solicitudes de arriendo | [README](backend/reservas-service/README.md) |
| `finanzas-service` | 8084 | `db_finanzas` | Pagos, gastos, informes y comprobantes | [README](backend/finanzas-service/README.md) |
| `notificaciones-service` | 8085 | `db_notificaciones` | Avisos de cada usuario | [README](backend/notificaciones-service/README.md) |
| `mysql` | 3306 | — | Servidor de base de datos (MySQL 8) | — |

### Cómo ejecutar el backend

Requisitos: Docker Desktop (o Docker con Compose). No hace falta instalar Java ni Maven: cada imagen compila su servicio dentro de Docker.

1. Crea el archivo `backend/.env`. Está en `.gitignore`, así que no se sube al repositorio:

   ```bash
   MYSQL_ROOT_PASSWORD=una_clave
   JWT_SECRET=un_base64_de_al_menos_32_bytes
   ```

   Para generar el `JWT_SECRET`:

   ```bash
   # Git Bash, Linux o macOS
   openssl rand -base64 32

   # PowerShell
   $b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
   ```

2. Levanta todo:

   ```bash
   cd backend
   docker compose up --build
   ```

3. Comprueba que responde:
   - Swagger de cada servicio, por el gateway: `http://localhost:8080/usuarios/swagger-ui/index.html` (también `/recintos`, `/reservas`, `/finanzas` y `/notificaciones`).
   - Eureka: `http://localhost:8761`.
   - Login de prueba: `POST http://localhost:8080/api/auth/login` con `directiva@zaror.test` y `demo1234`.

Si un servicio se reinicia en bucle con `Invalid or corrupt jarfile app.jar`, reconstruye las imágenes sin caché:

```bash
docker compose down
docker compose build --no-cache
docker compose up -d
```

La app apunta a la IP del PC dentro de la red (constante `URL_BACKEND` en `RetrofitInstance.kt` y `network_security_config.xml`), con el puerto 8080 del gateway. Si cambia la IP, hay que actualizarla en ambos archivos y volver a compilar.

### Reiniciar los datos

Para empezar desde cero se borran los dos lados, **primero el backend y después la app**. Si se hace al revés, la app vuelve a copiar los datos antiguos del servidor.

1. Backend: `docker compose down -v` y luego `docker compose up -d`. Esto borra **todas** las bases, los comprobantes y los usuarios o recintos que se hayan creado; Flyway vuelve a cargar los datos de ejemplo.
2. App: en el celular o emulador, *Ajustes → Apps → VecinosZaror → Almacenamiento → Borrar datos* (o desinstalarla y volver a instalarla).

## Pruebas y entrega

```bash
./gradlew testDebugUnitTest            # pruebas de lógica (Kotest + MockK)
./gradlew connectedDebugAndroidTest    # pruebas de interfaz (Compose UI Test, requiere dispositivo)
./gradlew assembleRelease              # APK firmado (requiere keystore.properties)
```

Estructura del `keystore.properties`
```bash
storeFile=...
storePassword=....
keyAlias=...
keyPassword=...
```