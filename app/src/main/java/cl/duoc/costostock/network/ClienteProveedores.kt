package cl.duoc.costostock.network

import cl.duoc.costostock.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Cliente de red hacia el microservicio de proveedores en AWS.
 *
 * La direccion sale de BuildConfig.URL_PROVEEDORES (se define en
 * app/build.gradle.kts), asi que cambiar de servidor no obliga a tocar
 * codigo Kotlin. Es un object con by lazy por la misma razon que
 * ClienteRetrofit: crear un Retrofit es caro y basta con uno.
 */
object ClienteProveedores {

    private const val TOPE_SEGUNDOS = 10L

    private val http: OkHttpClient by lazy {
        // BASIC registra solo metodo, ruta y codigo. No se usa BODY porque
        // el cuerpo del login lleva la contrasena y el de la respuesta, el
        // token: no deben quedar escritos en Logcat.
        val registro = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
            else HttpLoggingInterceptor.Level.NONE
        }
        OkHttpClient.Builder()
            .connectTimeout(TOPE_SEGUNDOS, TimeUnit.SECONDS)
            .readTimeout(TOPE_SEGUNDOS, TimeUnit.SECONDS)
            .writeTimeout(TOPE_SEGUNDOS, TimeUnit.SECONDS)
            .addInterceptor(registro)
            .build()
    }

    val api: ProveedorAPI by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.URL_PROVEEDORES)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ProveedorAPI::class.java)
    }
}
