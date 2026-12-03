package cl.duoc.costostock.data

import cl.duoc.costostock.data.room.OfertaEntity
import cl.duoc.costostock.network.OfertaRemota
import cl.duoc.costostock.network.OfertaRequest

/*
 * Traduccion entre la oferta del servidor y la fila de Room.
 *
 * Son funciones puras, sin Android ni red, para poder probarlas con una
 * prueba unitaria comun.
 */

/**
 * Convierte la oferta del servidor en una fila de Room.
 *
 * @param idLocal id de la fila de Room si ya existia; 0 hace que Room
 *                genere uno nuevo. El id del servidor va en idRemoto y
 *                nunca se usa como clave local: asi no choca con las
 *                ofertas de demostracion, que tienen ids 1, 2, 3...
 * @param imagenLocal foto que el telefono ya tenia. El servidor solo
 *                guarda URLs http; una foto tomada con la camara es una
 *                ruta del telefono y no viaja, asi que se conserva la local.
 */
fun OfertaRemota.aEntidad(idLocal: Long = 0L, imagenLocal: String = ""): OfertaEntity =
    OfertaEntity(
        id = idLocal,
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria,
        precioOriginal = precioOriginal,
        precioOferta = precioOferta,
        stockActual = stockActual,
        finVigencia = finVigencia,
        comercio = comercio,
        direccion = direccion,
        comuna = comuna,
        latitud = latitud,
        longitud = longitud,
        pesoKg = pesoKg,
        imagenUrl = imagenUrl?.takeIf { it.isNotBlank() } ?: imagenLocal,
        idRemoto = id,
        proveedorRut = proveedorRut
    )

/**
 * Convierte la fila de Room en el cuerpo que se envia al servidor.
 *
 * Solo se envia la imagen si es una URL http(s). Una ruta del telefono
 * (file://..., content://...) no le sirve a nadie mas, asi que viaja vacia.
 */
fun OfertaEntity.aRequest(): OfertaRequest =
    OfertaRequest(
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria,
        precioOriginal = precioOriginal,
        precioOferta = precioOferta,
        stockActual = stockActual,
        finVigencia = finVigencia,
        comercio = comercio,
        direccion = direccion,
        comuna = comuna,
        latitud = latitud,
        longitud = longitud,
        pesoKg = pesoKg,
        imagenUrl = if (imagenUrl.startsWith("http")) imagenUrl else ""
    )
