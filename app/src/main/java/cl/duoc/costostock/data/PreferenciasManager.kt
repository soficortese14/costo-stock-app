package cl.duoc.costostock.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/*
 * el dataStore unico para toda la app, q corresponde al patron SINGLETON:
 * garantiza una sola instancia durante toda la ejecucion.
 */
val Context.dataStore by preferencesDataStore(name = "costostock_prefs") // 1 sola instancia datastore para toda la app

/**
 * Sesion de un proveedor con el servidor.
 *
 * El token lo entrega el login y hay que enviarlo en cada peticion de
 * ofertas. Vence a las 24 horas (lo decide el servidor).
 */
data class SesionProveedor(
    val rut: String,
    val token: String,
    val razonSocial: String
)

/**
 * guarda y lee las preferencias locales del usuario
 * Es la capa Model: no sabe nada de pantallas ni de Compose.
 */
class PreferenciasManager(private val context: Context) {

    // Las llaves con las que se guarda cada dato
    private val ONBOARDING_VISTO = booleanPreferencesKey("onboarding_visto")
    private val EMAIL_SESION = stringPreferencesKey("email_sesion")
    private val PERFIL_ACTIVO = stringPreferencesKey("perfil_activo")
    private val RUT_PROVEEDOR = stringPreferencesKey("rut_proveedor")
    private val TOKEN_PROVEEDOR = stringPreferencesKey("token_proveedor")
    private val NOMBRE_PROVEEDOR = stringPreferencesKey("nombre_proveedor")

    // Lectura: si el usuario ya vio el onboarding
    val onboardingVisto: Flow<Boolean> =
        context.dataStore.data.map { prefs ->
            prefs[ONBOARDING_VISTO] ?: false
        }

    // Lectura: el email de la sesion activa, o null si no hay sesion
    val emailSesion: Flow<String?> =
        context.dataStore.data.map { prefs ->
            prefs[EMAIL_SESION]
        }

    // Lectura: el perfil con el que se esta navegando la app
    val perfilActivo: Flow<Perfil> =
        context.dataStore.data.map { prefs ->
            Perfil.desdeNombre(prefs[PERFIL_ACTIVO])
        }

    // Lectura: la sesion del proveedor, o null si no ha iniciado sesion
    val sesionProveedor: Flow<SesionProveedor?> =
        context.dataStore.data.map { prefs ->
            val rut = prefs[RUT_PROVEEDOR]
            val token = prefs[TOKEN_PROVEEDOR]
            if (rut != null && token != null) {
                SesionProveedor(rut, token, prefs[NOMBRE_PROVEEDOR] ?: "")
            } else {
                null
            }
        }

    /** Lectura puntual de la sesion del proveedor, para usar dentro de una corrutina. */
    suspend fun obtenerSesionProveedor(): SesionProveedor? = sesionProveedor.first()

    // Escritura: cambiar de perfil
    suspend fun cambiarPerfil(perfil: Perfil) {
        context.dataStore.edit { prefs ->
            prefs[PERFIL_ACTIVO] = perfil.name
        }
    }

    // Escritura: marcar que el onboarding ya se mostro
    suspend fun marcarOnboardingVisto() {
        context.dataStore.edit { prefs ->
            prefs[ONBOARDING_VISTO] = true
        }
    }

    // Escritura: guardar la sesion al iniciar sesion
    suspend fun guardarSesion(email: String) {
        context.dataStore.edit { prefs ->
            prefs[EMAIL_SESION] = email
        }
    }

    /**
     * Guarda la sesion del proveedor tras un login exitoso y activa su perfil.
     *
     * Tambien se escribe el RUT en EMAIL_SESION: esa clave es la que mira
     * PerfilScreen para decidir entre "Iniciar sesion" y "Cerrar sesion",
     * asi el cierre de sesion existente funciona tambien para proveedores.
     */
    suspend fun guardarSesionProveedor(sesion: SesionProveedor) {
        context.dataStore.edit { prefs ->
            prefs[RUT_PROVEEDOR] = sesion.rut
            prefs[TOKEN_PROVEEDOR] = sesion.token
            prefs[NOMBRE_PROVEEDOR] = sesion.razonSocial
            prefs[EMAIL_SESION] = sesion.rut
            prefs[PERFIL_ACTIVO] = Perfil.PROVEEDOR.name
        }
    }

    /** Actualiza solo el nombre de la empresa, sin tocar el token ni el RUT. */
    suspend fun actualizarNombreProveedor(razonSocial: String) {
        context.dataStore.edit { prefs ->
            prefs[NOMBRE_PROVEEDOR] = razonSocial
        }
    }

    // Escritura: borrar la sesion y volver al perfil de comprador
    suspend fun cerrarSesion() {
        context.dataStore.edit { prefs ->
            prefs.remove(EMAIL_SESION)
            prefs.remove(RUT_PROVEEDOR)
            prefs.remove(TOKEN_PROVEEDOR)
            prefs.remove(NOMBRE_PROVEEDOR)
            prefs[PERFIL_ACTIVO] = Perfil.COMPRADOR.name
        }
    }
}