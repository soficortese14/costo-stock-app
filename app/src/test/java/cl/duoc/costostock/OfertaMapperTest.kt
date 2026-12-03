package cl.duoc.costostock

import cl.duoc.costostock.data.aEntidad
import cl.duoc.costostock.data.aRequest
import cl.duoc.costostock.data.room.OfertaEntity
import cl.duoc.costostock.network.OfertaRemota
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas de la traduccion entre la oferta del servidor y la de Room.
 *
 * Lo que importa aqui son las dos decisiones de diseno: el id del
 * servidor nunca se usa como clave local (iria a chocar con las ofertas
 * de demostracion) y las fotos del telefono no viajan al servidor.
 */
class OfertaMapperTest {

    private fun remota(imagen: String? = "https://img.cl/pan.jpg") = OfertaRemota(
        id = 42L,
        proveedorRut = "123456785",
        titulo = "Pan integral x6",
        descripcion = "Excedente del dia",
        categoria = "Panaderia",
        precioOriginal = 4_000,
        precioOferta = 1_500,
        stockActual = 10,
        finVigencia = 1_893_456_000_000L,
        comercio = "Panaderia Don Pepe",
        direccion = "Av. Brasil 100",
        comuna = "Valparaiso",
        latitud = -33.0458,
        longitud = -71.6197,
        pesoKg = 1.2,
        imagenUrl = imagen
    )

    private fun local(imagen: String) = OfertaEntity(
        id = 5L,
        titulo = "Pan integral x6",
        descripcion = "Excedente del dia",
        categoria = "Panaderia",
        precioOriginal = 4_000,
        precioOferta = 1_500,
        stockActual = 10,
        finVigencia = 1_893_456_000_000L,
        comercio = "Panaderia Don Pepe",
        direccion = "Av. Brasil 100",
        comuna = "Valparaiso",
        latitud = -33.0458,
        longitud = -71.6197,
        pesoKg = 1.2,
        imagenUrl = imagen
    )

    @Test
    fun `el id del servidor va en idRemoto y no como clave local`() {
        val entidad = remota().aEntidad()

        assertEquals(0L, entidad.id)           // Room genera el suyo
        assertEquals(42L, entidad.idRemoto)
        assertEquals("123456785", entidad.proveedorRut)
    }

    @Test
    fun `al actualizar una fila existente se conserva su id local`() {
        val entidad = remota().aEntidad(idLocal = 5L)

        assertEquals(5L, entidad.id)
        assertEquals(42L, entidad.idRemoto)
    }

    @Test
    fun `los datos de la oferta se copian completos`() {
        val entidad = remota().aEntidad()

        assertEquals("Pan integral x6", entidad.titulo)
        assertEquals(4_000, entidad.precioOriginal)
        assertEquals(1_500, entidad.precioOferta)
        assertEquals(10, entidad.stockActual)
        assertEquals(1_893_456_000_000L, entidad.finVigencia)
        assertEquals(-33.0458, entidad.latitud, 0.0)
        assertEquals(1.2, entidad.pesoKg, 0.0)
    }

    @Test
    fun `si el servidor no trae foto se conserva la del telefono`() {
        val sinFoto = remota(imagen = "").aEntidad(imagenLocal = "file:///data/foto.jpg")
        val nula = remota(imagen = null).aEntidad(imagenLocal = "file:///data/foto.jpg")

        assertEquals("file:///data/foto.jpg", sinFoto.imagenUrl)
        assertEquals("file:///data/foto.jpg", nula.imagenUrl)
    }

    @Test
    fun `si el servidor trae una foto http esa gana`() {
        val entidad = remota().aEntidad(imagenLocal = "file:///data/foto.jpg")

        assertEquals("https://img.cl/pan.jpg", entidad.imagenUrl)
    }

    @Test
    fun `una foto http viaja al servidor`() {
        assertEquals(
            "https://img.cl/pan.jpg",
            local("https://img.cl/pan.jpg").aRequest().imagenUrl
        )
    }

    @Test
    fun `una foto del telefono no viaja al servidor`() {
        assertEquals("", local("file:///data/foto.jpg").aRequest().imagenUrl)
        assertEquals("", local("content://media/42").aRequest().imagenUrl)
        assertEquals("", local("").aRequest().imagenUrl)
    }

    @Test
    fun `el request lleva todos los datos de la oferta`() {
        val request = local("").aRequest()

        assertEquals("Pan integral x6", request.titulo)
        assertEquals(4_000, request.precioOriginal)
        assertEquals(1_500, request.precioOferta)
        assertEquals("Valparaiso", request.comuna)
        assertEquals(-71.6197, request.longitud, 0.0)
    }

    @Test
    fun `una oferta de demostracion no tiene vinculo con el servidor`() {
        val demo = local("")

        assertNull(demo.idRemoto)
        assertEquals("", demo.proveedorRut)
    }
}
