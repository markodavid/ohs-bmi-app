# OHS IMC & HAPI FHIR

Aplicación Android nativa construida con **Google Open Health Stack (Android FHIR SDK)** para registrar datos clínicos de pacientes, calcular el **Índice de Masa Corporal (IMC)** en tiempo real (y vía FHIRPath en SDC) y sincronizar recursos **FHIR R4** (`Patient` y `Observation`) con un servidor **HAPI FHIR** local en Docker.

## Arquitectura (Archify)

![Arquitectura OHS IMC y HAPI FHIR](docs/architecture.svg)

> Versión interactiva: [docs/architecture.html](docs/architecture.html)

## Capturas de Pantalla

| Pantalla principal | Cálculo de IMC en tiempo real | Paciente guardado en FhirEngine | Cuestionario FHIR (SDC) |
|---|---|---|---|
| ![Pantalla principal](docs/screenshots/01-main-screen.png) | ![Cálculo de IMC](docs/screenshots/02-bmi-calculated.png) | ![Paciente guardado](docs/screenshots/03-saved-and-synced.png) | ![Cuestionario SDC](docs/screenshots/04-sdc-questionnaire.png) |

## Stack Tecnológico

- **Google Open Health Stack**:
  - `com.google.android.fhir:engine:1.2.0` (`FhirEngine` SQLite offline-first + `FhirSyncWorker`)
  - `com.google.android.fhir:data-capture:1.3.1` (`QuestionnaireFragment` + expresión `FHIRPath` para IMC)
- **Estándar FHIR R4 (LOINC)**:
  - `29463-7`: Peso corporal (`kg`)
  - `8302-2`: Talla corporal (`cm`)
  - `39156-5`: Índice de masa corporal (`kg/m2`)
- **Backend**: Servidor local **HAPI FHIR R4** (`hapiproject/hapi:latest`) en Docker.

## Cómo ejecutar

### 1. Levantar el servidor HAPI FHIR R4 en Docker

```bash
docker run -d --name hapi-fhir-server -p 8090:8080 -e hapi.fhir.fhir_version=R4 hapiproject/hapi:latest
```

Verifica que esté activo en `http://localhost:8090/fhir/metadata`.
*(Desde el emulador Android, la app apunta por defecto a `http://10.0.2.2:8090/fhir/`).*

### 2. Compilar e instalar la app Android

```bash
gradle testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
