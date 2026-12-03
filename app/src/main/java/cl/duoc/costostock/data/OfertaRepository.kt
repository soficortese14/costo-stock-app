package cl.duoc.costostock.data

import android.content.Context
import cl.duoc.costostock.data.room.AppDatabase
import cl.duoc.costostock.data.room.OfertaEntity
import androidx.room.withTransaction
import cl.duoc.costostock.domain.FactoresCO2
import cl.duoc.costostock.network.OfertaRemota
import kotlinx.coroutines.flow.Flow

/**
 * Unico punto de acceso a las ofertas.
 *
 * El ViewModel habla con el repositorio y nunca con Room directamente.
 * Asi, si manana las ofertas llegan desde la API en Spring Boot, se
 * cambia solo esta clase y las pantallas siguen igual.
 */
class OfertaRepository(
    context: Context,
    /** Acceso al servidor en AWS. Entra por constructor para poder reemplazarlo en pruebas. */
    private val remoto: ProveedorRepository = ProveedorRepository()
) {

    private val db = AppDatabase.getInstance(context)
    private val dao = db.ofertaDAO()

    /**
     * De donde sale el catalogo.
     *
     * Antes era OfertasDePrueba, un objeto con las ocho ofertas escritas
     * como literales de Kotlin. Ahora es un archivo de datos que esta
     * clase lee y traduce. El dia que exista la API, se reemplaza esta
     * linea por el cliente de red y el resto del repositorio no cambia:
     * ese era justamente el punto de separarlo.
     */
    private val fuente = CatalogoJson(context)

    /** Todas las ofertas. El Flow avisa solo cuando la tabla cambia. */
    fun observarOfertas(): Flow<List<OfertaEntity>> = dao.observarTodas()

    fun observarPorCategoria(categoria: String): Flow<List<OfertaEntity>> =
        if (categoria == CATEGORIA_TODAS) dao.observarTodas()
        else dao.observarPorCategoria(categoria)

    suspend fun obtenerPorId(id: Long): OfertaEntity? = dao.obtenerPorId(id)

    /** Comunas con ofertas publicadas, para armar el filtro. */
    fun observarComunas(): Flow<List<String>> = dao.observarComunas()

    /**
     * Carga el catalogo la primera vez que se abre la app.
     * Si la tabla ya tiene datos no hace nada, para no duplicarlos.
     */
    suspend fun cargarDatosIniciales() {
        if (dao.contar() == 0) {
            dao.insertar(fuente.cargarOfertas())
        }
    }

    /**
     * true si ya existe una oferta vigente con el mismo producto en el
     * mismo comercio.
     */
    suspend fun existeDuplicada(
        titulo: String,
        comercio: String,
        excluirId: Long = SIN_EXCLUIR
    ): Boolean =
        dao.buscarDuplicada(
            titulo.trim(),
            comercio.trim(),
            System.currentTimeMillis(),
            excluirId
        ) != null

    /** Guarda una oferta nueva publicada desde el formulario. */
    suspend fun publicar(oferta: OfertaEntity) {
        dao.insertar(listOf(oferta))
    }

    /** Guarda los cambios de una oferta que ya existe. */
    suspend fun actualizar(oferta: OfertaEntity) {
        dao.actualizar(oferta)
    }

    /** Retira una oferta del catalogo. */
    suspend fun eliminar(id: Long) {
        dao.eliminar(id)
    }

    /** Descuenta stock al comprar. */
    suspend fun comprar(id: Long, cantidad: Int) {
        dao.descontarStock(id, cantidad)
    }

    /**
     * Vuelve a dejar el catalogo como al inicio. Util para demostrar.
     *
     * Vuelve a leer el archivo, no una copia en memoria: si alguien
     * edita catalogo.json, este boton trae lo editado.
     */
    suspend fun reiniciarCatalogo() {
        dao.borrarTodas()
        dao.insertar(fuente.cargarOfertas())
    }

    // ----------------------------------------------------------------
    // Ofertas en el servidor (AWS)
    //
    // Room sigue siendo lo que lee la pantalla: carrito, favoritos y
    // pedidos dependen de el. Lo que cambia es que publicar, editar y
    // eliminar ahora pasan primero por el servidor, y solo si este acepta
    // se refleja el cambio en Room. Asi nunca queda en el telefono una
    // oferta que el servidor rechazo.
    // ----------------------------------------------------------------

    /** Publica la oferta en el servidor y, si la acepta, la guarda en Room. */
    suspend fun publicarRemoto(
        sesion: SesionProveedor,
        oferta: OfertaEntity
    ): ResultadoRemoto<Unit> =
        when (val r = remoto.crearOferta(sesion.rut, sesion.token, oferta.aRequest())) {
            is ResultadoRemoto.Exito -> {
                dao.insertar(listOf(r.dato.aEntidad(imagenLocal = oferta.imagenUrl)))
                ResultadoRemoto.Exito(Unit)
            }
            is ResultadoRemoto.Fallo -> r
        }

    /** Actualiza la oferta en el servidor y, si la acepta, en Room. */
    suspend fun actualizarRemoto(
        sesion: SesionProveedor,
        oferta: OfertaEntity
    ): ResultadoRemoto<Unit> {
        val idRemoto = oferta.idRemoto
            ?: return ResultadoRemoto.Fallo(
                "Esta oferta no se publico desde tu cuenta, asi que no se puede editar."
            )

        return when (
            val r = remoto.actualizarOferta(sesion.rut, sesion.token, idRemoto, oferta.aRequest())
        ) {
            is ResultadoRemoto.Exito -> {
                dao.actualizar(
                    r.dato.aEntidad(idLocal = oferta.id, imagenLocal = oferta.imagenUrl)
                )
                ResultadoRemoto.Exito(Unit)
            }
            is ResultadoRemoto.Fallo -> r
        }
    }

    /**
     * Elimina la oferta del servidor y despues de Room.
     *
     * Si el servidor responde 404 la oferta ya no existia alla (por
     * ejemplo, se borro desde otro telefono): tambien se quita de Room,
     * porque seguir mostrandola no tendria sentido.
     */
    suspend fun eliminarRemoto(
        sesion: SesionProveedor,
        oferta: OfertaEntity
    ): ResultadoRemoto<Unit> {
        val idRemoto = oferta.idRemoto
        if (idRemoto == null) {
            // Oferta que nunca estuvo en el servidor: solo existe aqui
            dao.eliminar(oferta.id)
            return ResultadoRemoto.Exito(Unit)
        }

        return when (val r = remoto.eliminarOferta(sesion.rut, sesion.token, idRemoto)) {
            is ResultadoRemoto.Exito -> {
                dao.eliminar(oferta.id)
                r
            }
            is ResultadoRemoto.Fallo -> {
                if (r.codigo == 404) {
                    dao.eliminar(oferta.id)
                    ResultadoRemoto.Exito(Unit)
                } else {
                    r
                }
            }
        }
    }

    /**
     * Trae las ofertas del proveedor y deja Room igual que el servidor:
     * agrega las nuevas, actualiza las que cambiaron y quita las que ya
     * no existen alla. El endpoint del proveedor devuelve tambien las
     * vencidas, asi que aqui si es seguro borrar lo que falte.
     */
    suspend fun sincronizarMisOfertas(sesion: SesionProveedor): ResultadoRemoto<Unit> =
        when (val r = remoto.misOfertas(sesion.rut, sesion.token)) {
            is ResultadoRemoto.Exito -> {
                val idsDelServidor = r.dato.map { it.id }.toSet()
                db.withTransaction {
                    guardarRemotas(r.dato)
                    dao.obtenerDelProveedor(sesion.rut)
                        .filter { local ->
                            val id = local.idRemoto
                            id != null && id !in idsDelServidor
                        }
                        .forEach { dao.eliminar(it.id) }
                }
                ResultadoRemoto.Exito(Unit)
            }
            is ResultadoRemoto.Fallo -> r
        }

    /**
     * Trae el catalogo publico y agrega o actualiza lo que haya.
     *
     * Solo agrega y actualiza, nunca borra: el catalogo publico trae
     * solo ofertas vigentes, y la regla del cliente es que una oferta
     * vencida sigue visible a precio original. Borrar lo que falte la
     * haria desaparecer.
     */
    suspend fun sincronizarCatalogo(): ResultadoRemoto<Unit> =
        when (val r = remoto.catalogo()) {
            is ResultadoRemoto.Exito -> {
                db.withTransaction { guardarRemotas(r.dato) }
                ResultadoRemoto.Exito(Unit)
            }
            is ResultadoRemoto.Fallo -> r
        }

    /** Inserta lo nuevo y actualiza lo que ya estaba (se busca por idRemoto). */
    private suspend fun guardarRemotas(remotas: List<OfertaRemota>) {
        remotas.forEach { remota ->
            val local = dao.obtenerPorIdRemoto(remota.id)
            if (local == null) {
                dao.insertar(listOf(remota.aEntidad()))
            } else {
                dao.actualizar(remota.aEntidad(idLocal = local.id, imagenLocal = local.imagenUrl))
            }
        }
    }

    companion object {
        /** Ningun id real vale 0, asi que no excluye nada. */
        const val SIN_EXCLUIR = 0L

        const val CATEGORIA_TODAS = "Todas"
        const val COMUNA_TODAS = "Todas"

        /**
         * Las categorias del filtro del catalogo.
         *
         * "Todas" es la pseudo-categoria del filtro, no un tipo de
         * producto: la pone la interfaz y por eso se agrega aca. El
         * resto sale de las llaves de assets/factores_co2.json.
         *
         * Antes esta lista estaba escrita a mano y ademas duplicada en
         * PublicarOfertaViewModel, con contenidos distintos: una tenia
         * "Todas" y la otra no, y agregar una categoria en una sola
         * dejaba el filtro y el formulario sin coincidir.
         */
        val CATEGORIAS: List<String>
            get() = listOf(CATEGORIA_TODAS) + FactoresCO2.categorias()
    }
}
