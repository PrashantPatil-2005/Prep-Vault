package com.prashant.prepvault.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads content packs: the ones shipped in assets/content, or a file the user picks. */
class ContentSource(private val context: Context) {

    suspend fun starter(): ContentPack.Parsed = withContext(Dispatchers.IO) {
        val files = context.assets.list(DIR).orEmpty().sorted()
        val packs = files.map { name ->
            ContentPack.parse(context.assets.open("$DIR/$name").bufferedReader().use { it.readText() })
        }
        ContentPack.Parsed(packs.flatMap { it.topics }, packs.flatMap { it.problems }, packs.sumOf { it.invalid })
    }

    suspend fun file(uri: Uri): ContentPack.Parsed = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: error("Couldn't open the file")
        ContentPack.parse(input.bufferedReader().use { it.readText() })
    }

    private companion object {
        const val DIR = "content"
    }
}
