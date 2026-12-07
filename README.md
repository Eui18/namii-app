# Ñamii — Aplicación Android

Aplicación móvil nativa en Kotlin y Jetpack Compose (Material 3) para el descubrimiento de establecimientos locales de comida y bebidas, conectada a la API REST propia de Ñamii (`https://github.com/Eui18/namii-api`).

* **API REST del proyecto:** `https://github.com/Eui18/namii-api`
* **URL de la API en producción (HTTPS):** `https://namii-api.duckdns.org/api/`

\---

## Requisitos

* Android Studio (compatible con AGP `9.3.3` y Kotlin `2.2.10`)
* JDK `17` o superior
* Android SDK (`minSdk = 24`, `compileSdk = 37`, `targetSdk = 37`)
* Instancia en ejecución de `namii-api` (local o desplegada con HTTPS)

\---

## Configuración (`local.properties`)

En la raíz del proyecto crea o edita `local.properties` (ignorado por Git):

```properties
sdk.dir=/ruta/a/Android/Sdk

# URL para entorno local / debug (por defecto usa http://10.0.2.2:3000/api/ si se omite)
namii.api.url=http://10.0.2.2:3000/api/

# URL HTTPS de producción para builds release
namii.api.url.release=https://namii-api.duckdns.org/api/

# Correo de contacto opcional
namii.contact.email=
```

\---

## Notificaciones Push (Firebase Cloud Messaging)

La arquitectura de notificaciones push (`core/notifications/`) está integrada de forma desacoplada para el rol `VENDEDOR`:

* **Sin `app/google-services.json`:** la aplicación **compila, corre y pasa todas las pruebas unitarias** sin fallar (el plugin `com.google.gms.google-services` se aplica únicamente cuando el archivo existe y el proveedor de token maneja la ausencia de inicialización de Firebase devolviendo `null`).
* **Para activar Firebase en vivo:**

  1. En Firebase Console registra la app Android con el paquete `com.namii.app`.
  2. Descarga `google-services.json` y colócalo en `app/google-services.json` (está en `.gitignore`; **no** debe subirse al repositorio).
  3. Configura en el servidor de `namii-api` la variable `GOOGLE\_APPLICATION\_CREDENTIALS` apuntando al JSON de cuenta de servicio (**nunca** incluyas la cuenta de servicio dentro de la app móvil).
* **Comportamiento:**

  * Canal de notificaciones: `contact\_messages` (importancia alta).
  * Permiso `POST\_NOTIFICATIONS` solicitado en contexto en Android 13+ para usuarios `VENDEDOR`, con manejo no bloqueante de rechazo y enlace a Ajustes en caso de bloqueo permanente.
  * Registro automático del token FCM (`PUT /api/devices/token`) cuando existe sesión activa de `VENDEDOR` y en renovaciones (`onNewToken`).
  * Desvinculación (`DELETE /api/devices/token`) antes de limpiar la sesión local al cerrar sesión como `VENDEDOR`.
  * Al tocar una notificación con `data.type = CONTACT\_MESSAGE`, navega a la bandeja de mensajes recibidos (`SellerMessagesScreen`).

\---

## Roles de Usuario

1. **Cliente (`CLIENTE` e invitado):**

   * Exploración de negocios por categorías, populares, buscador por nombre o platillo y mapa interactivo (`osmdroid` con OpenStreetMap sobre HTTPS).
   * Consulta de perfil del establecimiento, horarios, menú completo (incluyendo productos agotados) y sección de contacto (`POST /api/establishments/:id/contact-messages` e `Intents` a teléfono, WhatsApp o correo).
   * Guardado de favoritos y calificación con estrellas (con sesión `CLIENTE`).
2. **Vendedor (`VENDEDOR`):**

   * Registro e inicio de sesión dedicados, alta y edición de establecimiento (datos generales, selector de ubicación en mapa, horarios por día en formato 24h y foto de portada opcional).
   * Gestión de productos del menú (alta, edición, foto, eliminación y cambio de disponibilidad).
   * Panel de resumen y bandeja de mensajes de contacto recibidos con notificaciones push.

\---

## Arquitectura y Tecnologías

* **Patrón:** Compose-First + MVVM + Clean Architecture (`data/`, `domain/`, `presentation/`, `di/`).
* **Inyección de dependencias:** Hilt (`@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`, módulos en `di/`).
* **Red y sesión:** Retrofit 3 + `kotlinx.serialization` + OkHttp (`AuthInterceptor` con `Bearer` token e invalidación de sesión ante `401`), sesión persistida tras abstracción en `SharedPreferences`.
* **Persistencia local (offline):** Room (`NamiiDatabase`) para caché local de establecimientos y productos con detección de conectividad.
* **Hardware integrado (tras interfaces de dominio y casos de uso):**

  1. **GPS (`core/hardware/gps/`):** `LocationManager` nativo con `callbackFlow` y liberación con `awaitClose`.
  2. **Cámara (`core/hardware/camera/`):** captura fotográfica mediante `FileProvider` con permisos en tiempo de ejecución.
  3. **Actuador / Vibrador (`core/hardware/actuator/`):** retroalimentación háptica controlada desde casos de uso.
* **Gestión de dependencias:** Gradle Version Catalog (`gradle/libs.versions.toml`).

\---

## Ejecución y Pruebas

Compilar el proyecto en modo debug:

```bash
./gradlew assembleDebug
```

Ejecutar las pruebas unitarias (casos de uso, mappers, validadores, ViewModels y notificaciones con fakes, sin requerir `google-services.json`):

```bash
./gradlew testDebugUnitTest
```

En Windows, pruebas y compilación juntas:

```powershell
.\\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```

Resultado: compilación correcta y 39 pruebas unitarias aprobadas, en 12 archivos.

\---

## Integrantes



* Laura Violeta López Gómez (253458)
* Rodrigo González Morales (253696)

