package dev.bogda.drivenext.presentation.main.settings

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import dev.bogda.drivenext.databinding.ItemSettingsMenuBinding

data class SettingsMenuItem(
    @StringRes val titleRes: Int,
    @DrawableRes val iconRes: Int,
    val showDividerAfter: Boolean = false,
    val onClick: (() -> Unit)? = null
)

class SettingsMenuAdapter(
    private val items: List<SettingsMenuItem>
) : RecyclerView.Adapter<SettingsMenuAdapter.SettingsMenuViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SettingsMenuViewHolder {
        val binding = ItemSettingsMenuBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SettingsMenuViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SettingsMenuViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class SettingsMenuViewHolder(
        private val binding: ItemSettingsMenuBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: SettingsMenuItem) = with(binding) {
            title.setText(item.titleRes)
            icon.setImageResource(item.iconRes)
            divider.isVisible = item.showDividerAfter
            root.isClickable = item.onClick != null
            root.isFocusable = item.onClick != null
            root.setOnClickListener { item.onClick?.invoke() }
        }
    }
}
