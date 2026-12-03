package cl.duoc.costostock

import cl.duoc.costostock.utilsproveedor.validarRUT
import cl.duoc.costostock.utilsproveedor.validarTelefono
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de las validaciones del modulo proveedor.
 *
 * Son las mismas reglas que aplica el servidor (ValidacionesChile en
 * backend-proveedores): si divergen, la app aceptaria datos que el
 * servidor rechaza. Los RUT de ejemplo se calcularon con modulo 11.
 */
class ValidacionesProveedorTest {

    // ---------------- RUT ----------------

    @Test
    fun `un RUT valido con puntos y guion se acepta`() {
        assertTrue(validarRUT("12.345.678-5"))
    }

    @Test
    fun `un RUT valido sin formato se acepta`() {
        assertTrue(validarRUT("123456785"))
    }

    @Test
    fun `un RUT con digito verificador K se acepta en mayuscula y minuscula`() {
        assertTrue(validarRUT("10.000.013-K"))
        assertTrue(validarRUT("10.000.013-k"))
    }

    @Test
    fun `un RUT con digito verificador incorrecto se rechaza`() {
        assertFalse(validarRUT("12.345.678-9"))
    }

    @Test
    fun `un RUT vacio o con letras se rechaza`() {
        assertFalse(validarRUT(""))
        assertFalse(validarRUT("abcdefgh-1"))
    }

    @Test
    fun `un RUT demasiado corto se rechaza`() {
        assertFalse(validarRUT("1-9"))
    }

    // ---------------- Telefono ----------------

    @Test
    fun `un celular de 9 digitos se normaliza con prefijo +56`() {
        assertEquals("+56912345678", validarTelefono("912345678"))
    }

    @Test
    fun `espacios guiones y prefijo +56 se ignoran`() {
        assertEquals("+56912345678", validarTelefono("+56 9 1234-5678"))
    }

    @Test
    fun `un telefono que no parte con 9 se rechaza`() {
        assertNull(validarTelefono("812345678"))
    }

    @Test
    fun `un telefono con largo incorrecto o letras se rechaza`() {
        assertNull(validarTelefono("91234567"))
        assertNull(validarTelefono("9123456789"))
        assertNull(validarTelefono("9abcdefgh"))
        assertNull(validarTelefono(""))
    }
}
