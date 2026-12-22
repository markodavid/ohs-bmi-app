package com.example.ohsbmi.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.commit
import androidx.lifecycle.lifecycleScope
import com.example.ohsbmi.BmiApplication
import com.example.ohsbmi.R
import com.example.ohsbmi.data.FhirPatientRepository
import com.example.ohsbmi.databinding.ActivityQuestionnaireBinding
import com.google.android.fhir.datacapture.QuestionnaireFragment
import kotlinx.coroutines.launch
import org.hl7.fhir.r4.model.Enumerations
import org.hl7.fhir.r4.model.QuestionnaireResponse

class QuestionnaireActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQuestionnaireBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQuestionnaireBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val questionnaireJson = assets.open("bmi-questionnaire.json")
            .bufferedReader()
            .use { it.readText() }

        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                setReorderingAllowed(true)
                add(
                    R.id.fragment_container_view,
                    QuestionnaireFragment.builder()
                        .setQuestionnaire(questionnaireJson)
                        .setShowSubmitButton(true)
                        .build()
                )
            }
        }

        supportFragmentManager.setFragmentResultListener(
            QuestionnaireFragment.SUBMIT_REQUEST_KEY,
            this
        ) { _, _ ->
            val fragment = supportFragmentManager.findFragmentById(R.id.fragment_container_view)
                as? QuestionnaireFragment ?: return@setFragmentResultListener
            lifecycleScope.launch {
                val response = fragment.getQuestionnaireResponse()
                saveResponseToFhirEngine(response)
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private suspend fun saveResponseToFhirEngine(response: QuestionnaireResponse) {
        val answers = flattenAnswers(response.item)
        val given = answers["patient-given-name"]?.valueStringType?.value ?: ""
        val family = answers["patient-family-name"]?.valueStringType?.value ?: ""
        val birthDate = answers["patient-birth-date"]?.valueDateType?.valueAsString ?: ""
        val genderCode = answers["patient-gender"]?.valueCoding?.code
        val weightKg = answers["weight-kg"]?.valueDecimalType?.value?.toDouble()
        val heightCm = answers["height-cm"]?.valueDecimalType?.value?.toDouble()

        if (given.isBlank() || family.isBlank() || weightKg == null || heightCm == null) {
            Toast.makeText(
                this,
                "Completa nombre, apellido, peso y talla en el cuestionario.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val gender = when (genderCode) {
            "male" -> Enumerations.AdministrativeGender.MALE
            "female" -> Enumerations.AdministrativeGender.FEMALE
            "other" -> Enumerations.AdministrativeGender.OTHER
            else -> Enumerations.AdministrativeGender.UNKNOWN
        }

        val repo = FhirPatientRepository(BmiApplication.fhirEngine(this))
        val saved = repo.savePatientWithBmi(
            givenName = given,
            familyName = family,
            birthDateStr = birthDate,
            gender = gender,
            weightKg = weightKg,
            heightCm = heightCm
        )

        Toast.makeText(
            this,
            "Guardado ${saved.fullName} · IMC: ${saved.bmi} kg/m²",
            Toast.LENGTH_LONG
        ).show()
        finish()
    }

    private fun flattenAnswers(
        items: List<QuestionnaireResponse.QuestionnaireResponseItemComponent>
    ): Map<String, QuestionnaireResponse.QuestionnaireResponseItemAnswerComponent> {
        val map = mutableMapOf<String, QuestionnaireResponse.QuestionnaireResponseItemAnswerComponent>()
        for (item in items) {
            item.answerFirstRep?.let { ans ->
                if (!ans.isEmpty) {
                    map[item.linkId] = ans
                }
            }
            if (item.item.isNotEmpty()) {
                map.putAll(flattenAnswers(item.item))
            }
        }
        return map
    }
}
