package com.gooffstudio.recipebox.data

import android.util.Log

/**
 * Parses Schema.org Recipe JSON-LD from HTML received via Android share intent.
 * The app never fetches URLs itself — the browser shares the page content.
 */
object RecipeUrlImporter {

    private const val TAG = "RecipeUrlImporter"

    /**
     * Attempts to parse a recipe from shared HTML content.
     * Returns a pre-filled (unsaved) Recipe on success, null if no recipe data found.
     */
    fun parseFromHtml(html: String, sourceUrl: String = ""): Recipe? {
        val scriptRegex = Regex(
            """<script[^>]+type=["']application/ld\+json["'][^>]*>(.*?)</script>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        for (match in scriptRegex.findAll(html)) {
            try {
                val json = match.groupValues[1].trim()
                val recipe = parseJsonLd(json, sourceUrl)
                if (recipe != null) return recipe
            } catch (e: Exception) {
                Log.w(TAG, "Failed to parse JSON-LD block: ${e.message}")
            }
        }
        return null
    }

    private fun parseJsonLd(json: String, sourceUrl: String): Recipe? {
        return try {
            val obj = org.json.JSONObject(json)

            // Handle @graph arrays (some sites wrap everything in a graph)
            if (obj.has("@graph")) {
                val graph = obj.getJSONArray("@graph")
                for (i in 0 until graph.length()) {
                    val item = graph.getJSONObject(i)
                    if (item.optString("@type").contains("Recipe", ignoreCase = true)) {
                        return extractRecipe(item, sourceUrl)
                    }
                }
            }

            val type = obj.optString("@type", "")
            if (type.contains("Recipe", ignoreCase = true)) {
                return extractRecipe(obj, sourceUrl)
            }

            null
        } catch (e: Exception) {
            Log.w(TAG, "JSON parse error: ${e.message}")
            null
        }
    }

    private fun extractRecipe(obj: org.json.JSONObject, sourceUrl: String): Recipe {
        val name = obj.optString("name", "").trim()

        // Ingredients — can be array or single string
        val ingredients = buildList {
            val raw = obj.opt("recipeIngredient")
            when (raw) {
                is org.json.JSONArray -> repeat(raw.length()) { add(raw.getString(it).trim()) }
                is String -> add(raw.trim())
            }
        }.joinToString("\n")

        // Instructions — can be array of HowToStep, array of strings, or a single string
        val directions = buildList {
            val raw = obj.opt("recipeInstructions")
            when (raw) {
                is org.json.JSONArray -> {
                    repeat(raw.length()) { i ->
                        when (val step = raw.get(i)) {
                            is org.json.JSONObject -> add(step.optString("text", "").trim())
                            is String -> add(step.trim())
                        }
                    }
                }
                is String -> add(raw.trim())
            }
        }.filter { it.isNotBlank() }.joinToString("\n")

        // Times — ISO 8601 duration e.g. "PT30M"
        val prepTime = parseDurationMinutes(obj.optString("prepTime", ""))
        val cookTime = parseDurationMinutes(obj.optString("cookTime", ""))
        val totalTime = parseDurationMinutes(obj.optString("totalTime", ""))
            .takeIf { it > 0 } ?: (prepTime + cookTime)

        // Servings
        val servingsRaw = obj.opt("recipeYield")
        val servings = when (servingsRaw) {
            is org.json.JSONArray -> servingsRaw.optString(0, "")
                .filter { it.isDigit() }.toIntOrNull() ?: 0
            is String -> servingsRaw.filter { it.isDigit() }.toIntOrNull() ?: 0
            is Int -> servingsRaw
            else -> 0
        }

        // Nutrition
        val nutrition = obj.optJSONObject("nutrition")
        val calories = nutrition?.optString("calories", "") ?: ""
        val protein = nutrition?.optString("proteinContent", "") ?: ""
        val carbs = nutrition?.optString("carbohydrateContent", "") ?: ""
        val fat = nutrition?.optString("fatContent", "") ?: ""
        val fiber = nutrition?.optString("fiberContent", "") ?: ""
        val sugar = nutrition?.optString("sugarContent", "") ?: ""
        val sodium = nutrition?.optString("sodiumContent", "") ?: ""
        val saturatedFat = nutrition?.optString("saturatedFatContent", "") ?: ""
        val cholesterol = nutrition?.optString("cholesterolContent", "") ?: ""

        // Category / course
        val category = obj.optString("recipeCategory", "").trim()
        val cuisine = obj.optString("recipeCuisine", "").trim()

        // Keywords as tags
        // Keywords from the source site are intentionally ignored —
        // collections are curated by the user, not imported

        // Rating
        val ratingObj = obj.optJSONObject("aggregateRating")
        val rawRating = ratingObj?.optString("ratingValue", "")?.toFloatOrNull() ?: 0f
        val ratingMax = ratingObj?.optString("bestRating", "5")?.toFloatOrNull() ?: 5f
        val rating = if (ratingMax > 0) (rawRating / ratingMax * 10f).coerceIn(0f, 10f) else 0f

        return Recipe(
            title = name,
            course = category,
            cuisine = cuisine,
            ingredients = ingredients,
            directions = directions,
            collections = collections,
            prepTimeMinutes = prepTime,
            cookTimeMinutes = cookTime,
            totalTimeMinutes = totalTime,
            servings = servings,
            sourceUrl = sourceUrl,
            calories = calories,
            protein = protein,
            carbohydrate = carbs,
            fat = fat,
            fiber = fiber,
            sugar = sugar,
            sodium = sodium,
            saturatedFat = saturatedFat,
            cholesterol = cholesterol,
            rating = rating
        )
    }

    /** Parses ISO 8601 duration strings like PT1H30M or PT45M into total minutes. */
    private fun parseDurationMinutes(duration: String): Int {
        if (duration.isBlank()) return 0
        var hours = 0
        var minutes = 0
        val hourMatch = Regex("""(\d+)H""").find(duration)
        val minMatch = Regex("""(\d+)M""").find(duration)
        hourMatch?.groupValues?.get(1)?.toIntOrNull()?.let { hours = it }
        minMatch?.groupValues?.get(1)?.toIntOrNull()?.let { minutes = it }
        return hours * 60 + minutes
    }
}
