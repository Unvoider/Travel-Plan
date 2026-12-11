package com.example.project

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.project.databinding.ItemImageBinding

//ViewHolder
class ItemImageViewHolder(val binding: ItemImageBinding): RecyclerView.ViewHolder(binding.root)

//Adapter
class ImageAdapter(val images: MutableList<String>): RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        ItemImageViewHolder(ItemImageBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val binding = (holder as ItemImageViewHolder).binding

        val imageUri = Uri.parse(images[position])
        binding.image.setImageURI(imageUri)
    }

    override fun getItemCount(): Int = images.size
}