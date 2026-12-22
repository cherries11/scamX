package org.setu.scamdetector.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import org.setu.scamdetector.databinding.CardScanResultBinding
import org.setu.scamdetector.models.ScanResultModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// callbacks the activity must implement to respond to card taps and deletes
interface ScamListener {
    fun onScamClick(scam: ScanResultModel)
    fun onScamDelete(scam: ScanResultModel)
}

// RecyclerView adapter inflates a card for each saved scan
class ScanHistoryAdapter(private var scams: MutableList<ScanResultModel>,
                         private val listener: ScamListener) :
        RecyclerView.Adapter<ScanHistoryAdapter.MainHolder>() {

    // add the card layout and wrap it in a ViewHolder
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MainHolder {
        val binding = CardScanResultBinding
                .inflate(LayoutInflater.from(parent.context), parent, false)

        return MainHolder(binding)
    }

    // bind the scan at this position to the card
    override fun onBindViewHolder(holder: MainHolder, position: Int) {
        val scam = scams[holder.adapterPosition]
        holder.bind(scam, listener)
    }

    // total number of scans to display
    override fun getItemCount(): Int = scams.size

    // holds a reference to the card view for each scan row
    class MainHolder(private val binding : CardScanResultBinding) :
            RecyclerView.ViewHolder(binding.root) {

        // populates the card with data from a single scan result
        fun bind(scam: ScanResultModel, listener: ScamListener) {
            val context = binding.root.context

            // fill in the card text
            binding.scamTitle.text = scam.title
            binding.description.text = scam.description

            // red border for scams and green for safe messages on card
            val borderColor = if (scam.isScam)
                context.getColor(android.R.color.holo_red_dark)
            else
                context.getColor(android.R.color.holo_green_dark)
            binding.statusBorder.setBackgroundColor(borderColor)

            //show timestamp
            val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
            binding.timestamp.text = dateFormat.format(Date(scam.timestamp))

            // set up click and delete listeners for this card
            binding.root.setOnClickListener { listener.onScamClick(scam) }
            binding.deleteButton.setOnClickListener { listener.onScamDelete(scam) }

            // bigger text and more padding in accessible mode
            if (org.setu.scamdetector.activities.SettingsActivity.isAccessibleMode(context)) {
                binding.scamTitle.textSize = 18f
                binding.description.textSize = 20f
                binding.description.setTypeface(null, android.graphics.Typeface.BOLD)
                binding.timestamp.textSize = 14f
                binding.root.setPadding(32, 32, 32, 32)
            }
        }
    }
}
