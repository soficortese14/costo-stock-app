package cl.duoc.costostock.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.costostock.data.PreferenciasManager
import cl.duoc.costostock.data.ProveedorRepository
import cl.duoc.costostock.data.ResultadoRemoto
import cl.duoc.costostock.data.SesionProveedor
import cl.duoc.costostock.utilsproveedor.validarRUT
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Login del proveedor contra el servidor en AWS.
 *
 * Valida lo basico en el telefono (campos vacios, formato de RUT) para
 * no gastar una peticion en errores evidentes. La contrasena la
 * verifica el servidor, que compara contra el hash guardado en RDS.
 *
 * Recibe el repositorio y las preferencias por constructor, no los crea:
 * asi las pruebas unitarias le pasan dobles de MockK y no necesitan red.
 */
class LoginProveedorViewModel(
    private val repositorio: ProveedorRepository,
    private val preferencias: PreferenciasManager
) : ViewModel() {

    private val _error = MutableStateFlow("")
    val error: StateFlow<String> = _error

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando

    /** Pasa a true cuando la sesion quedo guardada; la pantalla navega. */
    private val _loginExitoso = MutableStateFlow(false)
    val loginExitoso: StateFlow<Boolean> = _loginExitoso

    fun iniciarSesion(rut: String, password: String) {
        val problema = validar(rut, password)
        if (problema != null) {
            _error.value = problema
            return
        }

        viewModelScope.launch {
            _cargando.value = true
            _error.value = ""

            when (val resultado = repositorio.login(rut, password)) {
                is ResultadoRemoto.Exito -> {
                    val respuesta = resultado.dato
                    preferencias.guardarSesionProveedor(
                        SesionProveedor(
                            rut = respuesta.proveedor.rut,
                            token = respuesta.token,
                            razonSocial = respuesta.proveedor.razonSocial
                        )
                    )
                    _loginExitoso.value = true
                }
                is ResultadoRemoto.Fallo -> _error.value = resultado.mensaje
            }

            _cargando.value = false
        }
    }

    /** La pantalla lo llama despues de navegar, para no repetir la navegacion al volver. */
    fun consumirLoginExitoso() {
        _loginExitoso.value = false
    }

    /** Revisa los datos antes de llamar al servidor. null = todo bien. */
    internal fun validar(rut: String, password: String): String? = when {
        rut.isBlank() || password.isBlank() -> "Debe ingresar usuario y contraseña."
        !validarRUT(rut) -> "El formato de RUT NO es válido."
        else -> null
    }
}
