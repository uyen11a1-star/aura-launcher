package com.aura.launcher.data

import androidx.compose.runtime.Immutable
import java.text.Normalizer

enum class AppCategory(val title: String) {
    GAME("Trò chơi"), MEDIA("Giải trí"), SOCIAL("Mạng xã hội"),
    NEWS("Tin tức"), MAPS("Bản đồ"), WORK("Công việc"), OTHER("Khác")
}

@Immutable
data class AppInfo(
    val packageName: String,
    val activity: String,
    val label: String,
    val category: AppCategory,
    val searchKey: String,
) {
    val key: String get() = "$packageName/$activity"
}

private val MARKS = Regex("\\p{Mn}+")

/** Bỏ dấu tiếng Việt + lowercase để tìm kiếm không phân biệt dấu. */
fun normalizeForSearch(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD)
        .replace(MARKS, "").replace('đ', 'd').replace('Đ', 'd').lowercase()
