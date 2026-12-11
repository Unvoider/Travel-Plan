package com.example.project

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.project.Plan.Companion.dateFormat
import com.example.project.Plan.Companion.timeFormat
import com.example.project.databinding.ActivityMainBinding
import com.example.project.databinding.ActivityPlanBinding
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import java.text.DateFormat
import java.util.Locale

class PlanActivity : AppCompatActivity(), OnMapReadyCallback {
    val dbHelper by lazy { PlanDatabaseHelper(this) }
    lateinit var plan: Plan

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        //view binding
        val binding = ActivityPlanBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        //load plan
        val planId = intent.getLongExtra("plan_id", -1)
        val selectedPlan = dbHelper.select(planId)
        if(selectedPlan != null)
            plan = selectedPlan
        else
            plan = Plan()

        //toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.collapsingToolbarLayout.title = plan.title

        //viewpager2
        binding.viewpager.adapter = ImageAdapter(plan.images)

        //map
        if (plan.address.isBlank()) {
            binding.mapLayout.visibility = View.GONE
        } else {
            binding.mapLayout.visibility = View.VISIBLE

            (supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment)
                .getMapAsync(this)

            //map overlay(stop from scrolling)
            val scrollView = binding.scrollView
            val mapOverlay = binding.mapOverlay
            mapOverlay.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                        scrollView.requestDisallowInterceptTouchEvent(true)
                        false
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        scrollView.requestDisallowInterceptTouchEvent(false)
                        false
                    }
                    else -> false
                }
            }

            binding.openMapBtn.setOnClickListener {
                val label = Uri.encode(plan.address.ifBlank { plan.title })
                val geoUri = Uri.parse("geo:${plan.latitude},${plan.longitude}?q=${plan.latitude},${plan.longitude}($label)")
                val intent = Intent(Intent.ACTION_VIEW, geoUri)
                intent.setPackage("com.google.android.apps.maps")
                if (intent.resolveActivity(packageManager) != null) {
                    startActivity(intent)
                }
            }
        }

        //view settings
        binding.beginDateText.setText(dateFormat.format(plan.beginDate))
        binding.beginTimeText.setText(timeFormat.format(plan.beginDate))
        binding.endDateText.setText(dateFormat.format(plan.endDate))
        binding.endTimeText.setText(timeFormat.format(plan.endDate))
        binding.text.setText(plan.text)
    }

    //toolbar create menu(search view)
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_plan, menu)
        return super.onCreateOptionsMenu(menu)
    }

    //toolbar menu(edit plan)
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.edit_plan -> {
                val intent: Intent = Intent(this, EditPlanActivity::class.java)
                intent.putExtra("plan_id", plan.id)
                startActivity(intent)
                finish()
            }
            R.id.delete_plan -> {
                AlertDialog.Builder(this).run {
                    setIcon(android.R.drawable.ic_dialog_alert)
                    setTitle(getString(R.string.delete_plan))
                    setMessage(R.string.delete_plan_confirm)
                    setPositiveButton(getString(R.string.yes)) { _, _ ->
                        dbHelper.delete(plan.id)
                        finish()
                    }
                    setNegativeButton(context.getString(R.string.no), null)
                    setCancelable(true)
                    show()
                }.setCanceledOnTouchOutside(true)
            }
        }
        return super.onOptionsItemSelected(item)
    }

    //functions for google map
    private var googleMap: GoogleMap? = null
    private val fused by lazy { LocationServices.getFusedLocationProviderClient(this) }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        placeMarkerAndMove(
            LatLng(plan.latitude, plan.longitude),
            plan.address
        )
    }

    private fun placeMarkerAndMove(latLng: LatLng, label: String) {
        googleMap?.clear()
        googleMap?.addMarker(
            MarkerOptions()
                .position(latLng)
                .title(label)
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
        )
        googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f))
    }

}