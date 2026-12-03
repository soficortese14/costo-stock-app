package cl.duoc.costostock.data.remote

import cl.duoc.costostock.BuildConfig
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitProvider {
    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.BACKEND_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val registroApi: RegistroApi by lazy {
        retrofit.create(RegistroApi::class.java)
    }
}
