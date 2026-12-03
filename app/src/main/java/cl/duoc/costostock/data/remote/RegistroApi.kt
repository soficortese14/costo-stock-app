package cl.duoc.costostock.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

data class RegistroCompradorRequest(
    val nombre: String,
    val email: String,
    val numero: String,
    val password: String,
    val aceptoTerminos: Boolean
)

data class CompradorResponse(
    val id: Long?,
    val nombre: String?,
    val email: String?,
    val numero: String?
)

data class RegistroProveedorRequest(
    val rut: String,
    val nombre: String,
    val email: String,
    val password: String,
    val razonSocial: String,
    val giro: String,
    val comuna: String,
    val telefono: String
)

data class ProveedorResponse(
    val id: Long?,
    val rut: String?,
    val nombre: String?,
    val email: String?,
    val razonSocial: String?,
    val giro: String?,
    val comuna: String?,
    val telefono: String?
)

interface RegistroApi {
    @POST("api/v1/registro/comprador")
    suspend fun registrarComprador(
        @Body request: RegistroCompradorRequest
    ): Response<CompradorResponse>

    @POST("api/v1/registro/proveedor")
    suspend fun registrarProveedor(
        @Body request: RegistroProveedorRequest
    ): Response<ProveedorResponse>
}
