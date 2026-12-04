package cl.duoc.costostock.data

import cl.duoc.costostock.data.room.UsuarioDAO
import cl.duoc.costostock.data.room.UsuarioEntity
import cl.duoc.costostock.data.remote.RegistroCompradorRequest
import cl.duoc.costostock.data.remote.RegistroApi
import cl.duoc.costostock.data.remote.RetrofitProvider
import java.security.MessageDigest
import java.io.IOException
import java.util.Locale

sealed interface RegistroResultado {
    data object Exitoso : RegistroResultado
    data class Error(val mensaje: String) : RegistroResultado
}

class UsuarioRepository(
    private val usuarioDao: UsuarioDAO,
    private val registroApi: RegistroApi = RetrofitProvider.registroApi
) {

    // Ahora recibimos los 4 datos desde el ViewModel
    suspend fun registrarUsuario(
        nombre: String,
        correo: String,
        telefono: String,
        contrasena: String
    ): RegistroResultado {
        val correoNormalizado = correo.trim().lowercase(Locale.ROOT)
        val usuarioExistente = usuarioDao.verificarCorreo(correoNormalizado)
        if (usuarioExistente != null) {
            return RegistroResultado.Error("Este correo ya está registrado en la aplicación")
        }

        return try {
            val response = registroApi.registrarComprador(
                RegistroCompradorRequest(
                    nombre = nombre,
                    email = correoNormalizado,
                    numero = telefono,
                    password = contrasena,
                    aceptoTerminos = true
                )
            )

            if (response.isSuccessful) {
                val nuevoUsuario = UsuarioEntity(
                    nombre = nombre,
                    correo = correoNormalizado,
                    telefono = telefono,
                    contrasena = hashearContrasena(contrasena)
                )
                usuarioDao.insertarUsuario(nuevoUsuario)
                RegistroResultado.Exitoso
            } else {
                when (response.code()) {
                    400 -> RegistroResultado.Error("Los datos no son válidos, el correo no pudo validarse o ya está registrado")
                    422 -> RegistroResultado.Error("No se pudo confirmar que el correo sea válido. Prueba con otra dirección.")
                    502, 503 -> RegistroResultado.Error("No fue posible validar el correo ahora. Intenta más tarde.")
                    409 -> RegistroResultado.Error("Este correo ya está registrado")
                    else -> RegistroResultado.Error("El servidor rechazó el registro (${response.code()})")
                }
            }
        } catch (_: IOException) {
            RegistroResultado.Error("No se pudo conectar con el servidor")
        }
    }

    suspend fun validarLogin(correo: String, contrasena: String): Boolean {
        val usuario = usuarioDao.verificarLogin(
            correo.trim().lowercase(Locale.ROOT),
            hashearContrasena(contrasena)
        )
        return usuario != null
    }

    private fun hashearContrasena(contrasena: String): String {
        val pwHasheada = MessageDigest.getInstance("SHA-256").digest(contrasena.toByteArray())
        return pwHasheada.joinToString("") { "%02x".format(it) }
    }
}