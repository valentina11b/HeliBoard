// SPDX-License-Identifier: GPL-3.0-only

package helium314.keyboard.keyboard.clipboard

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import helium314.keyboard.latin.ClipboardHistoryEntry
import helium314.keyboard.latin.ClipboardHistoryManager
import androidx.core.graphics.ColorUtils
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.settings.Settings

class ClipboardAdapter(
       val clipboardLayoutParams: ClipboardLayoutParams,
       val keyEventListener: OnKeyEventListener
) : RecyclerView.Adapter<ClipboardAdapter.ViewHolder>() {

    var clipboardHistoryManager: ClipboardHistoryManager? = null

    var pinnedIconResId = 0
    var itemBackgroundId = 0
    var itemTypeFace: Typeface? = null
    var itemTextColor = 0
    var itemTextSize = 0f
    var itemHeight = 0

    /** Shows only pinned clips, the positions then differ from the history's. */
    var pinnedOnly = false
        @SuppressLint("NotifyDataSetChanged")
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.clipboard_entry_key, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.setContent(getItem(position))
    }

    private fun pinnedPositions(): List<Int> {
        val manager = clipboardHistoryManager ?: return emptyList()
        return (0 until manager.getHistorySize()).filter { manager.getHistoryEntry(it)?.isPinned == true }
    }

    private fun getItem(position: Int): ClipboardHistoryEntry? {
        val manager = clipboardHistoryManager ?: return null
        return if (pinnedOnly) pinnedPositions().getOrNull(position)?.let { manager.getHistoryEntry(it) }
            else manager.getHistoryEntry(position)
    }

    override fun getItemCount() = if (pinnedOnly) pinnedPositions().size else clipboardHistoryManager?.getHistorySize() ?: 0

    inner class ViewHolder(
            view: View
    ) : RecyclerView.ViewHolder(view), View.OnClickListener, View.OnTouchListener, View.OnLongClickListener {

        private val pinnedIconView: ImageView
        private val contentTextView: TextView
        private val contentImageView: ImageView

        init {
            view.apply {
                setOnClickListener(this@ViewHolder)
                setOnTouchListener(this@ViewHolder)
                setOnLongClickListener(this@ViewHolder)
                isHapticFeedbackEnabled = false
            }
            val colors = Settings.getValues().mColors
            val density = view.resources.displayMetrics.density
            val card = GradientDrawable().apply {
                cornerRadius = 16 * density
                setColor(colors.get(ColorType.KEY_BACKGROUND))
                setStroke((1 * density).toInt(), ColorUtils.setAlphaComponent(colors.get(ColorType.KEY_TEXT), 0x50))
            }
            view.background = RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(colors.get(ColorType.KEY_TEXT), 0x30)), card, null)
            view.clipToOutline = true // images get the rounded corners too
            pinnedIconView = view.findViewById<ImageView>(R.id.clipboard_entry_pinned_icon).apply {
                visibility = View.GONE
                setImageResource(pinnedIconResId)
            }
            contentTextView = view.findViewById<TextView>(R.id.clipboard_entry_text_content).apply {
                typeface = Typeface.create(itemTypeFace, Typeface.NORMAL) // regular weight like Samsung's
                setTextColor(itemTextColor)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, itemTextSize * 0.85f)
                // only whole lines, the last one ellipsized
                addOnLayoutChangeListener { v, _, top, _, bottom, _, _, _, _ ->
                    val tv = v as TextView
                    val lines = ((bottom - top - tv.paddingTop - tv.paddingBottom) / tv.lineHeight).coerceAtLeast(1)
                    if (tv.maxLines != lines) tv.post { tv.maxLines = lines }
                }
            }
            contentImageView = view.findViewById(R.id.clipboard_entry_image_content)
            val gap = (4 * density).toInt()
            view.layoutParams = (view.layoutParams as RecyclerView.LayoutParams).apply {
                height = itemHeight
                setMargins(gap, gap, gap, gap)
            }
            colors.setColor(pinnedIconView, ColorType.CLIPBOARD_PIN)
        }

        fun setContent(historyEntry: ClipboardHistoryEntry?) {
            if (historyEntry == null) return
            itemView.tag = historyEntry.id
            if (historyEntry.filename != null) {
                historyEntry.setImageAndDescription(contentImageView, contentTextView)
            } else {
                contentTextView.text = historyEntry.text?.take(1000) // truncate displayed text for performance reasons
            }
            pinnedIconView.visibility = if (historyEntry.isPinned) View.VISIBLE else View.GONE
            // files without a preview show only their type and description
            contentImageView.visibility = if (historyEntry.filename != null && contentTextView.text.isNullOrEmpty()) View.VISIBLE else View.GONE
            contentTextView.visibility = if (contentTextView.text.isNullOrEmpty()) View.GONE else View.VISIBLE
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouch(view: View, event: MotionEvent): Boolean {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                keyEventListener.onKeyDown(view.tag as Long)
            }
            return false
        }

        override fun onClick(view: View) {
            keyEventListener.onKeyUp(view.tag as Long)
        }

        override fun onLongClick(view: View): Boolean {
            clipboardHistoryManager?.toggleClipPinned(view.tag as Long)
            return true
        }
    }
}
