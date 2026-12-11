package com.example.project

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.project.databinding.ItemEditImageBinding

//ViewHolder
class ItemEditImageViewHolder(val binding: ItemEditImageBinding): RecyclerView.ViewHolder(binding.root)

//Adapter
class EditImageAdapter(val images: MutableList<String>): RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        ItemEditImageViewHolder(ItemEditImageBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val binding = (holder as ItemEditImageViewHolder).binding

        val imageUri = Uri.parse(images[position])
        binding.image.setImageURI(imageUri)
        binding.deleteImageBtn.setOnClickListener {
            val curPos = holder.bindingAdapterPosition
            if (curPos != RecyclerView.NO_POSITION) {
                images.removeAt(curPos)
                notifyDataSetChanged()
            }
        }
    }

    override fun getItemCount(): Int = images.size
}