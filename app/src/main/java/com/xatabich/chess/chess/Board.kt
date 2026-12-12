package com.xatabich.chess.chess

import kotlin.math.abs

enum class Side {
    WHITE, BLACK;
    fun other(): Side = if (this == WHITE) BLACK else WHITE
}

enum class PieceType { KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN }

data class Piece(val side: Side, val type: PieceType)

class Board {
    val sq: Array<Piece?> = arrayOfNulls(64)
    var turn: Side = Side.WHITE
        private set

    companion object {
        fun start(): Board {
            val b = Board()
            val back = listOf(
                PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
                PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
            )
            for (f in 0..7) {
                b.sq[f] = Piece(Side.WHITE, back[f])
                b.sq[8 + f] = Piece(Side.WHITE, PieceType.PAWN)
                b.sq[48 + f] = Piece(Side.BLACK, PieceType.PAWN)
                b.sq[56 + f] = Piece(Side.BLACK, back[f])
            }
            return b
        }

        /** "e4" -> индекс 0..63 (a1 = 0, h8 = 63) */
        fun index(name: String): Int = (name[0] - 'a') + (name[1] - '1') * 8

        fun name(i: Int): String = "${'a' + i % 8}${'1' + i / 8}"
    }

    fun copy(): Board {
        val b = Board()
        for (i in 0 until 64) b.sq[i] = sq[i]
        b.turn = turn
        return b
    }

    /** Ход в формате UCI (e2e4, e7e8q). Возвращает false, если ход невозможен. */
    fun play(uci: String): Boolean {
        if (uci.length < 4) return false
        val from = index(uci.substring(0, 2))
        val to = index(uci.substring(2, 4))
        if (from == to) return false
        val piece = sq[from] ?: return false
        if (piece.side != turn) return false
        val target = sq[to]
        if (target != null && target.side == piece.side) return false

        // Рокировка: король ходит на 2 клетки, ладья переезжает
        if (piece.type == PieceType.KING && abs(to % 8 - from % 8) == 2) {
            val rookFrom = if (to % 8 > from % 8) from + 3 else from - 4
            val rookTo = (from + to) / 2
            sq[rookTo] = sq[rookFrom]
            sq[rookFrom] = null
        }

        // Превращение пешки всегда в ферзя
        val promoRank = if (piece.side == Side.WHITE) 7 else 0
        val moved = if (piece.type == PieceType.PAWN && to / 8 == promoRank) {
            Piece(piece.side, PieceType.QUEEN)
        } else {
            piece
        }
        sq[to] = moved
        sq[from] = null
        turn = turn.other()
        return true
    }
}
