package com.gooffstudio.recipebox.data

import android.util.Log
import java.io.InputStream

object CsvParser {

    fun parseAll(content: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var i = 0
        val n = content.length
        while (i < n) {
            val row = mutableListOf<String>()
            var isRowEnd = false
            while (!isRowEnd) {
                val result = parseField(content, i, n)
                row.add(result.value)
                i = result.nextIndex
                isRowEnd = result.isRowEnd
            }
            if (row.isNotEmpty() && !(row.size == 1 && row[0].isEmpty())) {
                rows.add(row)
            }
        }
        return rows
    }

    private data class FieldResult(val value: String, val nextIndex: Int, val isRowEnd: Boolean)

    private fun parseField(content: String, start: Int, n: Int): FieldResult {
        if (start >= n) return FieldResult("", n, true)
        return if (content[start] == '"') {
            parseQuotedField(content, start + 1, n)
        } else {
            parseUnquotedField(content, start, n)
        }
    }

    private fun parseQuotedField(content: String, start: Int, n: Int): FieldResult {
        val sb = StringBuilder()
        var i = start
        while (i < n) {
            when {
                content[i] == '"' && i + 1 < n && content[i + 1] == '"' -> {
                    sb.append('"')
                    i += 2
                }
                content[i] == '"' -> {
                    i++
                    break
                }
                else -> {
                    sb.append(content[i])
                    i++
                }
            }
        }
        val (nextI, isRowEnd) = skipDelimiter(content, i, n)
        return FieldResult(sb.toString(), nextI, isRowEnd)
    }

    private fun parseUnquotedField(content: String, start: Int, n: Int): FieldResult {
        val sb = StringBuilder()
        var i = start
        while (i < n && content[i] != ',' && content[i] != '\n' && content[i] != '\r') {
            sb.append(content[i])
            i++
        }
        val (nextI, isRowEnd) = skipDelimiter(content, i, n)
        return FieldResult(sb.toString(), nextI, isRowEnd)
    }

    private fun skipDelimiter(content: String, i: Int, n: Int): Pair<Int, Boolean> {
        if (i >= n) return Pair(n, true)
        return when (content[i]) {
            ',' -> Pair(i + 1, false)
            '\r' -> {
                val next = if (i + 1 < n && content[i + 1] == '\n') i + 2 else i + 1
                Pair(next, true)
            }
            '\n' -> Pair(i + 1, true)
            else -> Pair(i, true)
        }
    }
}

class CsvImporter {

    companion object {
        private const val TAG = "CsvImporter"

        // Column indices matching the export format
        private const val COL_TITLE = 0
        private const val COL_COURSE = 1
        private const val COL_CUISINE = 2
        private const val COL_MAIN_INGREDIENT = 3
        private const val COL_DESCRIPTION = 4
        private const val COL_URL = 6
        private const val COL_PREP_TIME = 8
        private const val COL_COOK_TIME = 9
        private const val COL_TOTAL_TIME = 10
        private const val COL_SERVINGS = 11
        private const val COL_YIELD = 12
        private const val COL_INGREDIENTS = 13
        private const val COL_DIRECTIONS = 14
        private const val COL_COLLECTIONS = 15
        private const val COL_RATING = 16
        private const val COL_PHOTO_URL = 18
        private const val COL_CALORIES = 21
        private const val COL_FAT = 22
        private const val COL_SATURATED_FAT = 23
        private const val COL_CHOLESTEROL = 24
        private const val COL_SODIUM = 25
        private const val COL_SUGAR = 26
        private const val COL_CARBOHYDRATE = 27
        private const val COL_FIBER = 28
        private const val COL_PROTEIN = 29
    }

    suspend fun importFromStream(
        inputStream: InputStream,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): List<Pair<Recipe, String?>> {
        // Returns list of (Recipe, photoUrl?) so the caller can download photos
        val content = inputStream.bufferedReader().readText()
        val rows = CsvParser.parseAll(content)
        if (rows.isEmpty()) return emptyList()

        val dataRows = rows.drop(1) // skip header
        val results = mutableListOf<Pair<Recipe, String?>>()

        dataRows.forEachIndexed { index, row ->
            onProgress(index + 1, dataRows.size)
            try {
                val pair = rowToRecipe(row)
                if (pair != null) results.add(pair)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to parse row $index: ${e.message}")
            }
        }
        return results
    }

    private fun rowToRecipe(row: List<String>): Pair<Recipe, String?>? {
        val title = row.getOrNull(COL_TITLE)?.trim() ?: return null
        if (title.isEmpty()) return null

        // Original ratings were out of 5 — convert to out of 10
        val rawRating = row.getOrNull(COL_RATING)?.trim()?.toFloatOrNull() ?: 0f
        val rating = (rawRating * 2f).coerceIn(0f, 10f)

        val photoUrl = row.getOrNull(COL_PHOTO_URL)?.trim()?.takeIf { it.isNotBlank() }

        val recipe = Recipe(
            title = title,
            course = row.getOrNull(COL_COURSE)?.trim() ?: "",
            cuisine = row.getOrNull(COL_CUISINE)?.trim() ?: "",
            mainIngredient = row.getOrNull(COL_MAIN_INGREDIENT)?.trim() ?: "",
            description = row.getOrNull(COL_DESCRIPTION)?.trim() ?: "",
            sourceUrl = row.getOrNull(COL_URL)?.trim() ?: "",
            prepTimeMinutes = row.getOrNull(COL_PREP_TIME)?.trim()?.toDoubleOrNull()?.toInt() ?: 0,
            cookTimeMinutes = row.getOrNull(COL_COOK_TIME)?.trim()?.toDoubleOrNull()?.toInt() ?: 0,
            totalTimeMinutes = row.getOrNull(COL_TOTAL_TIME)?.trim()?.toDoubleOrNull()?.toInt() ?: 0,
            servings = row.getOrNull(COL_SERVINGS)?.trim()?.toDoubleOrNull()?.toInt() ?: 0,
            servingsYield = row.getOrNull(COL_YIELD)?.trim() ?: "",
            ingredients = row.getOrNull(COL_INGREDIENTS)?.trim() ?: "",
            directions = row.getOrNull(COL_DIRECTIONS)?.trim() ?: "",
            collections = "",
            rating = rating,
            calories = row.getOrNull(COL_CALORIES)?.trim() ?: "",
            fat = row.getOrNull(COL_FAT)?.trim() ?: "",
            saturatedFat = row.getOrNull(COL_SATURATED_FAT)?.trim() ?: "",
            cholesterol = row.getOrNull(COL_CHOLESTEROL)?.trim() ?: "",
            sodium = row.getOrNull(COL_SODIUM)?.trim() ?: "",
            sugar = row.getOrNull(COL_SUGAR)?.trim() ?: "",
            carbohydrate = row.getOrNull(COL_CARBOHYDRATE)?.trim() ?: "",
            fiber = row.getOrNull(COL_FIBER)?.trim() ?: "",
            protein = row.getOrNull(COL_PROTEIN)?.trim() ?: ""
        )
        return Pair(recipe, photoUrl)
    }
}
