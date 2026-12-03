package cl.duoc.costostock.ui.views

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.costostock.ui.viewmodel.EmpresaViewModel

/**
 * Dialogo para editar los datos de la empresa del proveedor.
 *
 * Primero pide al servidor los datos actuales; los campos aparecen ya
 * rellenados cuando llegan. El RUT no se puede cambiar, por eso no hay
 * campo para el.
 */
@Composable
fun EditarEmpresaDialog(
    viewModel: EmpresaViewModel,
    onCerrar: () -> Unit
) {
    val datos by viewModel.datos.collectAsState()
    val ocupado by viewModel.ocupado.collectAsState()
    val error by viewModel.error.collectAsState()
    val guardado by viewModel.guardado.collectAsState()

    var razonSocial by remember { mutableStateOf("") }
    var giro by remember { mutableStateOf("") }
    var comuna by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }

    // Al abrir se pide el estado actual; se repite cada vez que se abre el dialogo.
    LaunchedEffect(Unit) { viewModel.cargarDatos() }

    // Cuando llegan los datos del servidor, se rellenan los campos.
    LaunchedEffect(datos) {
        datos?.let {
            razonSocial = it.razonSocial
            giro = it.giro
            comuna = it.comuna
            telefono = it.telefono
        }
    }

    // Cuando el servidor acepto los cambios, se cierra solo.
    LaunchedEffect(guardado) {
        if (guardado) {
            viewModel.limpiar()
            onCerrar()
        }
    }

    val cerrar = {
        viewModel.limpiar()
        onCerrar()
    }

    AlertDialog(
        onDismissRequest = { if (!ocupado) cerrar() },
        title = { Text("Datos de la empresa") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                val actuales = datos
                if (actuales == null) {
                    if (ocupado) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                } else {
                    Text(
                        text = "RUT ${actuales.rut} (no se puede cambiar)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = razonSocial,
                        onValueChange = { razonSocial = it },
                        label = { Text("Nombre de la empresa") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = giro,
                        onValueChange = { giro = it },
                        label = { Text("Giro") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = comuna,
                        onValueChange = { comuna = it },
                        label = { Text("Comuna") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = telefono,
                        onValueChange = { telefono = it },
                        label = { Text("Teléfono") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (error.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !ocupado && datos != null,
                onClick = { viewModel.guardar(razonSocial, giro, comuna, telefono) }
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(enabled = !ocupado, onClick = cerrar) { Text("Cancelar") }
        }
    )
}
