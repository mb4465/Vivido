package com.riccos.vivido.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.okhttp.OkHttp

object SupabaseConfig {
    const val URL = "https://ztyizaszldthcutbytgb.supabase.co"
    const val KEY = "sb_publishable_LX6ulM-C3iFlswwZT5_RrA_oIdMKHhf"
}

val supabaseClient = createSupabaseClient(
    supabaseUrl = SupabaseConfig.URL,
    supabaseKey = SupabaseConfig.KEY
) {
    httpEngine = OkHttp.create()
    install(Auth)
    install(Postgrest)
    install(Realtime)
    install(Storage)
}
