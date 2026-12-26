package com.example.khata.domain

/** All 15 icon keys supported for categories (SPEC.md section 9). */
val CATEGORY_ICON_KEYS: List<String> = listOf(
    "fork", "house", "basket", "car", "ticket",
    "tag", "bolt", "heart", "book", "plane",
    "gift", "shirt", "cup", "work", "phone",
)

val DEFAULT_CATEGORY_ORDER: List<String> = listOf(
    "Food & Dining",
    "Housing & Rent",
    "Groceries",
    "Transport",
    "Leisure & Subs",
)

private val DEFAULT_NAME_TO_KEY = mapOf(
    "Food & Dining" to "fork",
    "Housing & Rent" to "house",
    "Groceries" to "basket",
    "Transport" to "car",
    "Leisure & Subs" to "ticket",
    "General" to "tag",
    "Settlement" to "check",
)

sealed interface ResolvedCategoryIcon {
    data class VectorKey(val key: String) : ResolvedCategoryIcon
    data class Emoji(val text: String) : ResolvedCategoryIcon
}

/**
 * Resolves a category's icon per SPEC.md section 9:
 * 1. Known vector key -> VectorKey(key)
 * 2. Settlement -> VectorKey("check")
 * 3. Default category name -> its vector key
 * 4. Saved emoji (non-ASCII string) -> Emoji(text)
 * 5. Fallback -> VectorKey("tag")
 */
fun resolveCategoryIcon(name: String, icon: String?): ResolvedCategoryIcon {
    val trimmed = icon?.trim().orEmpty()
    if (name == "Settlement") return ResolvedCategoryIcon.VectorKey("check")
    if (trimmed in CATEGORY_ICON_KEYS || trimmed == "check") {
        return ResolvedCategoryIcon.VectorKey(trimmed)
    }
    DEFAULT_NAME_TO_KEY[name]?.let { return ResolvedCategoryIcon.VectorKey(it) }
    if (trimmed.isNotEmpty() && trimmed.any { it.code > 127 }) {
        return ResolvedCategoryIcon.Emoji(trimmed)
    }
    return ResolvedCategoryIcon.VectorKey("tag")
}

/** Short chip label: text before " & ". */
fun categoryChipLabel(name: String): String = name.substringBefore(" & ").trim()

/** Orders categories: five defaults, then others by name, "General" last. */
fun sortCategoriesForPicker(names: List<String>): List<String> {
    val defaults = DEFAULT_CATEGORY_ORDER.filter { it in names }
    val others = names
        .filter { it !in DEFAULT_CATEGORY_ORDER && it != "General" }
        .sortedBy { it.lowercase() }
    val general = if ("General" in names) listOf("General") else emptyList()
    return defaults + others + general
}
