package com.superdenot.powerguard.ui.widget

/** Supported launcher-widget footprints, expressed in App Widget grid cells. */
enum class WidgetGridSize(val columns: Int, val rows: Int, val label: String) {
    TWO_BY_TWO(2, 2, "2×2"),
    FOUR_BY_ONE(4, 1, "4×1"),
    FOUR_BY_TWO(4, 2, "4×2")
}

enum class WidgetSkinId { MINIMAL_PRECISION }

/** A small descriptor keeps future skins additive without coupling them to rendering. */
data class WidgetSkin(
    val id: WidgetSkinId,
    val supportedSizes: Set<WidgetGridSize>
) {
    companion object {
        val MINIMAL_PRECISION = WidgetSkin(
            id = WidgetSkinId.MINIMAL_PRECISION,
            supportedSizes = WidgetGridSize.values().toSet()
        )
    }
}
