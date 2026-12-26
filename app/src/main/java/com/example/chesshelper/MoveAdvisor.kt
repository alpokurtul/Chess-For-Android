package com.example.chesshelper

data class MoveHint(
    val from: String,
    val to: String,
    val evalCp: Int? = null
)

object MoveAdvisor {
    fun suggestMove(fen: String): MoveHint {
        // Kendi uygulamanın motor/analiz servisini buraya bağla
        return MoveHint(from = "e2", to = "e4", evalCp = 35)
    }
}
