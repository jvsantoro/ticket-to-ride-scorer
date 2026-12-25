package com.jvsantoro.ttrscore.model

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** Saves the in-progress game and finished games as JSON in the app's private folder. */
class Storage(private val dir: File) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val currentFile = File(dir, "current_game.json")
    private val historyFile = File(dir, "history.json")

    fun loadCurrent(): Game? = read(currentFile) { json.decodeFromString<Game>(it) }

    fun saveCurrent(game: Game?) {
        if (game == null) currentFile.delete() else write(currentFile, json.encodeToString(game))
    }

    fun loadHistory(): List<Game> =
        read(historyFile) { json.decodeFromString<List<Game>>(it) } ?: emptyList()

    fun saveHistory(games: List<Game>) = write(historyFile, json.encodeToString(games))

    private fun <T> read(file: File, parse: (String) -> T): T? = try {
        if (file.exists()) parse(file.readText()) else null
    } catch (e: Exception) {
        null
    }

    private fun write(file: File, text: String) {
        val tmp = File(dir, file.name + ".tmp")
        tmp.writeText(text)
        tmp.renameTo(file)
    }
}
