package com.example.project

import android.Manifest
import android.R.attr.label
import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import android.widget.DatePicker
import android.widget.TimePicker
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.project.Plan.Companion.dateFormat
import com.example.project.Plan.Companion.timeFormat
import com.example.project.databinding.ActivityEditPlanBinding
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import java.io.File
import java.util.Calendar
import java.util.Locale
import kotlin.text.format

class EditPlanActivity : AppCompatActivity(), OnMapReadyCallback {
    lateinit var binding: ActivityEditPlanBinding
    lateinit var plan: Plan
    var isPlanNew = true
    val dbHelper by lazy { PlanDatabaseHelper(this) }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        //view binding
        binding = ActivityEditPlanBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        //load plan
        val planId = intent.getLongExtra("plan_id", -1)
        val seletedPlan = dbHelper.select(planId)

        if(seletedPlan != null) {
            plan = seletedPlan
            isPlanNew = false

            binding.title.setText(plan.title)
            binding.text.setText(plan.text)
            binding.beginDateText.setText(dateFormat.format(plan.beginDate))
            binding.beginTimeText.setText(timeFormat.format(plan.beginDate))
            binding.endDateText.setText(dateFormat.format(plan.endDate))
            binding.endTimeText.setText(timeFormat.format(plan.endDate))
            binding.mapText.setText(plan.address)
        } else {
            plan = Plan()
            isPlanNew = true

            resetBeginDate()
            resetEndDate()
        }

        //toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setTitle(R.string.main_toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        //viewpager2
        binding.viewpager.adapter = EditImageAdapter(plan.images)

        //map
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

        //view interaction
        binding.beginDateText.setOnClickListener {
            getNewDate(plan.beginDate) { calendar ->
                plan.beginDate = calendar.timeInMillis
                binding.beginDateText.setText(dateFormat.format(calendar.time))
                fixDateRange(true)
            }
        }

        binding.beginTimeText.setOnClickListener {
            getNewTime(plan.beginDate) { calendar ->
                plan.beginDate = calendar.timeInMillis
                binding.beginTimeText.setText(timeFormat.format(calendar.time))
                fixDateRange(true)
            }
        }

        binding.deleteBeginDateBtn.setOnClickListener {
            resetBeginDate()
        }

        binding.endDateText.setOnClickListener {
            getNewDate(plan.endDate) { calendar ->
                plan.endDate = calendar.timeInMillis
                binding.endDateText.setText(dateFormat.format(calendar.time))
                fixDateRange(false)
            }
        }

        binding.endTimeText.setOnClickListener {
            getNewTime(plan.endDate) { calendar ->
                plan.endDate = calendar.timeInMillis
                binding.endTimeText.setText(timeFormat.format(calendar.time))
                fixDateRange(false)
            }
        }

        binding.deleteEndDateBtn.setOnClickListener {
            resetEndDate()
        }

        binding.deleteMapBtn.setOnClickListener {
            plan.address = ""
            plan.latitude = 0.0
            plan.longitude = 0.0
            binding.mapText.setText("")
            googleMap?.clear()
        }

        binding.galleryBtn.setOnClickListener {
            openFileLauncher.launch(arrayOf("image/*"))
        }

        //back button to close
        onBackPressedDispatcher.addCallback(this, object: OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                showExitDialog()
            }
        })
    }

    //toolbar up
    override fun onSupportNavigateUp(): Boolean {
        showExitDialog()
        return true
    }

    fun showExitDialog() {
        AlertDialog.Builder(this@EditPlanActivity).run {
            setIcon(android.R.drawable.ic_dialog_alert)
            setTitle(getString(R.string.not_saved))
            setMessage(R.string.not_saved_confirm)
            setPositiveButton(getString(R.string.yes)) { _, _ ->
                if(!isPlanNew) {
                    val intent = Intent(this@EditPlanActivity, PlanActivity::class.java)
                    intent.putExtra("plan_id", plan.id)
                    startActivity(intent)
                }
                finish()
            }
            setNegativeButton(getString(R.string.no), null)
            setCancelable(true)
            show()
        }.setCanceledOnTouchOutside(true)
    }

    //toolbar create plan
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_edit_plan, menu)	//리소스를 객체로 만들기
        return super.onCreateOptionsMenu(menu)
    }

    //toolbar save
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.save_plan -> {
                plan.title = binding.title.text.toString()
                plan.text = binding.text.text.toString()

                if(plan.title.isBlank()) {
                    val toast = Toast.makeText(this, R.string.empty_title, Toast.LENGTH_SHORT)
                    toast.show()
                }
                else if(plan.text.isBlank()) {
                    val toast = Toast.makeText(this, R.string.empty_text, Toast.LENGTH_SHORT)
                    toast.show()
                }
                else {
                    if (isPlanNew) {
                        val newId = dbHelper.insert(plan)
                        plan.id = newId
                    } else {
                        dbHelper.update(plan)
                    }

                    val intent = Intent(this, PlanActivity::class.java)
                    intent.putExtra("plan_id", plan.id)
                    startActivity(intent)
                    finish()
                }
            }
        }
        return super.onOptionsItemSelected(item)
    }

    //functions for date
    fun resetBeginDate() {
        plan.beginDate = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        binding.beginDateText.setText(dateFormat.format(plan.beginDate))
        binding.beginTimeText.setText(timeFormat.format(plan.beginDate))
    }

    fun resetEndDate() {
        plan.endDate = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        binding.endDateText.setText(dateFormat.format(plan.endDate))
        binding.endTimeText.setText(timeFormat.format(plan.endDate))
    }

    fun fixDateRange(isBegin: Boolean) {
        if (isBegin) {
            if (plan.endDate < plan.beginDate) {
                plan.endDate = plan.beginDate
                binding.endDateText.setText(dateFormat.format(plan.endDate))
                binding.endTimeText.setText(timeFormat.format(plan.endDate))
            }
        } else {
            if (plan.beginDate > plan.endDate) {
                plan.beginDate = plan.endDate
                binding.beginDateText.setText(dateFormat.format(plan.beginDate))
                binding.beginTimeText.setText(timeFormat.format(plan.beginDate))
            }
        }
    }

    fun getNewDate(date: Long, onDateSelected: (Calendar) -> Unit): Calendar {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = date

        DatePickerDialog(this, object : DatePickerDialog.OnDateSetListener {
            override fun onDateSet(view: DatePicker?, year: Int, month: Int, dayOfMonth: Int) {
                calendar.set(year, month, dayOfMonth)
                onDateSelected(calendar)
            }
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()

        return calendar
    }

    fun getNewTime(date: Long, onTimeSelected: (Calendar) -> Unit) {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = date

        TimePickerDialog(this@EditPlanActivity, object : TimePickerDialog.OnTimeSetListener {
            override fun onTimeSet(view: TimePicker?, hourOfDay: Int, minute: Int) {
                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                calendar.set(Calendar.MINUTE, minute)
                onTimeSelected(calendar)
            }
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show()
    }

    //functions for file launcher
    private val openFileLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument() // SAF
    ) { uri ->
        uri?.let {
            val fileName = "img_${System.currentTimeMillis()}.jpg"
            val destFile = File(filesDir, fileName)

            contentResolver.openInputStream(it)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            plan.images.add(Uri.fromFile(destFile).toString())
            binding.viewpager.adapter?.notifyItemInserted(plan.images.size - 1)
            binding.viewpager.setCurrentItem(plan.images.size - 1, true)
        }
    }

    //functions for google map
    private var googleMap: GoogleMap? = null
    private val fused by lazy { LocationServices.getFusedLocationProviderClient(this) }

    private val reqPerms = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { g ->
        val ok = g[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                g[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) showMyLocationOnMap() else
            Toast.makeText(this, getString(R.string.position_permission_needed), Toast.LENGTH_SHORT).show()
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        if (!isPlanNew && plan.address.isNotBlank()) {
            val savedLatLng = LatLng(plan.latitude, plan.longitude)
            map.addMarker(
                MarkerOptions()
                    .position(savedLatLng)
                    .title(plan.address)
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
            )
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(savedLatLng, 16f))
        } else {
            ensurePermissionThenShow()
        }

        map.setOnMapClickListener { latLng ->
            plan.latitude = latLng.latitude
            plan.longitude = latLng.longitude
            getAddressFromLatLng(latLng.latitude, latLng.longitude) { address ->
                plan.address = address
                binding.mapText.setText(address)
            }
            map.clear()
            googleMap?.addMarker(
                MarkerOptions()
                    .position(latLng)
                    .title(getString(R.string.selected_position))
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
            )
        }
    }

    private fun ensurePermissionThenShow() {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) showMyLocationOnMap()
        else reqPerms.launch(arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ))
    }

    private fun showMyLocationOnMap() {
        val granted = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!granted || googleMap == null) return

        googleMap?.isMyLocationEnabled = true

        //lastLocation
        fused.lastLocation.addOnSuccessListener { last ->
            if (last != null) placeMarkerAndMove(last, label = getString(R.string.my_position_recent))
        }

        //getCurrentLocation
        fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { current ->
                current?.let { placeMarkerAndMove(it, label = getString(R.string.my_position)) }
            }
            .addOnFailureListener {
                Toast.makeText(this, getString(R.string.position_unavailable), Toast.LENGTH_SHORT).show()
            }
    }

    private fun placeMarkerAndMove(loc: Location, label: String) {
        val latLng = LatLng(loc.latitude, loc.longitude)
        googleMap?.clear()
        googleMap?.addMarker(
            MarkerOptions()
                .position(latLng)
                .title(label)
                .snippet("±${loc.accuracy} m")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
        )
        googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f))
    }

    private fun getAddressFromLatLng(lat: Double, lng: Double, onResult: (String) -> Unit) {
        val geocoder = Geocoder(this, Locale.KOREA)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(lat, lng, 1) { addresses ->
                val addressText = addresses.firstOrNull()?.getAddressLine(0)
                    ?: getString(R.string.lnglat).format(lat, lng)
                runOnUiThread {
                    onResult(addressText)
                }
            }
        } else {
            Thread {
                try {
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(lat, lng, 1)
                    val addressText = addresses?.firstOrNull()?.getAddressLine(0)
                        ?: getString(R.string.lnglat).format(lat, lng)
                    runOnUiThread {
                        onResult(addressText)
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        onResult(getString(R.string.lnglat).format(lat, lng))
                    }
                }
            }.start()
        }
    }
}