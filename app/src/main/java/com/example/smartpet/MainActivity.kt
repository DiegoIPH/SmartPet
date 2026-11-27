package com.example.smartpet

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: FeederViewModel
    private lateinit var containerSchedulesList: LinearLayout
    private lateinit var tvEmptySchedules: TextView

    private val btPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allGranted = grants.isNotEmpty() && grants.values.all { it }
        if (allGranted) {
            viewModel.connectToDevice("ComederoESP32")
        } else {
            Toast.makeText(this, "Se requieren permisos de Bluetooth", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        viewModel = ViewModelProvider(this)[FeederViewModel::class.java]

        val tvConnectionStatus = findViewById<TextView>(R.id.tvConnectionStatus)
        val btnConnectBt = findViewById<Button>(R.id.btnConnectBt)
        val tvCurrentWeight = findViewById<TextView>(R.id.tvCurrentWeight)
        val tvFeederStatus = findViewById<TextView>(R.id.tvFeederStatus)
        val etWeightLimit = findViewById<EditText>(R.id.etWeightLimit)
        val btnSaveWeightLimit = findViewById<Button>(R.id.btnSaveWeightLimit)
        val btnDispenseNow = findViewById<Button>(R.id.btnDispenseNow)
        val etNewSchedule = findViewById<EditText>(R.id.etNewSchedule)
        val btnAddSchedule = findViewById<Button>(R.id.btnAddSchedule)
        val btnSyncClock = findViewById<Button>(R.id.btnSyncClock)
        val tvRtcSynced = findViewById<TextView>(R.id.tvRtcSynced)

        tvEmptySchedules = findViewById(R.id.tvEmptySchedules)
        containerSchedulesList = findViewById(R.id.containerSchedulesList)

        btnDispenseNow.isEnabled = true
        btnDispenseNow.isClickable = true

        viewModel.uiState.observe(this) { state ->
            tvConnectionStatus.text = "Estado: ${state.connectionStatus}"
            btnConnectBt.text = if (state.isConnected) {
                "Reconectar a ComederoESP32"
            } else {
                "Conectar a ComederoESP32"
            }

            tvCurrentWeight.text = String.format(
                Locale.US,
                "Peso actual: %.3f lbs (Limite %.2f lbs)",
                state.weightLbs,
                state.weightLimitLbs
            )
            tvFeederStatus.text = "Dispensador: ${state.feederStatus}"
            tvRtcSynced.text = "Reloj DS3231: ${state.rtcSyncedText}"

            renderSchedulesList(state.schedules)

            state.lastError?.let { err ->
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
                viewModel.clearError()
            }
        }

        btnConnectBt.setOnClickListener {
            requestBtAndConnect()
        }

        btnSaveWeightLimit.setOnClickListener {
            viewModel.updateWeightLimit(etWeightLimit.text.toString())
            etWeightLimit.text.clear()
        }

        btnDispenseNow.setOnClickListener {
            Toast.makeText(this, "Solicitando dispensado...", Toast.LENGTH_SHORT).show()
            viewModel.dispenseNow()
        }

        btnAddSchedule.setOnClickListener {
            val rawTime = etNewSchedule.text.toString()
            viewModel.addSchedule(rawTime)
            etNewSchedule.text.clear()
        }

        btnSyncClock.setOnClickListener {
            viewModel.syncClockWithPhone()
        }
    }

    private fun renderSchedulesList(schedules: List<String>) {
        containerSchedulesList.removeAllViews()

        if (schedules.isEmpty()) {
            tvEmptySchedules.visibility = View.VISIBLE
            return
        }

        tvEmptySchedules.visibility = View.GONE
        val inflater = LayoutInflater.from(this)

        for (schedule in schedules) {
            val rowView = inflater.inflate(R.layout.item_schedule, containerSchedulesList, false)
            val tvScheduleTime = rowView.findViewById<TextView>(R.id.tvScheduleTime)
            val btnRemoveSchedule = rowView.findViewById<Button>(R.id.btnRemoveSchedule)

            tvScheduleTime.text = schedule
            btnRemoveSchedule.setOnClickListener {
                viewModel.removeSchedule(schedule)
            }

            containerSchedulesList.addView(rowView)
        }
    }

    private fun requestBtAndConnect() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            btPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN
                )
            )
        } else {
            viewModel.connectToDevice("ComederoESP32")
        }
    }
}