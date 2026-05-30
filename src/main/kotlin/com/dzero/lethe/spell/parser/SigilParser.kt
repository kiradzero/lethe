package com.dzero.lethe.spell.parser

import com.dzero.lethe.spell.ir.SigilNode

class SigilParser private constructor(private val src: String) {

    sealed class Result {
        data class Ok(val node: SigilNode) : Result()
        data class Err(val message: String) : Result()
    }

    private var pos = 0

    private fun peek(): Char = if (pos < src.length) src[pos] else ' '
    private fun advance(): Char = src[pos++]

    private fun expect(c: Char) {
        if (peek() != c) error("expected '$c' at pos $pos, got '${peek()}'")
        advance()
    }

    private fun skipWs() {
        while (pos < src.length && src[pos].isWhitespace()) pos++
    }

    private fun readId(): String {
        val start = pos
        while (pos < src.length && src[pos].let { !it.isWhitespace() && it != '(' && it != ')' }) pos++
        if (pos == start) error("expected identifier at pos $pos, got '${peek()}'")
        return src.substring(start, pos)
    }

    private fun parseNode(): SigilNode {
        skipWs()
        return if (peek() == '(') {
            advance()
            skipWs()
            val id = readId()
            val args = mutableListOf<SigilNode>()
            skipWs()
            while (pos < src.length && peek() != ')') {
                args += parseNode()
                skipWs()
            }
            expect(')')
            SigilNode(id, args)
        } else {
            SigilNode(readId())
        }
    }

    companion object {
        fun parse(input: String): Result = try {
            val p = SigilParser(input.trim())
            val node = p.parseNode()
            p.skipWs()
            if (p.pos < p.src.length)
                Result.Err("unexpected trailing input: '${p.src.substring(p.pos)}'")
            else
                Result.Ok(node)
        } catch (e: IllegalStateException) {
            Result.Err(e.message ?: "parse error")
        }
    }
}
