package dev.bogda.drivenext.presentation.main.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dev.bogda.drivenext.R
import dev.bogda.drivenext.data.cars.Car
import dev.bogda.drivenext.databinding.ItemCarBinding

class CarAdapter(
    private val onBook: (Car) -> Unit,
    private val onDetails: (Car) -> Unit
) : ListAdapter<Car, CarAdapter.CarViewHolder>(CarDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CarViewHolder {
        val binding = ItemCarBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CarViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CarViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class CarViewHolder(
        private val binding: ItemCarBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(car: Car) = with(binding) {
            textModel.text = car.model
            textBrand.text = car.brand
            textPrice.text = root.context.getString(R.string.price_per_day, car.pricePerDay)
            textTransmission.text = car.transmission
            textFuel.text = car.fuel
            buttonBook.setOnClickListener { onBook(car) }
            buttonDetails.setOnClickListener { onDetails(car) }
        }
    }

    private object CarDiffCallback : DiffUtil.ItemCallback<Car>() {
        override fun areItemsTheSame(oldItem: Car, newItem: Car): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Car, newItem: Car): Boolean = oldItem == newItem
    }
}
