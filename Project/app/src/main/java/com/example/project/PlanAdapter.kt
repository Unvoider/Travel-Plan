package com.example.project

import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import com.example.project.databinding.ItemPlanBinding

//ViewHolder
class ItemPlanViewHolder(val binding: ItemPlanBinding): RecyclerView.ViewHolder(binding.root)

//Adapter
class PlanAdapter(val plans: MutableList<Plan>): RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        ItemPlanViewHolder(ItemPlanBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val binding = (holder as ItemPlanViewHolder).binding
        val plan = plans[position]
        binding.itemTitle.text = plan.title
        binding.itemText.text = plan.text

        binding.itemRoot.setOnClickListener { view ->
            val currentPos = holder.bindingAdapterPosition
            if (currentPos != RecyclerView.NO_POSITION) {
                val context = view.context
                val intent = Intent(context, PlanActivity::class.java)
                intent.putExtra("plan_id", plans[currentPos].id)
                context.startActivity(intent)
            }
        }

        binding.editItemBtn.setOnClickListener { view ->
            val currentPos = holder.bindingAdapterPosition
            if (currentPos != RecyclerView.NO_POSITION) {
                val context = view.context
                val intent = Intent(context, EditPlanActivity::class.java)
                intent.putExtra("plan_id", plans[currentPos].id)
                context.startActivity(intent)
            }
        }

        binding.deleteItemBtn.setOnClickListener { view ->
            val currentPos = holder.bindingAdapterPosition
            if (currentPos != RecyclerView.NO_POSITION) {
                val targetPlan = plans[currentPos]
                val context = view.context

                AlertDialog.Builder(context).run {
                    setIcon(android.R.drawable.ic_dialog_alert)
                    setTitle(context.getString(R.string.delete_plan))
                    setMessage(R.string.delete_plan_confirm)
                    setPositiveButton(context.getString(R.string.yes)) { _, _ ->
                        val dbHelper = PlanDatabaseHelper(context)
                        dbHelper.delete(targetPlan.id)
                        plans.removeAt(currentPos)
                        notifyDataSetChanged()
                    }
                    setNegativeButton(context.getString(R.string.no), null)
                    setCancelable(true)
                    show()
                }.setCanceledOnTouchOutside(true)
            }
        }
    }

    override fun getItemCount(): Int = plans.size
}