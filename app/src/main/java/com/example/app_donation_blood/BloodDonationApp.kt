package com.example.app_donation_blood

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.database.FirebaseDatabase
import org.osmdroid.config.Configuration
import java.io.File

class BloodDonationApp : Application() {

    override fun onCreate() {
        super.onCreate()

        // Initialize Firebase
        FirebaseApp.initializeApp(this)

        // Enable Firebase Realtime Database offline persistence
        // Allows the app to work offline and sync automatically when internet is restored
        try {
            val db = FirebaseDatabase.getInstance()
            db.setPersistenceEnabled(true)

            // Keep vital public registries cached offline
            db.getReference("blood_banks").keepSynced(true)
            db.getReference("announcements").keepSynced(true)
        } catch (_: Exception) {
            // Persistence must be set before any other database usage
        }

        // Configure osmdroid OpenStreetMap caching to use internal cache directory
        // This ensures map tiles are cached without requiring external storage permission
        val osmConfig = Configuration.getInstance()
        osmConfig.userAgentValue = packageName
        val osmTileCache = File(cacheDir, "osmdroid")
        if (!osmTileCache.exists()) {
            osmTileCache.mkdirs()
        }
        osmConfig.osmdroidTileCache = osmTileCache
    }
}

