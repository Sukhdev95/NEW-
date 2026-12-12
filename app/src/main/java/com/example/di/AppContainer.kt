package com.example.di

import android.content.Context
import com.example.data.prefs.AppPreferences
import com.example.data.remote.SupabaseClient
import com.example.data.repository.AnalyticsRevisionRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.CatalogRepository
import com.example.data.repository.DashboardRepository
import com.example.data.repository.LeaderboardRepository
import com.example.data.repository.SupportRepository
import com.example.data.repository.TestRepository

class AppContainer(context: Context) {
    val prefs = AppPreferences(context.applicationContext)
    val supabaseClient = SupabaseClient(prefs)
    val authRepository = AuthRepository(supabaseClient, prefs)
    val dashboardRepository = DashboardRepository(supabaseClient)
    val catalogRepository = CatalogRepository(supabaseClient)
    val testRepository = TestRepository(supabaseClient)
    val analyticsRevisionRepository = AnalyticsRevisionRepository(supabaseClient, prefs)
    val leaderboardRepository = LeaderboardRepository(supabaseClient)
    val supportRepository = SupportRepository(supabaseClient)
}
