package com.example.ohsbmi.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ohsbmi.BmiApplication
import com.example.ohsbmi.R
import com.example.ohsbmi.data.BmiCalculator
import com.example.ohsbmi.data.BmiCategory
import com.example.ohsbmi.data.FhirPatientRepository
import com.example.ohsbmi.databinding.ActivityMainBinding
import com.example.ohsbmi.sync.HapiFhirSyncWorker
import com.google.android.fhir.sync.CurrentSyncJobStatus
import com.google.android.fhir.sync.Sync
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.hl7.fhir.r4.model.Enumerations

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var repository: FhirPatientRepository
    private val adapter = PatientBmiAdapter()

    private val genderOptions = listOf(
        "Masculino" to Enumerations.AdministrativeGender.MALE,
        "Femenino" to Enumerations.AdministrativeGender.FEMALE,
        "Otro" to Enumerations.AdministrativeGender.OTHER
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = FhirPatientRepository(BmiApplication.fhirEngine(this))

        setupServerSection()
        setupForm()
        setupRecyclerView()
        loadPatients()
    }

    override fun onResume() {
        super.onResume()
        loadPatients()
    }

    private fun setupServerSection() {
        binding.etServerUrl.setText(BmiApplication.getSavedServerUrl(this))

        binding.btnSync.setOnClickListener {
            val url = binding.etServerUrl.text?.toString()?.trim().orEmpty()
            if (url.isNotBlank()) {
                BmiApplication.saveServerUrl(this, url)
            }
            startHapiSync()
        }
    }

    private fun setupForm() {
        binding.spGender.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            genderOptions.map { it.first }
        )

        val bmiWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = updateLiveBmi()
        }
        binding.etWeightKg.addTextChangedListener(bmiWatcher)
        binding.etHeightCm.addTextChangedListener(bmiWatcher)

        binding.btnSavePatient.setOnClickListener {
            saveFromForm()
        }

        binding.btnOpenSdc.setOnClickListener {
            startActivity(Intent(this, QuestionnaireActivity::class.java))
        }
    }

    private fun setupRecyclerView() {
        binding.rvPatients.layoutManager = LinearLayoutManager(this)
        binding.rvPatients.adapter = adapter
    }

    private fun updateLiveBmi() {
        val weight = binding.etWeightKg.text?.toString()?.toDoubleOrNull()
        val height = binding.etHeightCm.text?.toString()?.toDoubleOrNull()
        val result = if (weight != null && height != null) {
            BmiCalculator.calculate(weight, height)
        } else {
            null
        }

        if (result == null) {
            binding.tvBmiValue.text = "IMC: -- kg/m²"
            binding.tvBmiCategory.text = "Ingresa peso y talla válidos"
            binding.tvBmiValue.setTextColor(ContextCompat.getColor(this, android.R.color.black))
        } else {
            binding.tvBmiValue.text = "IMC: ${result.bmi} kg/m²"
            binding.tvBmiCategory.text = result.category.labelEs
            val colorRes = when (result.category) {
                BmiCategory.UNDERWEIGHT -> R.color.bmi_underweight
                BmiCategory.NORMAL -> R.color.bmi_normal
                BmiCategory.OVERWEIGHT -> R.color.bmi_overweight
                BmiCategory.OBESITY -> R.color.bmi_obese
            }
            binding.tvBmiValue.setTextColor(ContextCompat.getColor(this, colorRes))
        }
    }

    private fun saveFromForm() {
        val given = binding.etGivenName.text?.toString()?.trim().orEmpty()
        val family = binding.etFamilyName.text?.toString()?.trim().orEmpty()
        val birthDate = binding.etBirthDate.text?.toString()?.trim().orEmpty()
        val weight = binding.etWeightKg.text?.toString()?.toDoubleOrNull()
        val height = binding.etHeightCm.text?.toString()?.toDoubleOrNull()

        if (given.isBlank() || family.isBlank()) {
            Toast.makeText(this, "Ingresa nombre y apellido del paciente", Toast.LENGTH_SHORT).show()
            return
        }
        if (weight == null || weight <= 0 || height == null || height <= 0) {
            Toast.makeText(this, "Ingresa peso (kg) y talla (cm) válidos", Toast.LENGTH_SHORT).show()
            return
        }

        val gender = genderOptions[binding.spGender.selectedItemPosition].second

        lifecycleScope.launch {
            val saved = repository.savePatientWithBmi(
                givenName = given,
                familyName = family,
                birthDateStr = birthDate,
                gender = gender,
                weightKg = weight,
                heightCm = height
            )
            Toast.makeText(
                this@MainActivity,
                "Guardado en FhirEngine: ${saved.fullName} (IMC ${saved.bmi})",
                Toast.LENGTH_LONG
            ).show()
            binding.etGivenName.text?.clear()
            binding.etFamilyName.text?.clear()
            binding.etWeightKg.text?.clear()
            binding.etHeightCm.text?.clear()
            loadPatients()
        }
    }

    private fun loadPatients() {
        lifecycleScope.launch {
            val list = repository.loadAllPatientSummaries()
            adapter.submitList(list)
        }
    }

    private fun startHapiSync() {
        binding.tvSyncStatus.text = "Estado: Sincronizando con HAPI FHIR..."
        lifecycleScope.launch {
            Sync.oneTimeSync<HapiFhirSyncWorker>(this@MainActivity).collectLatest { status ->
                when (status) {
                    is CurrentSyncJobStatus.Running -> {
                        binding.tvSyncStatus.text = "Estado: Sincronizando con HAPI FHIR..."
                    }
                    is CurrentSyncJobStatus.Succeeded -> {
                        binding.tvSyncStatus.text = "Estado: Sincronización completada con HAPI FHIR"
                        loadPatients()
                    }
                    is CurrentSyncJobStatus.Failed -> {
                        binding.tvSyncStatus.text = "Estado: Error al sincronizar (revisa Docker/URL)"
                    }
                    else -> Unit
                }
            }
        }
    }
}
