package cl.duoc.costostock

import cl.duoc.costostock.data.ProveedorRepository
import cl.duoc.costostock.data.ResultadoRemoto
import cl.duoc.costostock.network.ProveedorResponse
import cl.duoc.costostock.ui.viewmodel.RegistroProveedorViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas del registro de proveedor.
 *
 * QUE SE PRUEBA: cada regla de validacion del formulario, y que al
 * servidor solo llegue un formulario correcto, con el telefono ya
 * normalizado a +569XXXXXXXX.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RegistroProveedorViewModelTest {

    private lateinit var repositorio: ProveedorRepository
    private lateinit var viewModel: RegistroProveedorViewModel

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repositorio = mockk()
        viewModel = RegistroProveedorViewModel(repositorio)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    /** Un formulario valido; cada prueba cambia solo el campo que le interesa. */
    private fun registrar(
        rut: String = "12.345.678-5",
        password: String = "Clave123",
        confirmar: String = "Clave123",
        razonSocial: String = "Panaderia Don Pepe",
        giro: String = "Panaderia",
        comuna: String = "Valparaiso",
        telefono: String = "912345678"
    ) = viewModel.registrar(rut, password, confirmar, razonSocial, giro, comuna, telefono)

    // ---------------- Validaciones (no llegan al servidor) ----------------

    @Test
    fun `un campo vacio impide el registro`() {
        registrar(giro = "")

        assertEquals("Todos los campos son obligatorios", viewModel.error.value)
        coVerify(exactly = 0) { repositorio.registrar(any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `un RUT invalido impide el registro`() {
        registrar(rut = "12.345.678-9")

        assertEquals("El formato de RUT NO es válido", viewModel.error.value)
    }

    @Test
    fun `una contrasena de menos de 6 caracteres impide el registro`() {
        registrar(password = "abc12", confirmar = "abc12")

        assertEquals("La contraseña debe tener al menos 6 caracteres", viewModel.error.value)
    }

    @Test
    fun `contrasenas distintas impiden el registro`() {
        registrar(confirmar = "Otra1234")

        assertEquals("Las contraseñas no coinciden", viewModel.error.value)
    }

    @Test
    fun `un telefono que no parte con 9 impide el registro`() {
        registrar(telefono = "812345678")

        assertEquals("El teléfono debe tener 9 dígitos y partir con 9", viewModel.error.value)
    }

    @Test
    fun `validar devuelve null cuando el formulario es correcto`() {
        assertNull(
            viewModel.validar(
                "12.345.678-5", "Clave123", "Clave123",
                "Panaderia Don Pepe", "Panaderia", "Valparaiso", "912345678"
            )
        )
    }

    // ---------------- Envio al servidor ----------------

    @Test
    fun `un registro valido llega al servidor con el telefono normalizado`() {
        coEvery { repositorio.registrar(any(), any(), any(), any(), any(), any()) } returns
            ResultadoRemoto.Exito(
                ProveedorResponse("123456785", "Panaderia Don Pepe", "Panaderia", "Valparaiso", "+56912345678")
            )

        registrar(telefono = "912345678")

        coVerify {
            repositorio.registrar(
                rut = "12.345.678-5",
                password = "Clave123",
                razonSocial = "Panaderia Don Pepe",
                giro = "Panaderia",
                comuna = "Valparaiso",
                telefono = "+56912345678"
            )
        }
        assertTrue(viewModel.registroExitoso.value)
        assertEquals("", viewModel.error.value)
        assertFalse(viewModel.cargando.value)
    }

    @Test
    fun `un RUT ya registrado muestra el mensaje del servidor`() {
        coEvery { repositorio.registrar(any(), any(), any(), any(), any(), any()) } returns
            ResultadoRemoto.Fallo("Ya existe un proveedor registrado con ese RUT.", 409)

        registrar()

        assertEquals("Ya existe un proveedor registrado con ese RUT.", viewModel.error.value)
        assertFalse(viewModel.registroExitoso.value)
        assertFalse(viewModel.cargando.value)
    }

    @Test
    fun `consumir el exito evita repetir la navegacion`() {
        coEvery { repositorio.registrar(any(), any(), any(), any(), any(), any()) } returns
            ResultadoRemoto.Exito(
                ProveedorResponse("123456785", "Panaderia Don Pepe", "Panaderia", "Valparaiso", "+56912345678")
            )
        registrar()

        viewModel.consumirRegistroExitoso()

        assertFalse(viewModel.registroExitoso.value)
    }
}
