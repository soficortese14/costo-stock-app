package cl.duoc.costostock.data

import cl.duoc.costostock.network.ActualizarProveedorRequest
import cl.duoc.costostock.network.ClienteProveedores
import cl.duoc.costostock.network.ErrorApi
import cl.duoc.costostock.network.LoginProveedorRequest
import cl.duoc.costostock.network.LoginProveedorResponse
import cl.duoc.costostock.network.OfertaRemota
import cl.duoc.costostock.network.OfertaRequest
import cl.duoc.costostock.network.ProveedorAPI
import cl.duoc.costostock.network.ProveedorResponse
import cl.duoc.costostock.network.RegistroProveedorRequest
import com.google.gson.Gson
import com.google.gson.JsonParseException
import retrofit2.Response
import java.io.IOException

/**
 * Unico punto de contacto con el microservicio de proveedores.
 *
 * Los ViewModels hablan con esta clase y nunca con Retrofit: si cambia
 * la API, se arregla aqui. La API entra por constructor para poder
 * reemplazarla por un doble de MockK en las pruebas, sin red.
 */
class ProveedorRepository(
    private val api: ProveedorAPI = ClienteProveedores.api
) {

    suspend fun registrar(
        rut: String,
        password: String,
        razonSocial: String,
        giro: String,
        comuna: String,
        telefono: String
    ): ResultadoRemoto<ProveedorResponse> = llamar {
        api.registrar(
            RegistroProveedorRequest(
                rut = rut.trim(),
                password = password,
                razonSocial = razonSocial.trim(),
                giro = giro.trim(),
                comuna = comuna.trim(),
                telefono = telefono
            )
        )
    }

    suspend fun login(rut: String, password: String): ResultadoRemoto<LoginProveedorResponse> =
        llamar { api.login(LoginProveedorRequest(rut.trim(), password)) }

    /** Datos actuales de la empresa, tal como estan en el servidor. */
    suspend fun perfil(rut: String, token: String): ResultadoRemoto<ProveedorResponse> =
        llamar { api.perfil(rut, bearer(token)) }

    suspend fun actualizarPerfil(
        rut: String,
        token: String,
        razonSocial: String,
        giro: String,
        comuna: String,
        telefono: String
    ): ResultadoRemoto<ProveedorResponse> = llamar {
        api.actualizarPerfil(
            rut,
            bearer(token),
            ActualizarProveedorRequest(
                razonSocial = razonSocial.trim(),
                giro = giro.trim(),
                comuna = comuna.trim(),
                telefono = telefono
            )
        )
    }

    suspend fun misOfertas(rut: String, token: String): ResultadoRemoto<List<OfertaRemota>> =
        llamar { api.misOfertas(rut, bearer(token)) }

    suspend fun crearOferta(
        rut: String,
        token: String,
        oferta: OfertaRequest
    ): ResultadoRemoto<OfertaRemota> =
        llamar { api.crearOferta(rut, bearer(token), oferta) }

    suspend fun actualizarOferta(
        rut: String,
        token: String,
        id: Long,
        oferta: OfertaRequest
    ): ResultadoRemoto<OfertaRemota> =
        llamar { api.actualizarOferta(rut, id, bearer(token), oferta) }

    suspend fun eliminarOferta(rut: String, token: String, id: Long): ResultadoRemoto<Unit> =
        try {
            val respuesta = api.eliminarOferta(rut, id, bearer(token))
            // El servidor responde 204 sin cuerpo: Retrofit entrega body() = null
            // aunque haya salido bien, asi que aqui solo se mira el codigo.
            if (respuesta.isSuccessful) ResultadoRemoto.Exito(Unit)
            else ResultadoRemoto.Fallo(mensajeDe(respuesta), respuesta.code())
        } catch (e: IOException) {
            ResultadoRemoto.Fallo(SIN_CONEXION)
        }

    suspend fun catalogo(): ResultadoRemoto<List<OfertaRemota>> =
        llamar { api.catalogo() }

    // ----------------------------------------------------------------

    private fun bearer(token: String) = "Bearer $token"

    /**
     * Ejecuta una llamada y convierte cualquier desenlace en un
     * ResultadoRemoto: respuesta buena, error del servidor, o falta de
     * conexion. IOException cubre sin internet, DNS, tiempo agotado y
     * conexion rechazada.
     */
    private suspend fun <T> llamar(peticion: suspend () -> Response<T>): ResultadoRemoto<T> =
        try {
            val respuesta = peticion()
            val cuerpo = respuesta.body()
            if (respuesta.isSuccessful && cuerpo != null) ResultadoRemoto.Exito(cuerpo)
            else ResultadoRemoto.Fallo(mensajeDe(respuesta), respuesta.code())
        } catch (e: IOException) {
            ResultadoRemoto.Fallo(SIN_CONEXION)
        } catch (e: JsonParseException) {
            ResultadoRemoto.Fallo("El servidor respondio algo inesperado. Intenta de nuevo.")
        }

    /**
     * Saca el texto del error. El servidor siempre responde
     * {"error": "..."}; si no viene asi (una pagina HTML de un proxy,
     * por ejemplo) se usa un mensaje segun el codigo.
     */
    private fun mensajeDe(respuesta: Response<*>): String {
        val texto = try {
            respuesta.errorBody()?.string()
        } catch (e: IOException) {
            null
        }
        val detalle = try {
            Gson().fromJson(texto, ErrorApi::class.java)?.error
        } catch (e: JsonParseException) {
            null
        }
        return detalle?.takeIf { it.isNotBlank() } ?: when (respuesta.code()) {
            401 -> "Usuario o contraseña incorrectos, o la sesion vencio."
            403 -> "No tienes permiso para hacer esto."
            404 -> "No se encontro lo que buscabas."
            in 500..599 -> "El servidor tuvo un problema. Intenta mas tarde."
            else -> "Error ${respuesta.code()}"
        }
    }

    companion object {
        const val SIN_CONEXION =
            "No hay conexion con el servidor. Revisa tu internet e intenta de nuevo."
    }
}
