package cl.duoc.costostock.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.costostock.data.ProveedorRepository
import cl.duoc.costostock.data.ResultadoRemoto
import cl.duoc.costostock.utilsproveedor.validarRUT
import cl.duoc.costostock.utilsproveedor.validarTelefono
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Registro de un proveedor nuevo en el servidor.
 *
 * Las mismas reglas de RUT, telefono y largo de contrasena que aplica el
 * servidor se revisan primero aqui, para avisar al instante y sin gastar
 * una peticion. El servidor las vuelve a revisar: la app no es de fiar,
 * porque cualquiera puede llamar a la API sin usar la app.
 */
class RegistroProveedorViewModel(
    private val repositorio: ProveedorRepository
) : ViewModel() {

    private val _error = MutableStateFlow("")
    val error: StateFlow<String> = _error

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando

    private val _registroExitoso = MutableStateFlow(false)
    val registroExitoso: StateFlow<Boolean> = _registroExitoso

    fun registrar(
        rut: String,
        password: String,
        confirmarPassword: String,
        razonSocial: String,
        giro: String,
        comuna: String,
        telefono: String
    ) {
        val problema = validar(rut, password, confirmarPassword, razonSocial, giro, comuna, telefono)
        if (problema != null) {
            _error.value = problema
            return
        }

        viewModelScope.launch {
            _cargando.value = true
            _error.value = ""

            val resultado = repositorio.registrar(
                rut = rut,
                password = password,
                razonSocial = razonSocial,
                giro = giro,
                comuna = comuna,
                // validar() ya comprobo que el telefono es valido
                telefono = validarTelefono(telefono) ?: telefono
            )

            when (resultado) {
                is ResultadoRemoto.Exito -> _registroExitoso.value = true
                is ResultadoRemoto.Fallo -> _error.value = resultado.mensaje
            }

            _cargando.value = false
        }
    }

    fun consumirRegistroExitoso() {
        _registroExitoso.value = false
    }

    /** Revisa el formulario completo. null = todo bien. */
    internal fun validar(
        rut: String,
        password: String,
        confirmarPassword: String,
        razonSocial: String,
        giro: String,
        comuna: String,
        telefono: String
    ): String? = when {
        rut.isBlank() || password.isBlank() || confirmarPassword.isBlank() ||
            razonSocial.isBlank() || giro.isBlank() || comuna.isBlank() || telefono.isBlank() ->
            "Todos los campos son obligatorios"
        !validarRUT(rut) -> "El formato de RUT NO es válido"
        password.length < LARGO_MINIMO_PASSWORD ->
            "La contraseña debe tener al menos $LARGO_MINIMO_PASSWORD caracteres"
        password != confirmarPassword -> "Las contraseñas no coinciden"
        validarTelefono(telefono) == null -> "El teléfono debe tener 9 dígitos y partir con 9"
        else -> null
    }

    companion object {
        /** Igual que el minimo que exige el servidor. */
        const val LARGO_MINIMO_PASSWORD = 6
    }
}
