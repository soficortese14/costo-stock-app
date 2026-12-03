package cl.duoc.costostock

import cl.duoc.costostock.data.PreferenciasManager
import cl.duoc.costostock.data.ProveedorRepository
import cl.duoc.costostock.data.ResultadoRemoto
import cl.duoc.costostock.data.SesionProveedor
import cl.duoc.costostock.network.ProveedorResponse
import cl.duoc.costostock.ui.viewmodel.EmpresaViewModel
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas de la edicion de datos de la empresa.
 *
 * QUE SE PRUEBA: que el nombre guardado en el telefono solo cambie cuando
 * el servidor acepto la edicion, que no se llame al servidor con datos
 * evidentemente malos, y que los errores se muestren.
 *
 * QUE SE MOCKEA: el repositorio (la red) y PreferenciasManager (DataStore).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EmpresaViewModelTest {

    private lateinit var repositorio: ProveedorRepository
    private lateinit var preferencias: PreferenciasManager
    private lateinit var viewModel: EmpresaViewModel

    private val sesion = SesionProveedor("123456785", "token-abc", "Panaderia Don Pepe")

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repositorio = mockk()
        preferencias = mockk(relaxed = true)
        coEvery { preferencias.obtenerSesionProveedor() } returns sesion
        viewModel = EmpresaViewModel(repositorio, preferencias)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun proveedor(nombre: String = "Panaderia Don Pepe") =
        ProveedorResponse("123456785", nombre, "Panaderia", "Valparaiso", "+56912345678")

    @Test
    fun `cargar datos trae el perfil del servidor con el token de la sesion`() {
        coEvery { repositorio.perfil(any(), any()) } returns ResultadoRemoto.Exito(proveedor())

        viewModel.cargarDatos()

        coVerify { repositorio.perfil("123456785", "token-abc") }
        assertEquals("Panaderia Don Pepe", viewModel.datos.value?.razonSocial)
        assertFalse(viewModel.ocupado.value)
    }

    @Test
    fun `cargar datos sin sesion avisa y no llama al servidor`() {
        coEvery { preferencias.obtenerSesionProveedor() } returns null

        viewModel.cargarDatos()

        assertEquals(EmpresaViewModel.MENSAJE_SIN_SESION, viewModel.error.value)
        coVerify(exactly = 0) { repositorio.perfil(any(), any()) }
    }

    @Test
    fun `un guardado exitoso actualiza el nombre guardado en el telefono`() {
        coEvery { repositorio.actualizarPerfil(any(), any(), any(), any(), any(), any()) } returns
            ResultadoRemoto.Exito(proveedor("Panaderia Nueva"))

        viewModel.guardar("Panaderia Nueva", "Panaderia", "Valparaiso", "+56 9 1234 5678")

        coVerify { preferencias.actualizarNombreProveedor("Panaderia Nueva") }
        assertTrue(viewModel.guardado.value)
        assertEquals("", viewModel.error.value)
        assertNotNull(viewModel.datos.value)
    }

    @Test
    fun `si el servidor rechaza el cambio no se toca el nombre guardado`() {
        coEvery { repositorio.actualizarPerfil(any(), any(), any(), any(), any(), any()) } returns
            ResultadoRemoto.Fallo("Sesion invalida o vencida. Inicia sesion de nuevo.", 401)

        viewModel.guardar("Panaderia Nueva", "Panaderia", "Valparaiso", "+56 9 1234 5678")

        coVerify(exactly = 0) { preferencias.actualizarNombreProveedor(any()) }
        assertFalse(viewModel.guardado.value)
        assertEquals("Sesion invalida o vencida. Inicia sesion de nuevo.", viewModel.error.value)
        assertFalse(viewModel.ocupado.value)
    }

    @Test
    fun `un campo vacio muestra error y no llama al servidor`() {
        viewModel.guardar("", "Panaderia", "Valparaiso", "+56 9 1234 5678")

        assertEquals("Todos los campos son obligatorios", viewModel.error.value)
        coVerify(exactly = 0) {
            repositorio.actualizarPerfil(any(), any(), any(), any(), any(), any())
        }
    }

    @Test
    fun `un telefono invalido muestra error y no llama al servidor`() {
        viewModel.guardar("Panaderia Nueva", "Panaderia", "Valparaiso", "12345")

        assertEquals("El teléfono debe tener 9 dígitos y partir con 9", viewModel.error.value)
        coVerify(exactly = 0) {
            repositorio.actualizarPerfil(any(), any(), any(), any(), any(), any())
        }
    }

    @Test
    fun `limpiar borra el error y el aviso de guardado`() {
        viewModel.guardar("", "x", "y", "z")

        viewModel.limpiar()

        assertEquals("", viewModel.error.value)
        assertFalse(viewModel.guardado.value)
    }
}
