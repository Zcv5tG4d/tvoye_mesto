package com.example.regina_app.domain.model

object EmojiScale {
    data class EmojiItem(val index: Int, val emoji: String, val label: String, val colorHex: String)

    val entries = listOf(
        EmojiItem(1,  "\uD83D\uDE2D", "агония",   "FF3B30"), // 😭
        EmojiItem(2,  "\uD83D\uDE1E", "уныние",   "FF6B35"), // 😞
        EmojiItem(3,  "\uD83D\uDE14", "грусть",   "FF9500"), // 😔
        EmojiItem(4,  "\uD83D\uDE10", "пустота",  "FFCC00"), // 😐
        EmojiItem(5,  "\uD83D\uDE36", "туман",    "A0A0B8"), // 😶
        EmojiItem(6,  "\uD83D\uDE42", "спокойно", "6B4A7A"), // 🙂
        EmojiItem(7,  "\uD83D\uDE0A", "тепло",    "A080B8"), // 😊
        EmojiItem(8,  "\uD83D\uDE04", "радость",  "D4B8E8"), // 😄
        EmojiItem(9,  "\uD83E\uDD29", "восторг",  "BF5FFF"), // 🤩
        EmojiItem(10, "\uD83C\uDF1F", "эйфория",  "FFD700")  // 🌟
    )
}
