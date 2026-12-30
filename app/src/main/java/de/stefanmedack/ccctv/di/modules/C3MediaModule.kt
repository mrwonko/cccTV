package de.stefanmedack.ccctv.di.modules

import android.content.Context
import com.squareup.moshi.Moshi
import dagger.Module
import dagger.Provides
import de.stefanmedack.ccctv.BuildConfig
import de.stefanmedack.ccctv.di.Scopes.ApplicationContext
import de.stefanmedack.ccctv.di.Scopes.CacheDir
import de.stefanmedack.ccctv.util.CACHE_MAX_SIZE_HTTP
import de.stefanmedack.ccctv.util.ReleaseDateAdapter
import info.metadude.java.library.brockman.ApiModule.provideStreamsService
import info.metadude.java.library.brockman.StreamsService
import info.metadude.kotlin.library.c3media.RxC3MediaService
import info.metadude.kotlin.library.c3media.adapters.AspectRatioAdapter
import info.metadude.kotlin.library.c3media.adapters.LanguageAdapter
import info.metadude.kotlin.library.c3media.adapters.MimeTypeAdapter
import info.metadude.kotlin.library.c3media.adapters.OffsetDateTimeAdapter
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.adapter.rxjava2.RxJava2CallAdapterFactory
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import javax.inject.Singleton

@Module
class C3MediaModule {

    @Provides
    @Singleton
    fun provideC3MediaService(okHttpClient: OkHttpClient): RxC3MediaService {
        return createC3MediaService("https://api.media.ccc.de", okHttpClient)
    }

    @Provides
    @Singleton
    fun provideStreamsService(okHttpClient: OkHttpClient): StreamsService {
        return provideStreamsService(BuildConfig.STREAMING_API_BASE_URL, okHttpClient);
    }

    @Provides
    @Singleton
    fun provideHttpCient(@CacheDir cacheDir: File?): OkHttpClient {
        val interceptor = HttpLoggingInterceptor()
        interceptor.level = HttpLoggingInterceptor.Level.HEADERS
        return OkHttpClient.Builder().run {
            addInterceptor { it.proceed(it.request().newBuilder().header("User-Agent", BuildConfig.USER_AGENT).build()) }
            addNetworkInterceptor(interceptor)
            if (null != cacheDir) {
                val responseCache = File(cacheDir, "HttpResponseCache")
                if (!responseCache.exists()) {
                    responseCache.mkdirs()
                }
                cache(Cache(responseCache, CACHE_MAX_SIZE_HTTP))
            }
            build()
        }
    }

    @Provides
    @CacheDir
    @Singleton
    fun provideCacheDir(@ApplicationContext context: Context): File = context.cacheDir
}

/** Same setup as in the c3media library, except for [ReleaseDateAdapter] */
fun createC3MediaService(baseUrl: String, okHttpClient: OkHttpClient): RxC3MediaService = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addCallAdapterFactory(RxJava2CallAdapterFactory.create())
        .addConverterFactory(MoshiConverterFactory.create(Moshi.Builder()
                .add(OffsetDateTimeAdapter())
                .add(ReleaseDateAdapter())
                .add(LanguageAdapter())
                .add(AspectRatioAdapter())
                .add(MimeTypeAdapter())
                .build()))
        .client(okHttpClient)
        .build()
        .create(RxC3MediaService::class.java)
