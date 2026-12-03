package cl.duoc.costostock.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.costostock.data.PreferenciasManager
import cl.duoc.costostock.data.ProveedorRepository
import cl.duoc.costostock.data.ResultadoRemoto
import cl.duoc.costostock.data.SesionProveedor
import cl.duoc.costostock.network.ProveedorResponse
import cl.duoc.costostock.utilsproveedor.validarTelefono
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Datos de la empresa del proveedor: mostrar su nombre y editarlos.
 *
 * El nombre que se ve en el perfil sale de la sesion guardada en el
 * telefono. Al editar, se pide el estado actual al servidor, se envian los
 * cambios con el token, y solo si el servidor acepta se actualiza el nombre
 * guardado. El RUT es la identidad del proveedor y no se puede cambiar.
 */
class EmpresaViewModel(
    private val repositorio: ProveedorRepository,
    private val preferencias: PreferenciasManager
) : ViewModel() {

    /** La sesion del proveedor, o null si no ha iniciado sesion. */
    val sesion: StateFlow<SesionProveedor?> =
        preferencias.sesionProveedor.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private val _datos = MutableStateFlow<ProveedorResponse?>(null)
    /** Los datos tal como estan en el servidor; null mientras no se han cargado. */
    val datos: StateFlow<ProveedorResponse?> = _datos

    private val _ocupado = MutableStateFlow(false)
    val ocupado: StateFlow<Boolean> = _ocupado

    private val _error = MutableStateFlow("")
    val error: StateFlow<String> = _error

    /** Pasa a true cuando el servidor acepto los cambios; el dialogo se cierra. */
    private val _guardado = MutableStateFlow(false)
    val guardado: StateFlow<Boolean> = _guardado

    /** Pide los datos actuales para rellenar el formulario. */
    fun cargarDatos() {
        viewModelScope.launch {
            val sesionActual = preferencias.obtenerSesionProveedor()
            if (sesionActual == null) {
                _error.value = MENSAJE_SIN_SESION
                return@launch
            }
            _ocupado.value = true
            _error.value = ""
            when (val resultado = repositorio.perfil(sesionActual.rut, sesionActual.token)) {
                is ResultadoRemoto.Exito -> _datos.value = resultado.dato
                is ResultadoRemoto.Fallo -> _error.value = resultado.mensaje
            }
            _ocupado.value = false
        }
    }

    fun guardar(razonSocial: String, giro: String, comuna: String, telefono: String) {
        val problema = validar(razonSocial, giro, comuna, telefono)
        if (problema != null) {
            _error.value = problema
            return
        }

        viewModelScope.launch {
            val sesionActual = preferencias.obtenerSesionProveedor()
            if (sesionActual == null) {
                _error.value = MENSAJE_SIN_SESION
                return@launch
            }
            _ocupado.value = true
            _error.value = ""
            val resultado = repositorio.actualizarPerfil(
                sesionActual.rut, sesionActual.token, razonSocial, giro, comuna, telefono
            )
            when (resultado) {
                is ResultadoRemoto.Exito -> {
                    // Solo ahora, con el servidor ya actualizado, cambia el nombre del perfil.
                    preferencias.actualizarNombreProveedor(resultado.dato.razonSocial)
                    _datos.value = resultado.dato
                    _guardado.value = true
                }
                is ResultadoRemoto.Fallo -> _error.value = resultado.mensaje
            }
            _ocupado.value = false
        }
    }

    /** La pantalla lo llama al cerrar el dialogo, para que no quede un error viejo. */
    fun limpiar() {
        _error.value = ""
        _guardado.value = false
    }

    internal fun validar(razonSocial: String, giro: String, comuna: String, telefono: String): String? = when {
        razonSocial.isBlank() || giro.isBlank() || comuna.isBlank() || telefono.isBlank() ->
            "Todos los campos son obligatorios"
        validarTelefono(telefono) == null -> "El teléfono debe tener 9 dígitos y partir con 9"
        else -> null
    }

    companion object {
        const val MENSAJE_SIN_SESION = "Inicia sesion como proveedor para editar los datos de tu empresa."
    }
}
