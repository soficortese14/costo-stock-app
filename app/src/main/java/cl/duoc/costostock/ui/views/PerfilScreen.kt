package cl.duoc.costostock.ui.views

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import cl.duoc.costostock.data.Perfil
import cl.duoc.costostock.navigation.Rutas
import cl.duoc.costostock.ui.viewmodel.EmpresaViewModel
import cl.duoc.costostock.ui.viewmodel.PerfilViewModel

/**
 * CO-13 Perfil.
 *
 * Muestra quien esta usando la app, permite cambiar entre los tres
 * perfiles del caso y cerrar sesion.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilScreen(
    navController: NavHostController,
    empresaViewModel: EmpresaViewModel,
    viewModel: PerfilViewModel = viewModel()
) {
    val perfilActivo by viewModel.perfilActivo.collectAsState()
    val email by viewModel.emailSesion.collectAsState()
    val sesionProveedor by empresaViewModel.sesion.collectAsState()

    var mostrarDialogo by remember { mutableStateOf(false) }
    var mostrarEditarEmpresa by remember { mutableStateOf(false) }

    // El nombre de la empresa solo se muestra al proveedor con sesion iniciada.
    val nombreEmpresa = sesionProveedor?.razonSocial
        ?.takeIf { perfilActivo == Perfil.PROVEEDOR && it.isNotBlank() }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                title = { Text("Mi perfil") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {

            CabeceraUsuario(email = email, perfil = perfilActivo, nombreEmpresa = nombreEmpresa)

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Perfil activo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Cambia el perfil para ver la app como cada tipo de usuario.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))

            OpcionPerfil(
                perfil = Perfil.COMPRADOR,
                icono = Icons.Filled.ShoppingBag,
                activo = perfilActivo == Perfil.COMPRADOR,
                onClick = {
                    viewModel.cambiarPerfil(Perfil.COMPRADOR)
                    navController.popBackStack()
                }
            )
            Spacer(Modifier.height(8.dp))
            OpcionPerfil(
                perfil = Perfil.PROVEEDOR,
                icono = Icons.Filled.Storefront,
                activo = perfilActivo == Perfil.PROVEEDOR,
                onClick = {
                    viewModel.cambiarPerfil(Perfil.PROVEEDOR)
                    navController.popBackStack()
                }
            )
            Spacer(Modifier.height(8.dp))
            OpcionPerfil(
                perfil = Perfil.ADMIN,
                icono = Icons.Filled.AdminPanelSettings,
                activo = perfilActivo == Perfil.ADMIN,
                onClick = {
                    viewModel.cambiarPerfil(Perfil.ADMIN)
                    navController.popBackStack()
                }
            )

            Spacer(Modifier.height(28.dp))

            /*
             * Mis vouchers reemplazo al antiguo boton "Consultar un
             * pedido", que hacia lo mismo por un camino peor: obligaba a
             * escribir de memoria un codigo que la app ya tenia guardado.
             * Desde el voucher se llega al estado del pedido en un toque.
             *
             * Para quien recibio el codigo por fuera y no tiene sus
             * compras en este telefono, la busqueda por codigo sigue
             * existiendo: esta en el estado vacio de Mis vouchers.
             */
            /*
             * Vouchers (CO-13).
             *
             * Va pegado a la consulta de pedido porque resuelven lo
             * mismo por dos caminos: aca estan todos los codigos
             * guardados, y la consulta es para cuando se tiene el
             * codigo a mano y no la sesion. Este acceso es provisorio
             * hasta que exista el bottom bar, donde Vouchers es una de
             * las cinco pestanas del comprador.
             */
            OutlinedButton(
                onClick = { navController.navigate(Rutas.VOUCHERS) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    Icons.Filled.QrCode2,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text("Mis vouchers", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(12.dp))

            /*
             * Mis favoritos.
             *
             * Lleva al catalogo con el filtro ya puesto, no a una
             * pantalla aparte: la lista de favoritos son las mismas
             * tarjetas, con el mismo buscador y el mismo orden. Una
             * pantalla propia habria obligado a mantener todo eso dos
             * veces.
             *
             * Hacia falta este acceso porque el filtro vive en un chip
             * entre las categorias, donde no se encuentra si no se sabe
             * que esta ahi.
             */
            OutlinedButton(
                onClick = { navController.navigate(Rutas.ofertasFavoritas()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text("Mis favoritos", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(12.dp))

            if (sesionProveedor != null && perfilActivo == Perfil.PROVEEDOR) {
                OutlinedButton(
                    onClick = { mostrarEditarEmpresa = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text("Editar datos de la empresa", fontWeight = FontWeight.SemiBold)
                }

                Spacer(Modifier.height(12.dp))
            }

            /*
             * Entradas a los modulos de registro y de proveedor.
             *
             * Sus pantallas ya estaban conectadas al NavHost, pero ninguna
             * parte de la interfaz llevaba hasta ellas: el registro se iba
             * a alcanzar desde el login, que todavia no se integra. Estos
             * dos botones son esa puerta de entrada.
             */
            OutlinedButton(
                onClick = { navController.navigate(Rutas.REGISTRO) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    Icons.Filled.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text("Crear cuenta de comprador", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = { navController.navigate(Rutas.POSTULACION_PROVEEDOR) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    Icons.Filled.Storefront,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text("Postular como proveedor", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(12.dp))

            if (email.isNullOrBlank()) {
                Button(
                    onClick = { navController.navigate(Rutas.LOGIN) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Login,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text("Iniciar sesion", fontWeight = FontWeight.SemiBold)
                }
            } else {
            OutlinedButton(
                onClick = { mostrarDialogo = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = "Cerrar sesion",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
            }

            Spacer(Modifier.height(24.dp))

            AvisoPrivacidad()

            Spacer(Modifier.height(24.dp))
        }
    }

    if (mostrarEditarEmpresa) {
        EditarEmpresaDialog(
            viewModel = empresaViewModel,
            onCerrar = { mostrarEditarEmpresa = false }
        )
    }

    // Confirmacion antes de cerrar sesion: es una accion que el usuario
    // puede tocar sin querer
    if (mostrarDialogo) {
        AlertDialog(
            onDismissRequest = { mostrarDialogo = false },
            title = { Text("Cerrar sesion") },
            text = {
                Text(
                    "Vas a salir de tu cuenta. Puedes seguir viendo el " +
                        "catalogo como invitado."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.cerrarSesion()
                    mostrarDialogo = false
                }) {
                    Text(
                        text = "Cerrar sesion",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogo = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

/**
 * Avatar con la inicial, nombre y perfil actual.
 *
 * Un proveedor con sesion ve el nombre de su empresa y, debajo, su RUT;
 * los demas ven su correo, o "Invitado" si no hay sesion.
 */
@Composable
private fun CabeceraUsuario(email: String?, perfil: Perfil, nombreEmpresa: String? = null) {
    val nombre = nombreEmpresa ?: email
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (nombre.isNullOrBlank()) {
                Icon(
                    Icons.Filled.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(32.dp)
                )
            } else {
                Text(
                    text = nombre.first().uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }

        Spacer(Modifier.size(16.dp))

        Column {
            Text(
                text = nombre ?: "Invitado",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (nombreEmpresa != null && !email.isNullOrBlank()) {
                Text(
                    text = "RUT $email",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = perfil.etiqueta,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (email.isNullOrBlank()) {
                Text(
                    text = "Navegando sin cuenta",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Una opcion del selector. La activa se marca con borde y check. */
@Composable
private fun OpcionPerfil(
    perfil: Perfil,
    icono: ImageVector,
    activo: Boolean,
    onClick: () -> Unit
) {
    val colorBorde by animateColorAsState(
        targetValue =
            if (activo) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline,
        animationSpec = tween(300),
        label = "bordePerfil"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor =
                if (activo) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(if (activo) 2.dp else 1.dp, colorBorde)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )

            Spacer(Modifier.size(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = perfil.etiqueta,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = perfil.descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (activo) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = "Perfil activo",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Aviso de tratamiento de datos.
 *
 * Las leyes 19.628 y 21.719 exigen informar al usuario para que se usan
 * sus datos. Este bloque cumple esa obligacion en la version academica.
 */
@Composable
private fun AvisoPrivacidad() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Tus datos",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Solo pedimos nombre, correo y telefono para coordinar " +
                    "el retiro de tus compras. Tu ubicacion se usa unicamente " +
                    "para mostrarte ofertas cercanas y no se almacena. Puedes " +
                    "eliminar tu cuenta cuando quieras.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Ley 19.628 y Ley 21.719 · Datos de prueba",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
