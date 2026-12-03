package cl.duoc.costostock.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Contrato del microservicio de proveedores.
 *
 * Las rutas de ofertas del proveedor exigen el token del login en el
 * encabezado Authorization ("Bearer ..."). El catalogo publico no.
 */
interface ProveedorAPI {

    @POST("api/proveedores/registro")
    suspend fun registrar(@Body request: RegistroProveedorRequest): Response<ProveedorResponse>

    @POST("api/proveedores/login")
    suspend fun login(@Body request: LoginProveedorRequest): Response<LoginProveedorResponse>

    @GET("api/proveedores/{rut}")
    suspend fun perfil(
        @Path("rut") rut: String,
        @Header("Authorization") autorizacion: String
    ): Response<ProveedorResponse>

    @PUT("api/proveedores/{rut}")
    suspend fun actualizarPerfil(
        @Path("rut") rut: String,
        @Header("Authorization") autorizacion: String,
        @Body datos: ActualizarProveedorRequest
    ): Response<ProveedorResponse>

    @GET("api/proveedores/{rut}/ofertas")
    suspend fun misOfertas(
        @Path("rut") rut: String,
        @Header("Authorization") autorizacion: String
    ): Response<List<OfertaRemota>>

    @POST("api/proveedores/{rut}/ofertas")
    suspend fun crearOferta(
        @Path("rut") rut: String,
        @Header("Authorization") autorizacion: String,
        @Body oferta: OfertaRequest
    ): Response<OfertaRemota>

    @PUT("api/proveedores/{rut}/ofertas/{id}")
    suspend fun actualizarOferta(
        @Path("rut") rut: String,
        @Path("id") id: Long,
        @Header("Authorization") autorizacion: String,
        @Body oferta: OfertaRequest
    ): Response<OfertaRemota>

    @DELETE("api/proveedores/{rut}/ofertas/{id}")
    suspend fun eliminarOferta(
        @Path("rut") rut: String,
        @Path("id") id: Long,
        @Header("Authorization") autorizacion: String
    ): Response<Unit>

    /** Catalogo publico que ve el comprador. No requiere sesion. */
    @GET("api/ofertas")
    suspend fun catalogo(): Response<List<OfertaRemota>>
}
