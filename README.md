# CostoStock App 📦

Aplicación móvil Android diseñada para la gestión de inventario y compra/venta de productos excedentes mediante geolocalización. 

## 🛠 Arquitectura y Tecnologías
*   **Entorno de desarrollo:** Android Studio
*   **Lenguaje:** Kotlin
*   **Interfaz:** Jetpack Compose (Material Design 3)
*   **Arquitectura:** MVVM (Model-View-ViewModel) + Repository 
*   **Base de Datos Local:** SQLite (Room)
*   **Navegación:** Jetpack Navigation Compose

## 🚀 Características Principales
*   Sistema de Login y Registro con validación Regex.
*   Encriptación de contraseñas mediante SHA-256.
*   Navegación dinámica entre perfiles de usuario.
*   Gestión de base de datos asíncrona con Corrutinas.
*   Geolocalización.

## Validación externa de correo
El microservicio de registro consulta Validect - Email Verification mediante RapidAPI antes de guardar registros de comprador o proveedor. La clave de RapidAPI se configura solo en el backend; no debe agregarse a la app Android ni al repositorio.

Para ejecutarlo localmente en PowerShell, suscríbete al plan de la API en RapidAPI y configura la clave en la misma terminal donde iniciarás el backend:

```powershell
$secureKey = Read-Host "API key de RapidAPI" -AsSecureString
$env:RAPIDAPI_EMAIL_VALIDATION_KEY = [System.Net.NetworkCredential]::new("", $secureKey).Password
.\backend-Registro\mvnw.cmd -f .\backend-Registro\pom.xml spring-boot:run
```

El plan Basic consultado ofrece 30 solicitudes al día; revisa los [precios de Validect](https://rapidapi.com/pmtech/api/validect-email-verification/pricing) por si cambia la cuota. Si la clave falta o la API no está disponible, el registro no se guarda y el backend devuelve un error.

## 👥 Equipo de Desarrollo
*   [Sofía Cortese] - Acceso y Navegación.
*   [Miguel Arguello] - Postulación Proveedor.
*   [George Giovine] - Login y seguridad.
*   [Philippe Nowajewsky] - Registro Comprador.
