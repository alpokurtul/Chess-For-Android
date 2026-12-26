package com.example.chesshelper

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log

class OverlayHintService : Service() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val fen = intent?.getStringExtra("EXTRA_FEN") ?: ""
        val hint = MoveAdvisor.suggestMove(fen)
        Log.d("ChessHelper", "Öneri: ${hint.from} -> ${hint.to}")
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
