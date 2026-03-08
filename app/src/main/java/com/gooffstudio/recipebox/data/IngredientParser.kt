package com.gooffstudio.recipebox.data

/**
 * Parses freeform ingredient strings into structured GroceryItem fields.
 * e.g. "2 cups flour, sifted" → amount=2.0, unit="cups", item="flour", prep="sifted"
 */
object IngredientParser {

    private val STANDARD_UNITS = setOf(
        "tsp", "teaspoon", "teaspoons",
        "tbsp", "tablespoon", "tablespoons",
        "cup", "cups",
        "fl oz", "fluid ounce", "fluid ounces",
        "oz", "ounce", "ounces",
        "lb", "lbs", "pound", "pounds",
        "g", "gram", "grams",
        "kg", "kilogram", "kilograms",
        "ml", "milliliter", "milliliters",
        "l", "liter", "liters",
        "pint", "pints",
        "quart", "quarts",
        "gallon", "gallons",
        "piece", "pieces",
        "slice", "slices",
        "clove", "cloves",
        "bunch", "bunches",
        "head", "heads",
        "can", "cans",
        "package", "packages", "pkg",
        "bag", "bags",
        "pinch", "pinches",
        "dash", "dashes",
        "handful", "handfuls",
        "stick", "sticks",
        "sprig", "sprigs"
    )

    data class ParsedIngredient(
        val amount: Float?,
        val unit: String,
        val itemName: String,
        val prepNotes: String
    )

    fun parse(raw: String): ParsedIngredient {
        val trimmed = raw.trim().removePrefix("-").removePrefix("•").trim()

        // Split on comma — everything after first comma is prep notes
        val commaIndex = trimmed.indexOf(',')
        val mainPart = if (commaIndex >= 0) trimmed.substring(0, commaIndex).trim() else trimmed
        val prepNotes = if (commaIndex >= 0) trimmed.substring(commaIndex + 1).trim() else ""

        val tokens = mainPart.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return ParsedIngredient(null, "", trimmed, "")

        var idx = 0

        // Parse amount (handles integers, decimals, fractions like 1/2, mixed like 1 1/2)
        val amount = parseAmount(tokens, idx).also { (_, advance) -> idx += advance }.first

        // Parse unit
        val unit = if (idx < tokens.size && tokens[idx].lowercase() in STANDARD_UNITS) {
            tokens[idx++].lowercase()
        } else ""

        // Remainder is the item name
        val itemName = tokens.drop(idx).joinToString(" ")
            .ifBlank { mainPart }

        return ParsedIngredient(amount, unit, itemName, prepNotes)
    }

    private fun parseAmount(tokens: List<String>, startIdx: Int): Pair<Float?, Int> {
        if (startIdx >= tokens.size) return Pair(null, 0)

        val first = tokens[startIdx]

        // Try fraction like "1/2"
        val fraction = parseFraction(first)
        if (fraction != null) {
            // Check for mixed number like "1 1/2" (next token is also a fraction)
            val next = tokens.getOrNull(startIdx + 1)
            val nextFraction = if (next != null) parseFraction(next) else null
            return if (nextFraction != null) {
                Pair(fraction + nextFraction, 2)
            } else {
                Pair(fraction, 1)
            }
        }

        // Try plain number
        val num = first.toFloatOrNull()
        if (num != null) {
            val next = tokens.getOrNull(startIdx + 1)
            val nextFraction = if (next != null) parseFraction(next) else null
            return if (nextFraction != null) {
                Pair(num + nextFraction, 2)
            } else {
                Pair(num, 1)
            }
        }

        return Pair(null, 0)
    }

    private fun parseFraction(token: String): Float? {
        val parts = token.split("/")
        if (parts.size != 2) return null
        val numerator = parts[0].toFloatOrNull() ?: return null
        val denominator = parts[1].toFloatOrNull() ?: return null
        if (denominator == 0f) return null
        return numerator / denominator
    }

    /** Scales an amount string given original and target serving counts. */
    fun scaleAmount(baseAmount: Float?, baseServings: Int, targetServings: Int): Float? {
        if (baseAmount == null || baseServings == 0) return baseAmount
        return baseAmount * targetServings.toFloat() / baseServings.toFloat()
    }

    /** Formats a float amount for display, avoiding unnecessary decimals. */
    fun formatAmount(amount: Float?): String {
        if (amount == null) return ""
        return if (amount == amount.toLong().toFloat()) {
            amount.toLong().toString()
        } else {
            // Try to express as a simple fraction for readability
            val common = toSimpleFraction(amount)
            common ?: "%.2f".format(amount).trimEnd('0').trimEnd('.')
        }
    }

    private fun toSimpleFraction(value: Float): String? {
        val denominators = listOf(2, 3, 4, 8)
        for (d in denominators) {
            val n = (value * d).toLong()
            if (n.toFloat() / d == value) {
                val whole = n / d
                val rem = n % d
                return when {
                    rem == 0L -> whole.toString()
                    whole == 0L -> "$rem/$d"
                    else -> "$whole $rem/$d"
                }
            }
        }
        return null
    }
}

/**
 * Maps common ingredient keywords to grocery categories.
 * Falls back to OTHER for anything not recognised.
 */
object CategoryGuesser {

    private val rules: List<Pair<GroceryCategory, List<String>>> = listOf(
        GroceryCategory.PRODUCE to listOf(
            "apple", "banana", "berry", "berries", "lemon", "lime", "orange",
            "grape", "mango", "peach", "pear", "plum", "melon", "pineapple",
            "lettuce", "spinach", "kale", "arugula", "cabbage", "broccoli",
            "cauliflower", "carrot", "celery", "cucumber", "tomato", "tomatoes",
            "onion", "shallot", "garlic", "ginger", "pepper", "zucchini",
            "squash", "potato", "potatoes", "yam", "sweet potato", "corn",
            "mushroom", "mushrooms", "avocado", "asparagus", "green bean",
            "pea", "peas", "leek", "herb", "basil", "cilantro", "parsley",
            "thyme", "rosemary", "mint", "dill", "chive", "scallion"
        ),
        GroceryCategory.MEAT_SEAFOOD to listOf(
            "chicken", "beef", "pork", "lamb", "turkey", "duck", "veal",
            "sausage", "bacon", "ham", "steak", "ground beef", "brisket",
            "salmon", "tuna", "shrimp", "cod", "tilapia", "halibut",
            "crab", "lobster", "clam", "oyster", "scallop", "anchovy",
            "sardine", "fish", "seafood", "chop", "roast", "rib"
        ),
        GroceryCategory.DAIRY_EGGS to listOf(
            "milk", "cream", "butter", "cheese", "yogurt", "egg", "eggs",
            "sour cream", "cream cheese", "cottage cheese", "ricotta",
            "mozzarella", "cheddar", "parmesan", "brie", "feta",
            "half and half", "whipped cream", "ice cream", "kefir"
        ),
        GroceryCategory.BAKERY to listOf(
            "bread", "bun", "roll", "bagel", "muffin", "croissant",
            "tortilla", "pita", "naan", "baguette", "loaf", "cake",
            "pastry", "pie crust", "biscuit", "crouton"
        ),
        GroceryCategory.FROZEN to listOf(
            "frozen", "ice cream"
        ),
        GroceryCategory.BEVERAGES to listOf(
            "water", "juice", "soda", "wine", "beer", "broth", "stock",
            "tea", "coffee", "milk", "coconut milk", "almond milk",
            "oat milk", "cider"
        ),
        GroceryCategory.SNACKS to listOf(
            "chip", "chips", "cracker", "crackers", "popcorn", "nut", "nuts",
            "pretzel", "granola bar", "trail mix", "chocolate", "candy"
        ),
        GroceryCategory.PANTRY to listOf(
            "flour", "sugar", "salt", "pepper", "oil", "vinegar", "sauce",
            "paste", "extract", "powder", "spice", "herb", "seasoning",
            "baking", "yeast", "honey", "syrup", "jam", "jelly", "nut butter",
            "peanut butter", "almond butter", "canned", "can of", "rice",
            "pasta", "noodle", "oat", "oats", "cereal", "bean", "beans",
            "lentil", "chickpea", "lemon juice", "soy sauce", "ketchup",
            "mustard", "mayonnaise", "dressing", "soup", "coconut"
        )
    )

    fun guess(itemName: String): GroceryCategory {
        val lower = itemName.lowercase()
        for ((category, keywords) in rules) {
            if (keywords.any { lower.contains(it) }) return category
        }
        return GroceryCategory.OTHER
    }
}
