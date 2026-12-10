# Spectra — Plan Maestro por Fases

## 1. Identidad y Visión

**Spectra** (`com.spectra.app`) es una aplicación nativa para Android dedicada al escaneo y generación de códigos QR y códigos de barras 1D/2D.

- **Diseño Liquid Glass + Bento UX:** Superficies translúcidas con refracción real (`Haze 2.2.0` `haze-glass`), aberración cromática sutil, bordes especulares de `1.dp` y una retícula Bento asimétrica sobre un lienzo Aurora animado.
- **100% Android Nativo:** Escrita íntegramente en Kotlin con Jetpack Compose, navegación *edge-to-edge* y APIs modernas de Android (compileSdk 37, targetSdk 36, minSdk 26).
- **100% Offline y Privada:** Sin cuentas, sin telemetría, sin servidores remotos. Todo el reconocimiento (ML Kit offline), la generación (ZXing Core) y el almacenamiento (Room + DataStore) ocurren localmente en el dispositivo.
- **Bilingüe ES / EN:** Soporte completo en español e inglés con cambio de idioma en caliente mediante `AppCompatDelegate.setApplicationLocales` y `locales_config.xml`.

---

## 2. Stack Técnico

| Capa | Tecnología / Versión | Propósito |
| --- | --- | --- |
| Lenguaje | Kotlin `2.4.21` | Requerido por `haze-glass:2.2.0` y Compose Compiler |
| UI & Efecto Cristal | Jetpack Compose (BOM `2026.12.00`) + Haze `2.2.0` (`haze`, `haze-glass`, `haze-glass-material3`) | Interfaz declarativa, refracción Liquid Glass y navegación fluida |
| Build & Codegen | AGP `9.1.0`, Gradle `9.3.1`, KSP `2.3.15` | Compilación Android nativa (built-in Kotlin) y generación de código Room |
| Base de Datos | Room `2.8.5` | Historial persistente de códigos escaneados y generados |
| Preferencias | DataStore Preferences `1.3.0` | Tema (Oscuro/Claro/Sistema), acento Aurora, idioma, háptica y opciones |
| Cámara (Fase 2) | CameraX `1.7.0` (`PreviewView.ImplementationMode.COMPATIBLE`) | Visor compatible con `hazeSource` para controles de cristal en vivo |
| Escaneo (Fase 2) | ML Kit Barcode Scanning `17.3.0` (modelo bundled/offline) | Lectura instantánea de QR y códigos 1D/2D sin conexión |
| Generación (Fase 4) | ZXing Core `3.5.4` | Generación y validación de checksums (`QR`, `EAN-13`, `EAN-8`, `UPC-A`, `Code 128`, `PDF417`, `Data Matrix`, `Aztec`) |
| Navegación & Ciclo de Vida | Navigation Compose `2.10.2`, Lifecycle `2.11.1`, AppCompat `1.8.0` | Navegación entre destinos principales y cambio de idioma per-app |

---

## 3. Fases y Subsecciones Atómicas (Roadmap Completo)

Cada subsección produjo un entregable compilable y verificable con un commit atómico.

### Fase 1 — Base, Datos y Diseño Liquid Glass
- [x] **1.1 Plan & Git:** Inicialización del repositorio, `.gitignore` y este documento maestro `PLAN.md`.
- [x] **1.2 Gradle & Recursos ES/EN:** Configuración de Gradle `9.3.1`, AGP `9.1.0` (`compileSdk 37`), catálogo de versiones (`gradle/libs.versions.toml`), módulo `:app`, `AndroidManifest.xml`, `locales_config.xml`, icono adaptativo prismático y cadenas bilingües `values` / `values-es`.
- [x] **1.3 Dominio, Room, DataStore y Tests:** Modelos de dominio (`CodeFormat`, `CodeCategory`, `CodeSource`, `HistoryFilter`, `ThemePreference`, `AuroraAccent`, `CodeItem`, `UserPreferences`), entidad/DAO/base de datos `Room`, repositorio de historial con lógica de filtrado testeable, `DataStore` de preferencias, contenedor DI manual y pruebas unitarias.
- [x] **1.4 Sistema de Diseño Liquid Glass + Aurora (`Haze 2.2.0`):** Paletas *Obsidian Dark* y *Pearl Frost Light*, 3 temas Aurora (*Emerald*, *Ocean*, *Amethyst*), fondo animado `AuroraBackdrop` con `hazeSource`, componentes reutilizables (`LiquidGlassSurface`, `LiquidGlassCard`, `LiquidGlassPill`) y dock flotante `FloatingLiquidGlassDock`.
- [x] **1.5 Shell Edge-to-Edge e Inicio Bento:** `MainActivity` (`AppCompatActivity` con `enableEdgeToEdge()`), `SpectraApp` compartiendo el `HazeState` raíz, pantalla `HomeBentoScreen` con píldora de apariencia/idioma en vivo, detector inteligente de portapapeles, retícula Bento asimétrica (2 tarjetas Hero + 6 mosaicos compactos), sección de actividad reciente conectada a Room y pantallas base de Escáner y Guardados.

### Fase 2 — Escáner Inteligente (CameraX + ML Kit Offline)
- [x] **2.1 Permisos y Visor `COMPATIBLE`:** Solicitud elegante de permiso de cámara, integración de CameraX usando `PreviewView.ImplementationMode.COMPATIBLE` marcado con `hazeSource` para permitir controles cristal sobre el feed de vídeo.
- [x] **2.2 Analizador ML Kit Offline y Controles Cristal:** Pipeline `ImageAnalysis` offline, retroalimentación háptica/visual de detección, píldoras Liquid Glass para zoom, linterna y *tap-to-focus*.
- [x] **2.3 Escaneo desde Galería (`PhotoPicker`):** Selección de imágenes del dispositivo sin permisos amplios de almacenamiento y decodificación con ML Kit.
- [x] **2.4 Modo Continuo en Lote:** Captura secuencial sin pausas con deduplicación inteligente y contador flotante de cristal.

### Fase 3 — Parser, Glass Bottom Sheet y Acciones Nativas
- [x] **3.1 `PayloadParser` para las 8 categorías + Tests:** Parseo robusto de URL, Wi-Fi (`WIFI:`), vCard, Teléfono, Email/SMS, Ubicación (`geo:`), Evento (`BEGIN:VEVENT`) y Texto plano, cubierto por pruebas unitarias.
- [x] **3.2 `CodeDetailsGlassSheet` no invasivo:** Hoja inferior Liquid Glass con resumen estructurado, botones de acción rápida, favorito y copiado.
- [x] **3.3 Intents nativos de Android:** Integración con sugerencias Wi-Fi, inserción de contactos vCard, eventos de calendario, mapas, marcador telefónico y clientes de correo/SMS.
- [x] **3.4 Exportación PNG (`MediaStore` + `FileProvider`):** Guardado en galería sin permisos heredados y compartición segura vía `FileProvider`.

### Fase 4 — QR & Barcode Studio en Tiempo Real
- [x] **4.1 Motor `ZXing` y Validadores de Checksum + Tests:** Generación vectorial/bitmap de alta nitidez y validación estricta de dígitos de control para `EAN-13`, `EAN-8`, `UPC-A`, `Code 128` y `PDF417`.
- [x] **4.2 `PayloadBuilder` y Formularios de las 8 Categorías:** Construcción determinista de payloads y formularios adaptativos con validación instantánea.
- [x] **4.3 Previsualización en Vivo y Selector de Colores WCAG:** Render en tiempo real sobre lienzo cristal y verificación automática de contraste WCAG para garantizar legibilidad al escanear.

### Fase 5 — Guardados Avanzados y Ajustes
- [x] **5.1 Buscador Reactivo y Filtros Combinables en Room:** Búsqueda en tiempo real por título/contenido combinada con filtros de origen, favoritos y categoría.
- [x] **5.2 Gestión de Favoritos y Borrado Swipe/Masivo:** Gestos de deslizado con deshacer y selección múltiple para limpieza rápida.
- [x] **5.3 Pantalla de Ajustes Completa:** Configuración persistente en DataStore para Tema, Aurora, Idioma ES/EN en caliente, vibración, auto-copiado y modo de escaneo por defecto.

### Fase 6 — Integración Android y Pulido Final
- [x] **6.1 Recepción de Imágenes Externas (`ACTION_SEND` `image/*`):** Escaneo directo al compartir una imagen hacia Spectra desde cualquier app.
- [x] **6.2 App Shortcuts en el Launcher:** Accesos directos nativos para escanear al instante y crear QR desde la pantalla de inicio.
- [x] **6.3 Suite Completa de Tests y Build Final:** Reglas ProGuard/R8 endurecidas, suite completa de pruebas unitarias y compilación final Debug + Release verificada.
