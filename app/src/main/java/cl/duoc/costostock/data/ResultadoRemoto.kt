package cl.duoc.costostock.data

/**
 * Resultado de una llamada al servidor.
 *
 * Se modela con sealed class, igual que EstadoUbicacion o EstadoPago:
 * el when que lo consume es exhaustivo, asi que nadie puede olvidarse
 * del caso de error. Los errores de red no se lanzan como excepciones
 * hacia los ViewModels: llegan ya convertidos en un mensaje listo para
 * mostrar.
 */
sealed class ResultadoRemoto<out T> {

    data class Exito<out T>(val dato: T) : ResultadoRemoto<T>()

    /**
     * @param mensaje texto para el usuario
     * @param codigo codigo HTTP, o null si ni siquiera hubo respuesta
     *               (sin internet, servidor caido, tiempo agotado)
     */
    data class Fallo(
        val mensaje: String,
        val codigo: Int? = null
    ) : ResultadoRemoto<Nothing>() {

        /** 401: el token no existe, es invalido o ya vencio. */
        val sesionVencida: Boolean get() = codigo == 401
    }
}
