package cl.duoc.costostock

import cl.duoc.costostock.data.PreferenciasManager
import cl.duoc.costostock.data.ProveedorRepository
import cl.duoc.costostock.data.ResultadoRemoto
import cl.duoc.costostock.data.SesionProveedor
import cl.duoc.costostock.network.LoginProveedorResponse
import cl.duoc.costostock.network.ProveedorResponse
import cl.duoc.costostock.ui.viewmodel.LoginProveedorViewModel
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas del login de proveedor.
 *
 * QUE SE PRUEBA: las decisiones del ViewModel -- no molestar al
 * servidor con datos evidentemente malos, guardar la sesion solo si el
 * login funciono, y mostrar el mensaje del servidor si fallo.
 *
 * QUE SE MOCKEA: el repositorio (la red) y PreferenciasManager (el
 * DataStore, que necesita Android).
 *
 * UnconfinedTestDispatcher reemplaza al hilo principal: asi
 * viewModelScope.launch se ejecuta de inmediato, sin esperas.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LoginProveedorViewModelTest {

    private lateinit var repositorio: ProveedorRepository
    private lateinit var preferencias: PreferenciasManager
    private lateinit var viewModel: LoginProveedorViewModel

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repositorio = mockk()
        preferencias = mockk(relaxed = true)
        viewModel = LoginProveedorViewModel(repositorio, preferencias)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun loginOk() = LoginProveedorResponse(
        token = "token-abc",
        proveedor = ProveedorResponse(
            "123456785", "Panaderia Don Pepe", "Panaderia", "Valparaiso", "+56912345678"
        )
    )

    @Test
    fun `campos vacios muestran error y no llaman al servidor`() {
        viewModel.iniciarSesion("", "")

        assertEquals("Debe ingresar usuario y contraseña.", viewModel.error.value)
        coVerify(exactly = 0) { repositorio.login(any(), any()) }
    }

    @Test
    fun `un RUT con formato invalido muestra error y no llama al servidor`() {
        viewModel.iniciarSesion("12.345.678-9", "Clave123")

        assertEquals("El formato de RUT NO es válido.", viewModel.error.value)
        coVerify(exactly = 0) { repositorio.login(any(), any()) }
    }

    @Test
    fun `un login exitoso guarda la sesion con el token y marca el exito`() {
        coEvery { repositorio.login(any(), any()) } returns ResultadoRemoto.Exito(loginOk())

        viewModel.iniciarSesion("12.345.678-5", "Clave123")

        coVerify {
            preferencias.guardarSesionProveedor(
                SesionProveedor("123456785", "token-abc", "Panaderia Don Pepe")
            )
        }
        assertTrue(viewModel.loginExitoso.value)
        assertEquals("", viewModel.error.value)
        assertFalse(viewModel.cargando.value)
    }

    @Test
    fun `un login rechazado muestra el mensaje del servidor y no guarda sesion`() {
        coEvery { repositorio.login(any(), any()) } returns
            ResultadoRemoto.Fallo("Usuario o contrasena incorrectos.", 401)

        viewModel.iniciarSesion("12.345.678-5", "mala")

        assertEquals("Usuario o contrasena incorrectos.", viewModel.error.value)
        assertFalse(viewModel.loginExitoso.value)
        assertFalse(viewModel.cargando.value)
        coVerify(exactly = 0) { preferencias.guardarSesionProveedor(any()) }
    }

    @Test
    fun `sin conexion se avisa y el boton vuelve a quedar habilitado`() {
        coEvery { repositorio.login(any(), any()) } returns
            ResultadoRemoto.Fallo(ProveedorRepository.SIN_CONEXION)

        viewModel.iniciarSesion("12.345.678-5", "Clave123")

        assertEquals(ProveedorRepository.SIN_CONEXION, viewModel.error.value)
        assertFalse(viewModel.cargando.value)
    }

    @Test
    fun `un error anterior se borra al intentar de nuevo`() {
        coEvery { repositorio.login(any(), any()) } returns
            ResultadoRemoto.Fallo("Usuario o contrasena incorrectos.", 401)
        viewModel.iniciarSesion("12.345.678-5", "mala")

        coEvery { repositorio.login(any(), any()) } returns ResultadoRemoto.Exito(loginOk())
        viewModel.iniciarSesion("12.345.678-5", "Clave123")

        assertEquals("", viewModel.error.value)
    }

    @Test
    fun `consumir el exito evita repetir la navegacion`() {
        coEvery { repositorio.login(any(), any()) } returns ResultadoRemoto.Exito(loginOk())
        viewModel.iniciarSesion("12.345.678-5", "Clave123")

        viewModel.consumirLoginExitoso()

        assertFalse(viewModel.loginExitoso.value)
    }
}
