package com.example.chesshelper

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val intent = Intent(this, OverlayHintService::class.java).apply {
            putExtra("EXTRA_FEN", "startpos")
        }
        startService(intent)
    }
}
