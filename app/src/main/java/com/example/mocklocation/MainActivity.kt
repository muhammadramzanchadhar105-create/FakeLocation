package com.example.mocklocation

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var lm: LocationManager
    private lateinit var latInput: EditText
    private lateinit var lngInput: EditText
    private lateinit var status: TextView
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var lat = 0.0
    private var lng = 0.0
    private val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)

    // Har 1 second mein fake location dobara bhejta hai
    private val ticker = object : Runnable {
        override fun run() {
            if (!running) return
            pushLocation()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lm = getSystemService(LOCATION_SERVICE) as LocationManager

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            gravity = Gravity.TOP
        }
        val title = TextView(this).apply {
            text = "Fake Location"
            textSize = 24f
        }
        latInput = EditText(this).apply {
            hint = "Latitude (e.g. 24.8607)"
            inputType = InputType.TYPE_CLASS_NUMBER or
                InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
        }
        lngInput = EditText(this).apply {
            hint = "Longitude (e.g. 67.0011)"
            inputType = InputType.TYPE_CLASS_NUMBER or
                InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
        }
        val startBtn = Button(this).apply { text = "START" }
        val stopBtn = Button(this).apply { text = "STOP" }
        status = TextView(this).apply { text = "Band hai" }

        root.addView(title)
        root.addView(latInput)
        root.addView(lngInput)
        root.addView(startBtn)
        root.addView(stopBtn)
        root.addView(status)
        setContentView(root)

        startBtn.setOnClickListener { start() }
        stopBtn.setOnClickListener { stop() }

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1)
        }
    }

    private fun start() {
        val la = latInput.text.toString().toDoubleOrNull()
        val lo = lngInput.text.toString().toDoubleOrNull()
        if (la == null || lo == null || la !in -90.0..90.0 || lo !in -180.0..180.0) {
            Toast.makeText(this, "Sahi latitude/longitude likhein", Toast.LENGTH_SHORT).show()
            return
        }
        lat = la
        lng = lo
        try {
            for (p in providers) {
                try { lm.removeTestProvider(p) } catch (_: Exception) {}
                lm.addTestProvider(
                    p, false, false, false, false, true, true, true,
                    Criteria.POWER_LOW, Criteria.ACCURACY_FINE
                )
                lm.setTestProviderEnabled(p, true)
            }
        } catch (e: SecurityException) {
            status.text = "Pehle Developer Options > Select mock location app mein is app ko chunein"
            return
        }
        running = true
        handler.post(ticker)
        status.text = "Chal raha hai: $lat, $lng"
    }

    private fun stop() {
        running = false
        handler.removeCallbacks(ticker)
        for (p in providers) {
            try {
                lm.setTestProviderEnabled(p, false)
                lm.removeTestProvider(p)
            } catch (_: Exception) {}
        }
        status.text = "Band hai"
    }

    private fun pushLocation() {
        for (p in providers) {
            val loc = Location(p).apply {
                latitude = lat
                longitude = lng
                altitude = 0.0
                accuracy = 5f
                speed = 0f
                time = System.currentTimeMillis()
                elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                if (Build.VERSION.SDK_INT >= 26) {
                    verticalAccuracyMeters = 5f
                    speedAccuracyMetersPerSecond = 1f
                    bearingAccuracyDegrees = 1f
                }
            }
            try {
                lm.setTestProviderLocation(p, loc)
            } catch (_: Exception) {}
        }
    }

    override fun onDestroy() {
        stop()
        super.onDestroy()
    }
}
