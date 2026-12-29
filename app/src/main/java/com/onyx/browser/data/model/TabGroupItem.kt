package com.onyx.browser.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "tab_groups")
data class TabGroupItem(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    var title: String = "Tab Group",
    var colorHex: String = DEFAULT_COLOR_ORANGE,
    var position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    var isCollapsed: Boolean = false
) {
    companion object {
        const val DEFAULT_COLOR_ORANGE = "#CD4400"
        const val COLOR_BLUE = "#434FCF"
        const val COLOR_GREEN = "#1C713D"
        const val COLOR_VIOLET = "#4B4D8D"
        const val COLOR_AMBER = "#745C00"
        const val COLOR_PINK = "#6C355B"
        const val COLOR_CYAN = "#0154CC"
        const val COLOR_CRIMSON = "#B4020E"

        val GROUP_COLORS = listOf(
            DEFAULT_COLOR_ORANGE,
            COLOR_BLUE,
            COLOR_GREEN,
            COLOR_VIOLET,
            COLOR_AMBER,
            COLOR_PINK,
            COLOR_CYAN,
            COLOR_CRIMSON
        )
    }
}
