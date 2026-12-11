package com.example.project

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project.databinding.ActivityMainBinding
import kotlin.jvm.java


class MainActivity : AppCompatActivity() {
    lateinit var binding: ActivityMainBinding
    var initTime = 0L

    val dbHelper by lazy { PlanDatabaseHelper(this) }

    val plans: MutableList<Plan> = mutableListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        //view binding
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        //load plans
        plans.addAll(dbHelper.select())
        if (savedInstanceState == null)
            Thread {
                PlanDatabaseHelper(this).cleanOrphanImages(this)
            }.start()

        //toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setTitle(R.string.main_toolbar)

        //recyclerview
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = PlanAdapter(plans)
        binding.recyclerView.addItemDecoration(
            DividerItemDecoration(
                this,
                LinearLayoutManager.VERTICAL
            )
        )

        //back button to close
        onBackPressedDispatcher.addCallback(this, object: OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if(System.currentTimeMillis() - initTime > 3000) {
                    Toast.makeText(this@MainActivity, getString(R.string.back_again_to_close), Toast.LENGTH_SHORT).show()
                    initTime = System.currentTimeMillis()
                }
                else {
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    override fun onResume() {
        super.onResume()
        plans.clear()
        plans.addAll(dbHelper.select())
        binding.recyclerView.adapter?.notifyDataSetChanged()
    }

    //toolbar create menu(search view)
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)

        val menuSearchItem = menu?.findItem(R.id.menu_search)
        val searchView = menuSearchItem?.actionView as SearchView

        searchView.setOnQueryTextListener(
            object : SearchView.OnQueryTextListener {
                override fun onQueryTextChange(newText: String?): Boolean {
                    plans.clear()
                    if (newText.isNullOrBlank()) {
                        plans.addAll(dbHelper.select())
                    } else {
                        plans.addAll(dbHelper.select(newText))
                    }
                    binding.recyclerView.adapter?.notifyDataSetChanged()
                    return true
                }
                override fun onQueryTextSubmit(query: String?): Boolean {
                    searchView.clearFocus()
                    return true
                }
            })
        return super.onCreateOptionsMenu(menu)
    }

    //toolbar menu(new plan)
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.new_plan -> {
                val intent: Intent = Intent(this, EditPlanActivity::class.java)
                startActivity(intent)
            }
        }
        return super.onOptionsItemSelected(item)
    }
}