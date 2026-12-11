package com.example.project

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import java.io.File


class PlanDatabaseHelper(context: Context) : SQLiteOpenHelper(context, "student.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
        CREATE TABLE plans (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            title TEXT NOT NULL,
            text TEXT NOT NULL,
            beginDate INTEGER NOT NULL,
            endDate INTEGER NOT NULL,
            address TEXT,
            latitude REAL,
            longitude REAL,
            images TEXT
        );
        """.trimIndent())
    }


    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS plans")
        onCreate(db)
    }

    fun insert(plan: Plan): Long {
        val values = ContentValues().apply {
            put("title", plan.title)
            put("text", plan.text)
            put("beginDate", plan.beginDate)
            put("endDate", plan.endDate)
            put("address", plan.address)
            put("latitude", plan.latitude)
            put("longitude", plan.longitude)
            put("images", plan.images.joinToString("|"))
        }
        //return new id
        return writableDatabase.insert("plans", null, values)
    }

    fun delete(id: Long): Boolean {
        val deletedRows = writableDatabase.delete(
            "plans",
            "id = ?",
            arrayOf(id.toString())
        )
        //return deleted rows count
        return deletedRows > 0
    }

    fun update(plan: Plan): Boolean {
        val values = ContentValues().apply {
            put("title", plan.title)
            put("text", plan.text)
            put("beginDate", plan.beginDate)
            put("endDate", plan.endDate)
            put("address", plan.address)
            put("latitude", plan.latitude)
            put("longitude", plan.longitude)
            put("images", plan.images.joinToString("|"))
        }

        val updatedRows = writableDatabase.update(
            "plans",
            values,
            "id = ?",
            arrayOf(plan.id.toString())
        )
        //return updated rows count
        return updatedRows > 0
    }

    fun select(): MutableList<Plan> {
        val list = mutableListOf<Plan>()
        val cursor = readableDatabase.rawQuery("SELECT * FROM plans ORDER BY beginDate ASC, title ASC, id ASC", null)

        while (cursor.moveToNext()) {
            val plan = Plan().apply {
                id = cursor.getLong(cursor.getColumnIndexOrThrow("id"))
                title = cursor.getString(cursor.getColumnIndexOrThrow("title"))
                text = cursor.getString(cursor.getColumnIndexOrThrow("text"))
                beginDate = cursor.getLong(cursor.getColumnIndexOrThrow("beginDate"))
                endDate = cursor.getLong(cursor.getColumnIndexOrThrow("endDate"))
                address = cursor.getString(cursor.getColumnIndexOrThrow("address")) ?: ""
                latitude = cursor.getDouble(cursor.getColumnIndexOrThrow("latitude"))
                longitude = cursor.getDouble(cursor.getColumnIndexOrThrow("longitude"))

                val imgStr = cursor.getString(cursor.getColumnIndexOrThrow("images")) ?: ""
                if (imgStr.isNotEmpty()) {
                    images.addAll(imgStr.split("|")) // 다시 리스트로 복원
                }
            }
            list.add(plan)
        }
        cursor.close()
        return list
    }

    fun select(keyword: String): MutableList<Plan> {
        val list = mutableListOf<Plan>()
        val cursor = readableDatabase.rawQuery(
            "SELECT * FROM plans WHERE title LIKE ? OR text LIKE ? ORDER BY beginDate ASC, title ASC, id ASC",
            arrayOf("%$keyword%", "%$keyword%")
        )

        while (cursor.moveToNext()) {
            val plan = Plan().apply {
                id = cursor.getLong(cursor.getColumnIndexOrThrow("id"))
                title = cursor.getString(cursor.getColumnIndexOrThrow("title"))
                text = cursor.getString(cursor.getColumnIndexOrThrow("text"))
                beginDate = cursor.getLong(cursor.getColumnIndexOrThrow("beginDate"))
                endDate = cursor.getLong(cursor.getColumnIndexOrThrow("endDate"))
                address = cursor.getString(cursor.getColumnIndexOrThrow("address")) ?: ""
                latitude = cursor.getDouble(cursor.getColumnIndexOrThrow("latitude"))
                longitude = cursor.getDouble(cursor.getColumnIndexOrThrow("longitude"))

                val imgStr = cursor.getString(cursor.getColumnIndexOrThrow("images")) ?: ""
                if (imgStr.isNotEmpty()) {
                    images.addAll(imgStr.split("|")) // 다시 리스트로 복원
                }
            }
            list.add(plan)
        }
        cursor.close()
        return list
    }

    fun select(targetId: Long): Plan? {
        val cursor = readableDatabase.rawQuery(
            "SELECT * FROM plans WHERE id = ?",
            arrayOf(targetId.toString())
        )

        var plan: Plan? = null
        if (cursor.moveToFirst()) {
            plan = Plan().apply {
                id = cursor.getLong(cursor.getColumnIndexOrThrow("id"))
                title = cursor.getString(cursor.getColumnIndexOrThrow("title"))
                text = cursor.getString(cursor.getColumnIndexOrThrow("text"))
                beginDate = cursor.getLong(cursor.getColumnIndexOrThrow("beginDate"))
                endDate = cursor.getLong(cursor.getColumnIndexOrThrow("endDate"))
                address = cursor.getString(cursor.getColumnIndexOrThrow("address")) ?: ""
                latitude = cursor.getDouble(cursor.getColumnIndexOrThrow("latitude"))
                longitude = cursor.getDouble(cursor.getColumnIndexOrThrow("longitude"))

                val imgStr = cursor.getString(cursor.getColumnIndexOrThrow("images")) ?: ""
                if (imgStr.isNotEmpty()) {
                    images.addAll(imgStr.split("|"))
                }
            }
        }
        cursor.close()
        return plan
    }

    fun cleanOrphanImages(context: Context) {
        val validPaths = select()
            .flatMap { it.images }
            .mapNotNull { Uri.parse(it).path }
            .toSet()

        context.filesDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith("img_") && file.absolutePath !in validPaths) {
                file.delete()
            }
        }
    }
}
