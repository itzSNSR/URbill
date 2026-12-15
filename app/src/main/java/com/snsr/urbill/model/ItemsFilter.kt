package com.snsr.urbill.model

/**
 * Pure rules for the Items list: which products a filter shows, when a filter must fall back to
 * All, and which empty state applies. Kept out of the composable so the hidden-filter regression
 * can be tested directly.
 */
object ItemsFilter {
    const val ALL = "all"
    const val HIDDEN = "hidden"

    /** Products a filter shows, before search. Hidden products appear only under [HIDDEN]. */
    fun visible(products: List<Product>, filter: String, search: String): List<Product> {
        val q = search.trim()
        return products
            .filter { p ->
                when (filter) {
                    HIDDEN -> p.archived
                    ALL -> !p.archived
                    else -> !p.archived && p.cats.contains(filter)
                }
            }
            .filter { p ->
                q.isEmpty() || p.name.contains(q, true) || p.barcodes.any { b -> b.contains(q) }
            }
    }

    /**
     * The filter to keep. When the last hidden product is unhidden, or the selected category no
     * longer exists, the list returns to All so the owner never sees an invisible filter above a
     * misleading empty state.
     */
    fun nextFilter(filter: String, hiddenCount: Int, categoryIds: Set<String>): String = when {
        filter == HIDDEN && hiddenCount == 0 -> ALL
        filter != ALL && filter != HIDDEN && filter !in categoryIds -> ALL
        else -> filter
    }

    /** The kind of empty state a list needs: search, hidden, category or catalogue. */
    fun emptyState(filter: String, searching: Boolean): String = when {
        searching -> "search"
        filter == HIDDEN -> "hidden"
        filter != ALL -> "category"
        else -> "catalogue"
    }
}
