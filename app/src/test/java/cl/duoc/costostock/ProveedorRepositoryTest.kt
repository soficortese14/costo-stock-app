package cl.duoc.costostock

import cl.duoc.costostock.data.ProveedorRepository
import cl.duoc.costostock.data.ResultadoRemoto
import cl.duoc.costostock.network.ActualizarProveedorRequest
import cl.duoc.costostock.network.LoginProveedorResponse
import cl.duoc.costostock.network.OfertaRemota
import cl.duoc.costostock.network.ProveedorAPI
import cl.duoc.costostock.network.ProveedorResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * Pruebas de ProveedorRepository.
 *
 * QUE SE PRUEBA: la traduccion de lo que pasa en la red a algo que la
 * app entiende -- exito, error con el mensaje del servidor, o falta de
 * conexion -- y que el token viaje como "Bearer ...".
 *
 * QUE SE MOCKEA: ProveedorAPI, la interfaz de Retrofit. Asi no hace
 * falta red ni servidor: la prueba decide que responderia AWS en cada
 * caso, incluidos los malos (sin internet, 401, 409, HTML de un proxy).
 */
class ProveedorRepositoryTest {

    private lateinit var api: ProveedorAPI
    private lateinit var repositorio: ProveedorRepository

    @Before
    fun preparar() {
        api = mockk()
        repositorio = ProveedorRepository(api)
    }

    private fun <T> errorJson(codigo: Int, cuerpo: String): Response<T> =
        Response.error(codigo, cuerpo.toResponseBody("application/json".toMediaType()))

    private fun proveedor() =
        ProveedorResponse("123456785", "Panaderia Don Pepe", "Panaderia", "Valparaiso", "+56912345678")

    // ---------------- Login ----------------

    @Test
    fun `login exitoso devuelve el token y el proveedor`() = runTest {
        coEvery { api.login(any()) } returns
            Response.success(LoginProveedorResponse("token-abc", proveedor()))

        val r = repositorio.login("12.345.678-5", "Clave123")

        assertTrue(r is ResultadoRemoto.Exito)
        val dato = (r as ResultadoRemoto.Exito).dato
        assertEquals("token-abc", dato.token)
        assertEquals("Panaderia Don Pepe", dato.proveedor.razonSocial)
    }

    @Test
    fun `login con clave incorrecta devuelve el mensaje del servidor y el 401`() = runTest {
        coEvery { api.login(any()) } returns
            errorJson(401, """{"error":"Usuario o contrasena incorrectos."}""")

        val r = repositorio.login("12.345.678-5", "mala")

        assertTrue(r is ResultadoRemoto.Fallo)
        val fallo = r as ResultadoRemoto.Fallo
        assertEquals("Usuario o contrasena incorrectos.", fallo.mensaje)
        assertEquals(401, fallo.codigo)
        assertTrue(fallo.sesionVencida)
    }

    @Test
    fun `el login envia el RUT sin espacios sobrantes`() = runTest {
        coEvery { api.login(any()) } returns
            Response.success(LoginProveedorResponse("t", proveedor()))

        repositorio.login("  12.345.678-5  ", "Clave123")

        coVerify { api.login(match { it.rut == "12.345.678-5" && it.password == "Clave123" }) }
    }

    // ---------------- Registro ----------------

    @Test
    fun `registrar un RUT repetido devuelve el 409 con el mensaje del servidor`() = runTest {
        coEvery { api.registrar(any()) } returns
            errorJson(409, """{"error":"Ya existe un proveedor registrado con ese RUT."}""")

        val r = repositorio.registrar("12.345.678-5", "Clave123", "Pepe", "Panaderia", "Valparaiso", "+56912345678")

        val fallo = r as ResultadoRemoto.Fallo
        assertEquals(409, fallo.codigo)
        assertEquals("Ya existe un proveedor registrado con ese RUT.", fallo.mensaje)
        assertFalse(fallo.sesionVencida)
    }

    @Test
    fun `registrar exitoso devuelve el proveedor creado`() = runTest {
        coEvery { api.registrar(any()) } returns Response.success(201, proveedor())

        val r = repositorio.registrar("12.345.678-5", "Clave123", " Pepe ", "Panaderia", "Valparaiso", "+56912345678")

        assertEquals(proveedor(), (r as ResultadoRemoto.Exito).dato)
        // Los textos se envian recortados
        coVerify { api.registrar(match { it.razonSocial == "Pepe" }) }
    }

    // ---------------- Errores de red ----------------

    @Test
    fun `sin conexion devuelve el aviso y no un codigo HTTP`() = runTest {
        coEvery { api.login(any()) } throws IOException("timeout")

        val r = repositorio.login("12.345.678-5", "Clave123")

        val fallo = r as ResultadoRemoto.Fallo
        assertEquals(ProveedorRepository.SIN_CONEXION, fallo.mensaje)
        assertNull(fallo.codigo)
    }

    @Test
    fun `un error 500 con HTML en vez de JSON usa un mensaje generico`() = runTest {
        coEvery { api.catalogo() } returns Response.error(
            500, "<html>Bad gateway</html>".toResponseBody("text/html".toMediaType())
        )

        val fallo = repositorio.catalogo() as ResultadoRemoto.Fallo

        assertEquals(500, fallo.codigo)
        assertEquals("El servidor tuvo un problema. Intenta mas tarde.", fallo.mensaje)
    }

    // ---------------- Ofertas ----------------

    @Test
    fun `las ofertas del proveedor se piden con el token como Bearer`() = runTest {
        coEvery { api.misOfertas(any(), any()) } returns Response.success(emptyList<OfertaRemota>())

        val r = repositorio.misOfertas("123456785", "token-abc")

        assertTrue(r is ResultadoRemoto.Exito)
        coVerify { api.misOfertas("123456785", "Bearer token-abc") }
    }

    @Test
    fun `eliminar una oferta con respuesta 204 sin cuerpo cuenta como exito`() = runTest {
        // El servidor responde 204 y Retrofit entrega body = null
        coEvery { api.eliminarOferta(any(), any(), any()) } returns Response.success<Unit>(204, null)

        val r = repositorio.eliminarOferta("123456785", "token-abc", 7L)

        assertTrue(r is ResultadoRemoto.Exito)
        coVerify { api.eliminarOferta("123456785", 7L, "Bearer token-abc") }
    }

    @Test
    fun `eliminar la oferta de otro proveedor devuelve el 404`() = runTest {
        coEvery { api.eliminarOferta(any(), any(), any()) } returns
            Response.error(404, """{"error":"Oferta no encontrada."}""".toResponseBody("application/json".toMediaType()))

        val fallo = repositorio.eliminarOferta("123456785", "token-abc", 99L) as ResultadoRemoto.Fallo

        assertEquals(404, fallo.codigo)
        assertEquals("Oferta no encontrada.", fallo.mensaje)
    }

    @Test
    fun `una sesion vencida al pedir ofertas se detecta por el 401`() = runTest {
        coEvery { api.misOfertas(any(), any()) } returns
            errorJson(401, """{"error":"Sesion invalida o vencida. Inicia sesion de nuevo."}""")

        val fallo = repositorio.misOfertas("123456785", "viejo") as ResultadoRemoto.Fallo

        assertTrue(fallo.sesionVencida)
    }

    // ---------------- Datos de la empresa ----------------

    @Test
    fun `pedir el perfil envia el token como Bearer`() = runTest {
        coEvery { api.perfil(any(), any()) } returns Response.success(proveedor())

        val r = repositorio.perfil("123456785", "token-abc")

        assertTrue(r is ResultadoRemoto.Exito)
        coVerify { api.perfil("123456785", "Bearer token-abc") }
    }

    @Test
    fun `actualizar el perfil limpia los espacios y devuelve los datos nuevos`() = runTest {
        val nuevo = ProveedorResponse("123456785", "Panaderia Nueva", "Panaderia", "Vina del Mar", "+56912345678")
        coEvery { api.actualizarPerfil(any(), any(), any()) } returns Response.success(nuevo)

        val r = repositorio.actualizarPerfil(
            "123456785", "token-abc", "  Panaderia Nueva  ", "Panaderia", "Vina del Mar", "+56912345678"
        ) as ResultadoRemoto.Exito

        assertEquals("Panaderia Nueva", r.dato.razonSocial)
        coVerify {
            api.actualizarPerfil(
                "123456785",
                "Bearer token-abc",
                ActualizarProveedorRequest("Panaderia Nueva", "Panaderia", "Vina del Mar", "+56912345678")
            )
        }
    }

    @Test
    fun `actualizar el perfil de otro RUT devuelve el 403 del servidor`() = runTest {
        coEvery { api.actualizarPerfil(any(), any(), any()) } returns
            errorJson(403, """{"error":"No puedes acceder a los datos de otro proveedor."}""")

        val fallo = repositorio.actualizarPerfil(
            "999999999", "token-abc", "X", "Y", "Z", "+56912345678"
        ) as ResultadoRemoto.Fallo

        assertEquals(403, fallo.codigo)
        assertEquals("No puedes acceder a los datos de otro proveedor.", fallo.mensaje)
    }
}
