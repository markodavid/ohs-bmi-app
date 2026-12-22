package com.example.ohsbmi.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.ohsbmi.data.BmiCalculator
import com.example.ohsbmi.data.PatientBmiSummary
import com.example.ohsbmi.databinding.ItemPatientBmiBinding

class PatientBmiAdapter : RecyclerView.Adapter<PatientBmiAdapter.ViewHolder>() {

    private val items = mutableListOf<PatientBmiSummary>()

    fun submitList(newItems: List<PatientBmiSummary>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPatientBmiBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(private val binding: ItemPatientBmiBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PatientBmiSummary) {
            binding.tvPatientName.text = "${item.fullName} (${item.genderLabel})"
            val weightText = item.weightKg?.let { "$it kg" } ?: "-- kg"
            val heightText = item.heightCm?.let { "$it cm" } ?: "-- cm"
            binding.tvPatientDetails.text = "Peso: $weightText · Talla: $heightText"

            val bmiValue = item.bmi
            if (bmiValue != null && item.weightKg != null && item.heightCm != null) {
                val category = BmiCalculator.calculate(item.weightKg, item.heightCm)?.category?.labelEs
                binding.tvPatientBmi.text = "IMC: $bmiValue kg/m²${category?.let { " · $it" } ?: ""}"
            } else if (bmiValue != null) {
                binding.tvPatientBmi.text = "IMC: $bmiValue kg/m²"
            } else {
                binding.tvPatientBmi.text = "IMC: --"
            }
        }
    }
}
