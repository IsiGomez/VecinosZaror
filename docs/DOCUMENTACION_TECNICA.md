# Documentación técnica — VecinosZaror

Documento técnico de la app **VecinosZaror** (asignatura **DSY1105 Desarrollo de Aplicaciones Móviles**, EA2 y EA3). Complementa el [README](../README.md), que describe los perfiles, las funcionalidades, los permisos y el modelo de datos. Aquí se documenta lo que se agregó para la integración con servicios externos, las pruebas y la entrega del APK.

**Equipo:** Isidora Gómez Jeldres

---

## 1. Resumen

VecinosZaror es una app Android (Kotlin, Jetpack Compose y Material 3) para gestionar los arriendos de las dependencias de una junta de vecinos. En esta etapa se integraron:

- el consumo de una **API externa** (cotizaciones del dólar y el euro),
- un **microservicio REST en Spring Boot** que gestiona los recintos,
- **pruebas unitarias y de interfaz**,
- la generación de un **APK firmado digitalmente**.

### Requisitos del proyecto y dónde se cumplen

| Requisito | Implementación |
| --- | --- |
| Diseño visual funcional con Material 3 | Tema y componentes Material 3; login y navegación adaptables a las pantallas compactas, medianas y expandidas (`ui/`, `style/`) |
| Formularios validados | Validaciones en los ViewModels (login, solicitud de reserva, pagos, gastos, usuarios, recintos, cambio de clave) |
| Navegación fluida | Navigation Compose, rutas en `navigation/` |
| Gestión de estado | `StateFlow` y un `UiState` por pantalla en cada ViewModel |
| Almacenamiento local | Room (SQLite): 10 tablas y 12 relaciones |
| Consumo de APIs externas | Retrofit contra `cl.dolarapi.com` (sección 4) |
| Conexión con microservicios Spring Boot | Retrofit contra `recintos-service` (secciones 5 y 6) |
| Pruebas unitarias | Kotest, MockK, JUnit 5 y Compose UI Test (sección 8) |
| Generación de APK firmado | Firma con keystore propio y `assembleRelease` (sección 9) |
| Documentación técnica | Este documento y el README |

---

## 2. Arquitectura general

La app sigue **MVVM con flujo de datos unidireccional**: pantalla → ViewModel → repositorio → fuente de datos (Room o red).

```mermaid
flowchart LR
    subgraph App["App Android (Kotlin + Compose)"]
        UI[Pantallas Compose] --> VM[ViewModels]
        VM --> REPO[Repositorios]
        REPO --> ROOM[(Room / SQLite)]
        REPO --> RET[Retrofit + OkHttp]
    end
    RET -->|HTTP REST /api/recintos| MS[recintos-service<br/>Spring Boot + H2]
    RET -->|HTTPS GET v1/cotizaciones| API[cl.dolarapi.com]
```

Estructura de paquetes de la app (`app/src/main/java/com/example/vecinoszaror/`):

| Paquete | Responsabilidad |
| --- | --- |
| `model/` | Entidades de Room, enums, permisos, sesión y `uistate/` (estado de cada pantalla) |
| `database/` | `AppDatabase`, datos iniciales y un DAO por tabla |
| `remote/` | Interfaces Retrofit, DTOs y `RetrofitInstance` |
| `repository/` | Reglas sobre los datos; combinan Room y red |
| `viewmodel/` | Estado de pantalla, validaciones y acciones |
| `ui/` | Pantallas y componentes de Compose |
| `navigation/` | Rutas y cambio entre pantallas |

---

## 3. Gestión de estado y almacenamiento local

- Cada ViewModel expone un `StateFlow<UiState>` inmutable que la pantalla observa con `collectAsStateWithLifecycle()`.
- Los eventos de una sola vez (por ejemplo, "se guardó, vuelve") viajan por `Channel` y no por el estado.
- Room guarda usuarios, roles y permisos, recintos, reservas, pagos, gastos, informes y avisos. Las claves se almacenan como hash SHA-256.
- Las relaciones que importan para el historial usan `RESTRICT` al borrar, de modo que no se pierden reservas ni pagos por accidente.

---

## 4. Consumo de API externa

Se consume **`https://cl.dolarapi.com/`** para mostrar el valor de venta del dólar y del euro en la pantalla de Finanzas.

| Elemento | Detalle |
| --- | --- |
| Endpoint | `GET v1/cotizaciones` |
| Interfaz | `IndicadoresApi.obtenerCotizaciones()` |
| DTO | `CotizacionDto` (`moneda`, `nombre`, `compra`, `venta`) |
| Repositorio | `IndicadoresRepository.obtener()` devuelve un `Result` para que los errores de red no rompan la app |
| ViewModel | `IndicadoresViewModel` con `IndicadoresUiState` (cargando, datos o error) |
| Interfaz | `TarjetaIndicadores`: valor de USD y EUR, indicador de carga y botón "Reintentar" ante errores |

Decisiones:

- La API devuelve varias monedas; solo se muestran las definidas en `MONEDAS_MOSTRADAS` (USD y EUR).
- Se eligió `cl.dolarapi.com` y no `mindicador.cl`, que durante las pruebas respondió con errores 500, 502 y tiempos de espera agotados.
- Los datos se cargan al crear el ViewModel y viven solo en memoria. Sin internet, la tarjeta muestra el error con la opción de reintentar.

### Configuración de Retrofit (`RetrofitInstance`)

- Conversor **Gson**.
- Cliente **OkHttp** con tiempos de conexión y lectura de 15 segundos e interceptor de logging en nivel `BASIC`.
- Una instancia perezosa (`by lazy`) por servicio: `indicadoresApi` y `recintosApi`.
- Permiso `INTERNET` declarado en el manifiesto.

---

## 5. Microservicio `recintos-service`

Proyecto independiente, ubicado en `recintos-service/` en el mismo repositorio.

| Aspecto | Detalle |
| --- | --- |
| Tecnologias | Java 25, Spring Boot 4.x, Spring Web, Spring Data JPA, Validation, Lombok |
| Base de datos | H2 en modo archivo (`./data/recintos`), persiste entre reinicios |
| Capas | `controller` → `service` → `repository` → `model` |
| Puerto | 8080 |

### Endpoints

Base: `/api/recintos`

| Método | Ruta | Descripción | Respuestas |
| --- | --- | --- | --- |
| GET | `/api/recintos` | Lista los recintos, ordenados por nombre | 200 |
| GET | `/api/recintos/{id}` | Obtiene un recinto | 200, 404 |
| POST | `/api/recintos` | Crea un recinto | 201, 400 (validación), 409 (nombre repetido) |
| PUT | `/api/recintos/{id}` | Actualiza un recinto | 200, 400, 404, 409 |
| DELETE | `/api/recintos/{id}` | Elimina un recinto | 204, 404 |

### Modelo (JSON)

```json
{
  "id": 1,
  "nombre": "Salón Multiuso",
  "descripcion": "Salón principal para eventos y celebraciones",
  "capacidadPersonas": 80,
  "tarifaBase": 45000,
  "activo": true
}
```

### Validaciones

- `nombre`: obligatorio y único (sin distinguir mayúsculas).
- `capacidadPersonas`: obligatorio y mayor o igual a 1.
- `tarifaBase`: obligatorio y mayor o igual a 0.
- Los errores se informan con `ResponseStatusException` (404 y 409) o con la validación de Bean Validation (400).

### Datos iniciales

`DatosIniciales` carga, solo si la tabla está vacía, los mismos tres recintos que la base local de la app y en el mismo orden (ids 1, 2 y 3): Salón Multiuso, Sala de Reuniones y Patio Techado.

### Ejecución

```bash
cd recintos-service
./mvnw spring-boot:run
```

Se puede probar con Postman sobre `http://localhost:8080/api/recintos`.

---

## 6. Integración app ↔ microservicio

El microservicio es la **verdadera fuente de los recintos** y Room funciona como **caché local**. Reservas, pagos, gastos y el resto de los datos siguen siendo locales.

Comportamiento:

- **Al iniciar** el ViewModel de recintos se sincroniza con el servidor; el botón "Reintentar" del aviso vuelve a sincronizar.
- **Crear y editar** envían la operación al servidor y, si resulta bien, guardan en Room el recinto que devolvió. El resultado se modela con `ResultadoRecinto`: `Guardado`, `NombreDuplicado` (HTTP 409), `SinConexion` y `ErrorServidor`.
- **Sin conexión** se siguen mostrando y usando los recintos guardados; crear o editar requiere conexión con el servidor.

Decisiones de diseño:

- Se usa **`@Upsert`** y no `OnConflictStrategy.REPLACE`, ya que REPLACE elimina la fila antes de insertarla y rompe la clave foránea `RESTRICT` de las reservas existentes.
- El servidor siembra los recintos con los **mismos ids** que `DatabaseInitial`, de modo que las reservas ya guardadas en el dispositivo siguen apuntando al recinto correcto.
- La app **no usa `DELETE`**: un recinto con reservas no puede borrarse localmente, por lo que se mantiene el campo `activo`. Pero el endpoint existe en el servicio y se probó con Postman.

### Conexión de red en desarrollo

| Escenario | URL en `RetrofitInstance` | Requisitos |
| --- | --- | --- |
| Celular físico por wifi (usado) | `http://IP_DEL_PC:8080/` | PC y celular en la misma red, la misma IP en `RetrofitInstance` y en `network_security_config`, y puerto 8080 permitido en el firewall. Si la IP del PC cambia, hay que recompilar e instalar de nuevo |
| Celular físico por USB | `http://localhost:8080/` | `adb reverse tcp:8080 tcp:8080` con el cable conectado |
| Emulador | `http://10.0.2.2:8080/` | Ninguno adicional |

El tráfico HTTP sin cifrar se limita a `localhost`, `10.0.2.2` y la IP del PC de desarrollo mediante `res/xml/network_security_config.xml`, en lugar de habilitar `usesCleartextTraffic` para toda la app. Android bloquea cualquier otro host con el error `CLEARTEXT communication not permitted`.

---

## 7. Dependencias principales

| Área | Librería |
| --- | --- |
| Red | Retrofit 2.11.0, `converter-gson`, OkHttp `logging-interceptor` 4.12.0 |
| Persistencia | Room con KSP |
| Interfaz | Jetpack Compose, Material 3, Navigation Compose, Coil |
| Pruebas de lógica | Kotest, MockK, `kotlinx-coroutines-test`, JUnit 5 |
| Pruebas de UI | `androidx.compose.ui:ui-test-junit4` |
| Microservicio | Spring Boot 4.x, Spring Data JPA, H2, Lombok |

Las versiones exactas están en `gradle/libs.versions.toml` y en `recintos-service/pom.xml`.

---

## 8. Pruebas

Se ocupo una estrategia **híbrida**: Kotest y MockK para la lógica, JUnit 5 para el modelo y Compose UI Test para la interfaz.

| Herramienta | Uso |
| --- | --- |
| **Kotest** | Especificaciones y aserciones expresivas de ViewModels y repositorios |
| **MockK** | Simula DAOs, APIs y repositorios sin dependencias reales |
| **kotlinx-coroutines-test** | `UnconfinedTestDispatcher` como `Dispatchers.Main` para probar `viewModelScope` |
| **JUnit 5** | Pruebas simples del modelo |
| **Compose UI Test** | Pruebas de componentes visuales en dispositivo |

### Pruebas de lógica (`app/src/test/`)

| Archivo | Qué verifica |
| --- | --- |
| `SesionUsuarioTest` | Permisos del rol y reglas para cancelar reservas propias o ajenas |
| `AuthViewModelTest` | Validaciones del login, credenciales incorrectas, login correcto con rol y permisos, y cierre de sesión |
| `RecintoRepositoryTest` | Sincronización con el servidor, caché en Room y los resultados 409, 500 y sin conexión |
| `RecintoFormularioViewModelTest` | Permiso requerido, validaciones, creación y edición, y mensajes de cada resultado |
| `RecintosViewModelTest` | Muestra los datos guardados y marca `sinConexion` cuando falla la sincronización |
| `IndicadoresTest` | Repositorio y ViewModel de la API externa: éxito, error y reintento |

### Pruebas de interfaz (`app/src/androidTest/`)

| Archivo | Qué verifica |
| --- | --- |
| `LoginFormularioTest` | Campos, errores de validación y error general, llamada al presionar "Ingresar" y estado de carga |
| `TarjetaIndicadoresTest` | Solo se muestran USD y EUR, mensaje de error y el botón "Reintentar" |

### Cómo ejecutarlas

```bash
./gradlew testDebugUnitTest            # pruebas de lógica
./gradlew connectedDebugAndroidTest    # pruebas de UI (requiere emulador o celular)
```

El reporte HTML de las pruebas de lógica queda en `app/build/reports/tests/testDebugUnitTest/index.html`.

### Configuración relevante

- `useJUnitPlatform()` para ejecutar JUnit 5 y Kotest.
- `unitTests.isReturnDefaultValues = true`, porque `IndicadoresViewModel` usa `android.util.Log`, que en pruebas JVM lanza un error si no se simula.

### Resultados
![alt text](image.png)
---

## 9. Generación del APK firmado

Un APK debe estar firmado digitalmente para poder instalarse y publicarse; la firma garantiza que proviene del desarrollador y que no fue modificado.

1. **Keystore:** se creó con Android Studio (*Build → Generate Signed App Bundle / APK → Create new*), con alias `vecinoszaror`, y se guarda **fuera del repositorio**. Se mantiene un respaldo, porque perderlo impide publicar actualizaciones de la misma app.
2. **Credenciales:** viven en `keystore.properties` (raíz del proyecto), excluido en `.gitignore` junto con `*.jks` y `*.keystore`.
3. **Firma:** `app/build.gradle.kts` define `signingConfigs.release`, que lee esas credenciales, y el tipo de compilación `release` la usa.
4. **Optimización:** el `release` se compila con R8 desactivado (`optimization { enable = false }`). Con `packageScope` sobre `androidx`, `kotlin` y `kotlinx` el APK se cerraba al iniciar (`IllegalAccessError` al inicializar Room), un fallo que el build debug no mostraba y que apareció al probar el APK en un celular real. Se priorizó un APK funcional; `proguard-rules.pro` mantiene las reglas de los DTO por si se reactiva la optimización.
5. **Compilación:**
   ```bash
   ./gradlew assembleRelease
   ```
   Resultado: `app/build/outputs/apk/release/app-release.apk`.
6. **Verificación de la firma:**
   ```bash
   & "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0\apksigner.bat" verify --verbose --print-certs app\build\outputs\apk\release\app-release.apk
   ```
7. **Instalación:**
   ```bash
   & $adb install -r app\build\outputs\apk\release\app-release.apk
   ```
   Si ya hay una versión de debug instalada, se desinstala antes, porque tiene otra firma.

| Tipo | Uso | Clave | Distribución |
| --- | --- | --- | --- |
| `debug` | Desarrollo y pruebas | `debug.keystore` automático | Solo local |
| `release` | Entrega final | Keystore propio | APK firmado en el Release de GitHub |


---

## 10. Cómo ejecutar el sistema completo

1. Levantar el microservicio: `.\mvnw spring-boot:run`.
2. Si se usa un celular físico por wifi, comprobar que el PC y el celular están en la misma red y que la IP del PC coincide con la de la app. Si se usa por USB: `& $adb reverse tcp:8080 tcp:8080`.
3. Abrir el proyecto en Android Studio, sincronizar Gradle y ejecutar la app en el emulador o el celular.
4. Ingresar con un usuario de prueba (ver README).

Requisitos: Android Studio actualizado, JDK 25 o superior, Maven y conexión a internet para la API de cotizaciones.