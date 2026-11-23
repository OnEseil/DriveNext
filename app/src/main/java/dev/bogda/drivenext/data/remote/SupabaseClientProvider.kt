package dev.bogda.drivenext.data.remote

import dev.bogda.drivenext.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

object SupabaseClientProvider {
    private val supabaseUrl: String
        get() = BuildConfig.SUPABASE_URL.also {
            check(it.isNotBlank()) { "SUPABASE_URL is not configured" }
        }

    private val publishableKey: String
        get() = BuildConfig.SUPABASE_PUBLISHABLE_KEY.also {
            check(it.isNotBlank()) { "SUPABASE_PUBLISHABLE_KEY is not configured" }
        }

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = supabaseUrl,
            supabaseKey = publishableKey
        ) {
            install(Auth)
            install(Postgrest)
        }
    }

    val publicClient: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = supabaseUrl,
            supabaseKey = publishableKey
        ) {
            install(Postgrest)
        }
    }
}
