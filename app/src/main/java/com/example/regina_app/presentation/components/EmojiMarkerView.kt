package com.example.regina_app.presentation.components

import android.content.Context
import android.widget.TextView
import com.example.regina_app.R
import com.example.regina_app.domain.model.EmojiScale
import com.github.mikephil.charting.components.MarkerView
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.utils.MPPointF
import kotlin.math.roundToInt

class EmojiMarkerView(context: Context) : MarkerView(context, R.layout.marker_emoji) {

    private val emojiTextView: TextView = findViewById(R.id.emoji_text)

    override fun refreshContent(e: Entry, highlight: Highlight) {
        val idx = e.y.roundToInt().coerceIn(1, 10)
        emojiTextView.text = EmojiScale.entries[idx - 1].emoji
        super.refreshContent(e, highlight)
    }

    override fun getOffset(): MPPointF {
        // Центрируем эмодзи точно над точкой
        return MPPointF((-(width / 2)).toFloat(), (-height).toFloat() - 8f)
    }
}
