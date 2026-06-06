package com.example.lostlink.data.supabase

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

object SupabaseConfig {
    private const val SUPABASE_URL = "https://tfkhacpbbxqisvbnyfmu.supabase.co"
    private const val SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InRma2hhY3BiYnhxaXN2Ym55Zm11Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3Nzg0MDQzMDIsImV4cCI6MjA5Mzk4MDMwMn0.pC96GkQly_ZhWExzhUizNWUZZP8jDB6ZTJTYl8ylFe0"

    val client = createSupabaseClient(
        supabaseUrl = SUPABASE_URL,
        supabaseKey = SUPABASE_ANON_KEY
    ) {
        install(Auth)
        install(Postgrest)
        install(Storage)
    }
}