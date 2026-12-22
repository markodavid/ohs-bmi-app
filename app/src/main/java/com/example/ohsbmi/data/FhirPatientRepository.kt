package com.example.ohsbmi.data

import com.google.android.fhir.FhirEngine
import com.google.android.fhir.search.search
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import org.hl7.fhir.r4.model.CodeableConcept
import org.hl7.fhir.r4.model.Coding
import org.hl7.fhir.r4.model.DateTimeType
import org.hl7.fhir.r4.model.Enumerations
import org.hl7.fhir.r4.model.HumanName
import org.hl7.fhir.r4.model.Observation
import org.hl7.fhir.r4.model.Patient
import org.hl7.fhir.r4.model.Quantity
import org.hl7.fhir.r4.model.Reference

data class PatientBmiSummary(
    val id: String,
    val fullName: String,
    val genderLabel: String,
    val weightKg: Double?,
    val heightCm: Double?,
    val bmi: Double?
)

class FhirPatientRepository(private val fhirEngine: FhirEngine) {

    suspend fun savePatientWithBmi(
        givenName: String,
        familyName: String,
        birthDateStr: String,
        gender: Enumerations.AdministrativeGender,
        weightKg: Double,
        heightCm: Double
    ): PatientBmiSummary {
        val patientId = UUID.randomUUID().toString()
        val patient = Patient().apply {
            id = patientId
            addName(
                HumanName().apply {
                    addGiven(givenName.trim())
                    family = familyName.trim()
                }
            )
            this.gender = gender
            parseDate(birthDateStr)?.let { birthDate = it }
        }

        val bmiResult = BmiCalculator.calculate(weightKg, heightCm)
        val now = DateTimeType.now()
        val patientRef = Reference("Patient/$patientId")

        val weightObs = createObservation(
            patientRef = patientRef,
            loincCode = "29463-7",
            display = "Body weight",
            value = weightKg,
            unit = "kg",
            ucumCode = "kg",
            effective = now
        )

        val heightObs = createObservation(
            patientRef = patientRef,
            loincCode = "8302-2",
            display = "Body height",
            value = heightCm,
            unit = "cm",
            ucumCode = "cm",
            effective = now
        )

        val resourcesToCreate = mutableListOf<org.hl7.fhir.r4.model.Resource>(
            patient,
            weightObs,
            heightObs
        )

        if (bmiResult != null) {
            val bmiObs = createObservation(
                patientRef = patientRef,
                loincCode = "39156-5",
                display = "Body mass index (BMI) [Ratio]",
                value = bmiResult.bmi,
                unit = "kg/m2",
                ucumCode = "kg/m2",
                effective = now
            )
            resourcesToCreate.add(bmiObs)
        }

        fhirEngine.create(*resourcesToCreate.toTypedArray())

        return PatientBmiSummary(
            id = patientId,
            fullName = "${givenName.trim()} ${familyName.trim()}".trim(),
            genderLabel = genderToSpanish(gender),
            weightKg = weightKg,
            heightCm = heightCm,
            bmi = bmiResult?.bmi
        )
    }

    suspend fun loadAllPatientSummaries(): List<PatientBmiSummary> {
        val patients = fhirEngine.search<Patient> {}.map { it.resource }
        val observations = fhirEngine.search<Observation> {}.map { it.resource }

        val obsByPatientId = observations.groupBy { obs ->
            obs.subject?.reference?.removePrefix("Patient/") ?: ""
        }

        return patients.map { patient ->
            val pid = patient.idElement.idPart
            val name = patient.nameFirstRep
            val fullName = listOfNotNull(
                name.givenAsSingleString.takeIf { it.isNotBlank() },
                name.family?.takeIf { it.isNotBlank() }
            ).joinToString(" ").ifBlank { "Paciente $pid" }

            val patientObs = obsByPatientId[pid].orEmpty()
            val weight = latestValueForLoinc(patientObs, "29463-7")
            val height = latestValueForLoinc(patientObs, "8302-2")
            val bmi = latestValueForLoinc(patientObs, "39156-5")
                ?: if (weight != null && height != null) BmiCalculator.calculate(weight, height)?.bmi else null

            PatientBmiSummary(
                id = pid,
                fullName = fullName,
                genderLabel = genderToSpanish(patient.gender),
                weightKg = weight,
                heightCm = height,
                bmi = bmi
            )
        }
    }

    private fun latestValueForLoinc(observations: List<Observation>, loincCode: String): Double? {
        return observations
            .lastOrNull { obs ->
                obs.code?.coding?.any { it.code == loincCode } == true
            }
            ?.valueQuantity
            ?.value
            ?.toDouble()
    }

    private fun createObservation(
        patientRef: Reference,
        loincCode: String,
        display: String,
        value: Double,
        unit: String,
        ucumCode: String,
        effective: DateTimeType
    ): Observation {
        return Observation().apply {
            id = UUID.randomUUID().toString()
            status = Observation.ObservationStatus.FINAL
            addCategory(
                CodeableConcept().addCoding(
                    Coding(
                        "http://terminology.hl7.org/CodeSystem/observation-category",
                        "vital-signs",
                        "Vital Signs"
                    )
                )
            )
            code = CodeableConcept().addCoding(
                Coding("http://loinc.org", loincCode, display)
            )
            subject = patientRef
            setEffective(effective)
            setValue(
                Quantity().apply {
                    this.value = BigDecimal.valueOf(value)
                    this.unit = unit
                    system = "http://unitsofmeasure.org"
                    code = ucumCode
                }
            )
        }
    }

    private fun parseDate(dateStr: String): Date? {
        return try {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr.trim())
        } catch (_: Exception) {
            null
        }
    }

    private fun genderToSpanish(gender: Enumerations.AdministrativeGender?): String =
        when (gender) {
            Enumerations.AdministrativeGender.MALE -> "Masculino"
            Enumerations.AdministrativeGender.FEMALE -> "Femenino"
            Enumerations.AdministrativeGender.OTHER -> "Otro"
            else -> "No especificado"
        }
}
