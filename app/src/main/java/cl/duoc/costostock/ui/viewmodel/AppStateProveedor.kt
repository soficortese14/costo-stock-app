package cl.duoc.costostock.data

import androidx.compose.runtime.mutableStateListOf
import cl.duoc.costostock.data.room.AppDatabase
import cl.duoc.costostock.data.room.ProveedorEntity
import cl.duoc.costostock.data.remote.RegistroApi
import cl.duoc.costostock.data.remote.RegistroProveedorRequest
import cl.duoc.costostock.data.remote.RetrofitProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.Locale

data class Proveedor(
    val rut: String,
    val password: String,
    val razonSocial: String,
    val giro: String,
    val comuna: String,
    val telefono: String)

class AppStateProveedor(
    private val db: AppDatabase,
    private val registroApi: RegistroApi = RetrofitProvider.registroApi
) {
    val proveedor = mutableStateListOf<Proveedor>()
    var proveedorActual: Proveedor? = null
        private set
    private val scope = CoroutineScope(Dispatchers.IO)

    // Realizo una carga inicial que trae todos los usuarios a memoria.
    // Las notas se cargan recién al hacer login
    // Por lo que no hacemos una sobrecarga al dispositivo.
    fun cargarDatos(){
        scope.launch {
            val users = db.proveedorDAO().obtenerTodos()
            proveedor.clear()
            proveedor.addAll(users.map { Proveedor(
                it.rut,
                it.password,
                it.razonSocial,
                it.giro,
                it.comuna,
                it.telefono) })
        }
    }
/* razonSocial: String,
    val giro: Int,
    val comuna: String,
    val telefono: Int */

    suspend fun registrarProveedor(
        rut: String,
        nombre: String,
        email: String,
        password: String,
        razonSocial: String,
        giro: String,
        comuna: String,
        telefono: String
    ): RegistroResultado {
        val rutLimpio = rut.trim()
        val emailNormalizado = email.trim().lowercase(Locale.ROOT)
        if (db.proveedorDAO().obtenerTodos().any { it.rut == rutLimpio }) {
            return RegistroResultado.Error("El RUT ya está registrado en este dispositivo")
        }

        val response = try {
            registroApi.registrarProveedor(
                RegistroProveedorRequest(
                    rut = rutLimpio,
                    nombre = nombre.trim(),
                    email = emailNormalizado,
                    password = password,
                    razonSocial = razonSocial.trim(),
                    giro = giro.trim(),
                    comuna = comuna.trim(),
                    telefono = telefono.trim()
                )
            )
        } catch (_: IOException) {
            return RegistroResultado.Error("No se pudo conectar con el servidor")
        }

        if (!response.isSuccessful) {
            val mensaje = when (response.code()) {
                400 -> "Los datos no son válidos, el correo no pudo validarse o el RUT/correo ya está registrado"
                422 -> "No se pudo confirmar que el correo sea válido. Prueba con otra dirección."
                502, 503 -> "No fue posible validar el correo ahora. Intenta más tarde."
                409 -> "El RUT o correo ya está registrado"
                else -> "El servidor rechazó el registro (${response.code()})"
            }
            return RegistroResultado.Error(mensaje)
        }

        db.proveedorDAO().insertar(
            ProveedorEntity(
                rutLimpio,
                password,
                razonSocial.trim(),
                giro.trim(),
                comuna.trim(),
                telefono.trim()
            )
        )
        proveedor.add(
            Proveedor(
                rutLimpio,
                password,
                razonSocial.trim(),
                giro.trim(),
                comuna.trim(),
                telefono.trim()
            )
        )
        return RegistroResultado.Exitoso
    }

    //La función para iniciar sesión
    fun login(rut: String, password: String) : Boolean{
        val prove =
            proveedor.find { it.rut == rut &&
                    it.password ==password } ?: return false
        proveedorActual = prove

        return true
    }


    //función para cerrar sesión.
    // TO DO: Con el menú principal.
    fun logout(){
        proveedorActual = null
    }

}