package com.example.games.chinatown.engine

import com.example.games.chinatown.model.GameState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Moshi JSON codec for Chinatown [GameState] used for local active-match persistence and recovery.
 */
object ChinatownStateCodec {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stateAdapter = moshi.adapter(GameState::class.java)

    fun encodeState(state: GameState): String = stateAdapter.toJson(state)

    fun decodeState(raw: String): GameState? = runCatching { stateAdapter.fromJson(raw) }.getOrNull()
}
