# Costo Stock

> Marketplace móvil de excedentes de inventario (*overstock*) geolocalizado, con vouchers digitales de retiro y cálculo de CO₂ evitado.

Proyecto de la asignatura **DSY1105 · Desarrollo de Aplicaciones Móviles** — Duoc UC, CITT Viña del Mar.
Cliente del caso: **Costo Stock SpA**.

---

## Integrantes

| Integrante | Módulo |
| --- | --- |
| Sofía Cortese | Acceso y navegación |
| George Giovine | Login y seguridad |
| Philippe Nowajewsky | Registro de comprador |
| Miguel Arguello | Postulación de proveedor |

---

## El caso

Los comercios de la V Región terminan con inventario que no alcanzan a vender: productos próximos a vencer, packs sobrantes, mercadería de temporada. Ese excedente se rebaja de precio a último minuto o se desecha, lo que significa pérdida económica para el comercio y residuos evitables para el medioambiente.

Por otro lado, los consumidores no tienen un lugar donde ver, de forma ordenada y cercana, qué ofertas de último minuto hay a su alrededor.

**Costo Stock SpA** quiere resolverlo con una plataforma que actúe como **intermediario** entre comercios (proveedores) y compradores:

- El proveedor publica su excedente con un precio rebajado y una vigencia limitada.
- El comprador descubre las ofertas cercanas, paga y recibe un **voucher con código QR**.
- El comprador **retira presencialmente** en el punto que fija el vendedor. No existe delivery.
- La app muestra cuánto **CO₂ se evitó** al rescatar cada producto.

### Reglas de negocio acordadas con el cliente

- **El catálogo se navega sin sesión.** El login aparece recién al tocar *Comprar*.
- **Oferta expirada ≠ producto eliminado.** Al llegar el contador a cero, la oferta vuelve a su **precio original** y sigue visible; solo el vencimiento del producto lo saca del catálogo.
- **Sin delivery:** solo retiro presencial. Costo Stock es solo intermediario.
- **Cobertura V Región**, con radio de búsqueda de 1 a 30 km (15 km por defecto).
- **Comisión de plataforma** sumada al precio final y desglosada en el checkout.
- **Vendedor validado en el SII** antes de publicar (simulado).
- **Aprobación de publicaciones automatizada** con reglas configurables; solo las excepciones pasan a revisión manual.
- **Máximo 2 preguntas por producto**; la tercera bloquea el campo.
- Datos del comprador: nombre, correo validado y teléfono `+56 9 XXXX XXXX` validado.
- **Leyes 21.719 y 19.628:** datos ficticios o anonimizados y permisos de ubicación simulados.

---

## La solución

**Costo Stock** es una app Android nativa con tres perfiles:

| Perfil | Qué hace |
| --- | --- |
| **Comprador** | Explora ofertas (con filtro y favoritos), ve el detalle, agrega al carrito, paga, recibe un voucher con QR y consulta el estado de su pedido. |
| **Proveedor** | Postula, publica, edita y administra sus ofertas. |
| **Administrador** | Revisa las excepciones de publicación y configura las reglas de aprobación. |

### Funcionalidades principales

- Catálogo de ofertas con precio original, precio de oferta, descuento y contador regresivo.
- Cálculo de **CO₂ evitado** por producto según su categoría y peso (factores en `factores_co2.json`).
- Carrito persistente y pasarela de pago simulada.
- **Voucher de retiro con código QR** (ZXing) y consulta de pedido por código.
- Favoritos por oferta.
- Geolocalización del comprador (Google Play Services Location).
- Consumo de **Open Food Facts** con Retrofit para traer peso y datos del producto.
- Registro y login con validación (correo, teléfono, RUT) y contraseñas con hash.
- Notificaciones y estados de oferta (vigente / expirada / sin stock).

### Stack tecnológico

| Capa | Tecnología |
| --- | --- |
| Lenguaje | Kotlin |
| UI | Jetpack Compose + Material Design 3 |
| Arquitectura | MVVM + Repository |
| Persistencia local | Room (SQLite) |
| Preferencias | DataStore |
| Red | Retrofit |
| Imágenes | Coil |
| QR | ZXing |
| Pruebas | JUnit + MockK + JaCoCo |
| Navegación | Navigation Compose |

---

## Capturas de pantalla

Las capturas de pantalla de la aplicación se entregan en un documento aparte.

---

## Flujos de navegación

### Flujo general

```mermaid
flowchart TD
    SPLASH([Splash]) --> ONB[Onboarding + permisos]
    ONB --> OFERTAS[Catálogo de ofertas]

    OFERTAS -->|toca una oferta| DETALLE[Detalle de oferta]
    OFERTAS -->|filtro favoritos| OFERTAS
    OFERTAS --> PERFIL[Perfil]
    OFERTAS --> CARRITO[Carrito]

    DETALLE -->|Comprar sin sesión| LOGIN[Login]
    DETALLE -->|agregar| CARRITO

    LOGIN -->|login exitoso| OFERTAS
    LOGIN -->|crear cuenta| REGISTRO[Registro de comprador]
    REGISTRO --> LOGIN

    CARRITO -->|pagar| PAGO[Pago]
    PAGO -->|pago aprobado| CONSULTA[Consulta de pedido]

    PERFIL --> VOUCHERS[Vouchers con QR]
    PERFIL --> CONSULTA
    PERFIL -->|ser proveedor| POSTULACION[Login de proveedor]

    VOUCHERS -->|ver estado| CONSULTA
```

### Flujo del comprador (de la oferta al retiro)

```mermaid
sequenceDiagram
    actor C as Comprador
    participant App as Costo Stock
    participant DB as Room
    actor V as Vendedor

    C->>App: Navega el catálogo (sin sesión)
    C->>App: Toca "Comprar"
    App-->>C: Pide login si no hay sesión
    C->>App: Agrega al carrito
    App->>DB: Guarda ítem y cantidad
    C->>App: Paga (pasarela simulada)
    App->>DB: Crea pedido con código y detalle
    App-->>C: Voucher con QR + CO₂ evitado
    C->>V: Retira presencialmente mostrando el QR
```

### Flujo del proveedor (conectado al servidor en AWS)

```mermaid
flowchart TD
    PERFIL[Perfil] --> POSTULACION[Login de proveedor]
    POSTULACION -->|no tiene cuenta| REGPROV[Registro de proveedor]
    REGPROV -->|POST /api/proveedores/registro| POSTULACION
    POSTULACION -->|POST /api/proveedores/login → token| MIS[Mis publicaciones]
    MIS --> PUBLICAR[Publicar oferta]
    PUBLICAR -->|editar existente| EDITAR[Editar oferta]
    EDITAR --> PUBLICAR
```

---

## Conexión con AWS (proveedores y ofertas)

El módulo de proveedores no guarda nada solo en el teléfono: usa un microservicio propio
(repositorio aparte, `backend-proveedores`) que corre en un **EC2** y guarda en **RDS (MySQL)**.

```
App Android --HTTP:8082--> EC2 (Spring Boot, Docker) --3306--> RDS MySQL
```

| Qué | Dónde en la app |
| --- | --- |
| Contrato HTTP (Retrofit) | `network/ProveedorAPI.kt`, `ProveedorDTOs.kt` |
| Cliente y URL del servidor | `network/ClienteProveedores.kt` + `BuildConfig.URL_PROVEEDORES` (`app/build.gradle.kts`) |
| Resultado de cada llamada (éxito / fallo con mensaje) | `data/ResultadoRemoto.kt`, `data/ProveedorRepository.kt` |
| Sesión del proveedor (token) | `data/PreferenciasManager.kt` (DataStore) |
| Publicar / editar / eliminar ofertas | `data/OfertaRepository.kt` (`*Remoto`) |
| Login y registro | `ui/viewmodel/LoginProveedorViewModel.kt`, `RegistroProveedorViewModel.kt` |

- **Room sigue siendo lo que lee la pantalla** (carrito, favoritos y pedidos dependen de él). Las ofertas del
  servidor se sincronizan a Room y se vinculan por `idRemoto`; así un id del servidor nunca pisa una oferta local.
- Publicar, editar y eliminar van **primero al servidor**; solo si lo acepta se refleja en Room.
- "Mis publicaciones" muestra solo las ofertas del proveedor con sesión iniciada (`proveedorRut`).
- Si no hay internet, la app sigue mostrando lo que ya está en Room, pero no permite publicar ni iniciar sesión.
- Para apuntar a otro servidor: `./gradlew assembleDebug -PurlProveedores=http://IP:8082/` (debe terminar en `/`).

### Firma del APK

Las claves de firma no están en `build.gradle.kts`: se leen de `keystore.properties`, que no se sube a GitHub.
Se copia `keystore.properties.example` como `keystore.properties`, se completan los datos del `costostock.jks`
y se genera con `./gradlew assembleRelease` (o *Build → Generate Signed App Bundle / APK*).

---

## Arquitectura

El proyecto sigue **MVVM + Repository**: las pantallas (Compose) solo dibujan estado; los ViewModels lo exponen como `StateFlow`; los repositorios deciden de dónde vienen los datos.

```mermaid
flowchart LR
    subgraph UI[ui/views - Jetpack Compose]
        S[Screens]
    end
    subgraph VM[ui/viewmodel]
        V[ViewModels<br/>StateFlow UiState]
    end
    subgraph DATA[data]
        R[Repositories]
        P[PreferenciasManager<br/>DataStore]
        N[Retrofit<br/>Open Food Facts]
        A[Assets JSON<br/>catalogo, factores CO₂]
    end
    subgraph ROOM[data/room]
        D[DAOs]
        DB[(costostock_db<br/>SQLite)]
    end
    DOM[domain<br/>CalculadoraCO2]

    S -->|eventos| V
    V -->|estado| S
    V --> R
    R --> D --> DB
    R --> P
    R --> N
    R --> A
    V --> DOM
```

### Estructura de carpetas

```
cl.duoc.costostock
├── navigation/   NavHost y rutas
├── ui/
│   ├── theme/    colores, tipografía, tema Material 3
│   ├── views/    pantallas Compose
│   └── viewmodel/
├── data/         repositorios, DataStore, QR, ubicación, pago
│   └── room/     entidades y DAOs
├── domain/       reglas de negocio (CO₂, configuración)
├── model/
└── utils/        validaciones y manejo de errores
```

---

## Modelo de datos (Room)

Base de datos `costostock_db`, versión 9.

```mermaid
erDiagram
    OFERTAS ||--o| CARRITO : "se agrega a"
    OFERTAS ||--o| FAVORITOS : "se marca en"

    USUARIOS {
        int id PK
        string nombre
        string correo
        string telefono
        string contrasena
    }
    OFERTAS {
        long id PK
        string titulo
        string descripcion
        string categoria
        int precioOriginal
        int precioOferta
        int stockActual
        long finVigencia
        string comercio
        string direccion
        string comuna
        double latitud
        double longitud
        double pesoKg
        string imagenUrl
        long idRemoto "id en el servidor (AWS), null en las de demostración"
        string proveedorRut "dueño de la oferta"
    }
    CARRITO {
        long ofertaId PK, FK
        int cantidad
    }
    FAVORITOS {
        long ofertaId PK, FK
        long marcadoEn
    }
    PEDIDOS {
        string codigo PK
        long fechaPago
        int total
        int unidades
        double co2Evitado
        string ultimosCuatro
        string detalle
        string puntosRetiro
    }
```

> `PEDIDOS` guarda el detalle de la compra como texto, de modo que el historial se conserva aunque la oferta original cambie o desaparezca.

---

## Diseño

Paleta basada en **Material Design 3**:

| Rol | Hex | Uso |
| --- | --- | --- |
| `primary` | `#2A6B4E` | Top bars, botones primarios, ítem seleccionado |
| `primaryContainer` | `#D2E8D3` | Badges de CO₂ y contenedores de impacto |
| `secondary` | `#4E8A73` | Iconografía secundaria, bordes, chips activos |
| `tertiary` | `#FF6B4A` | Solo contador regresivo, tag de descuento y *Comprar* |
| `background` | `#F8FBF8` | Fondo de pantallas |
| `surface` | `#FFFFFF` | Cards, modales, bottom sheets |
| `error` | `#BA1A1A` | Oferta expirada, stock bajo |

El naranja terciario está reservado para las señales de urgencia; por eso aparece en muy pocos elementos.

---

## APK firmado

El APK de release firmado está en [`app/release/app-release.apk`](app/release/app-release.apk).

## Cómo ejecutar el proyecto

1. Clonar el repositorio: `git clone https://github.com/soficortese14/costo-stock-app.git`
2. Abrir la carpeta en **Android Studio**.
3. Sincronizar Gradle y ejecutar en un emulador o dispositivo con Android 8.0 o superior.

Para correr las pruebas unitarias: `./gradlew test`

## Datos y privacidad

Todos los datos de la app son ficticios o anonimizados, en línea con las leyes 21.719 y 19.628. Los permisos de ubicación y la validación del SII están simulados.
