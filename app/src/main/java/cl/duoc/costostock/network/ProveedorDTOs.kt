package cl.duoc.costostock.network

/*
 * Los JSON que viajan entre la app y el microservicio de proveedores
 * (backend-proveedores, en AWS). Los nombres de los campos son los mismos
 * que usa el servidor, porque Gson los mapea por nombre.
 */

data class RegistroProveedorRequest(
    val rut: String,
    val password: String,
    val razonSocial: String,
    val giro: String,
    val comuna: String,
    val telefono: String
)

data class LoginProveedorRequest(
    val rut: String,
    val password: String
)

/** El proveedor tal como lo devuelve el servidor. Nunca trae la contrasena. */
data class ProveedorResponse(
    val rut: String,
    val razonSocial: String,
    val giro: String,
    val comuna: String,
    val telefono: String
)

/** Datos de la empresa que se pueden editar. El RUT y la contrasena no cambian por aqui. */
data class ActualizarProveedorRequest(
    val razonSocial: String,
    val giro: String,
    val comuna: String,
    val telefono: String
)

/** Respuesta del login: el token de sesion y los datos del proveedor. */
data class LoginProveedorResponse(
    val token: String,
    val proveedor: ProveedorResponse
)

/** Cuerpo para publicar o editar una oferta. */
data class OfertaRequest(
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val precioOriginal: Int,
    val precioOferta: Int,
    val stockActual: Int,
    val finVigencia: Long,
    val comercio: String,
    val direccion: String,
    val comuna: String,
    val latitud: Double,
    val longitud: Double,
    val pesoKg: Double,
    val imagenUrl: String
)

/** Una oferta tal como la guarda el servidor. */
data class OfertaRemota(
    val id: Long,
    val proveedorRut: String,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val precioOriginal: Int,
    val precioOferta: Int,
    val stockActual: Int,
    val finVigencia: Long,
    val comercio: String,
    val direccion: String,
    val comuna: String,
    val latitud: Double,
    val longitud: Double,
    val pesoKg: Double,
    val imagenUrl: String? = null,
    val descuento: Int = 0,
    val distanciaKm: Double? = null
)

/** Formato de error del servidor: {"error": "mensaje"}. */
data class ErrorApi(val error: String? = null)
