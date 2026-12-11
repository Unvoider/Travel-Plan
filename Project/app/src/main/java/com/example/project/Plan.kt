package com.example.project

import java.io.Serializable
import java.text.SimpleDateFormat
import java.util.Calendar

data class Plan(
    var id: Long = 0L,
    var title: String = "",
    var text: String = "",
    var address: String = "",
    var latitude: Double = 0.0,
    var longitude: Double = 0.0,
    var beginDate: Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis,
    var endDate: Long = beginDate,
    val images: MutableList<String> = mutableListOf()
) {    //for getSerializableExtra
    companion object {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd")
        val timeFormat = SimpleDateFormat("HH:mm")
    }
}