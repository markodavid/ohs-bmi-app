# OHS IMC & HAPI FHIR

Aplicación Android nativa construida con **Google Open Health Stack (Android FHIR SDK)** para registrar datos clínicos de pacientes, calcular el **Índice de Masa Corporal (IMC)** en tiempo real (y vía FHIRPath en SDC) y sincronizar recursos **FHIR R4** (`Patient` y `Observation`) con un servidor **HAPI FHIR** local en Docker.

## Arquitectura

![Arquitectura OHS IMC y HAPI FHIR](docs/architecture.svg)

> Versión interactiva: [docs/architecture.html](docs/architecture.html)

### Descripción de los componentes

1. **Personal de Salud** *(Actor externo)*: usuario clínico que ingresa los datos del paciente (nombre, apellido, fecha de nacimiento, género), peso y talla, consulta el IMC calculado y dispara la sincronización.
2. **`MainActivity`** (`ui/MainActivity.kt` + `data/BmiCalculator.kt`): pantalla principal de la app. Permite configurar la URL del servidor FHIR, calcular en tiempo real el IMC (`peso / talla_m²`) junto con su categoría clínica (*Bajo peso, Peso normal, Sobrepeso, Obesidad*), visualizar los pacientes registrados localmente, abrir el formulario SDC e iniciar la sincronización.
3. **`QuestionnaireActivity`** (`ui/QuestionnaireActivity.kt` + `assets/bmi-questionnaire.json`): implementa la captura estructurada de datos (**Structured Data Capture / SDC**) usando `QuestionnaireFragment`. Renderiza el cuestionario FHIR R4 y calcula automáticamente el IMC mediante una expresión **FHIRPath** (`sdc-questionnaire-calculatedExpression`).
4. **`FhirPatientRepository`** (`data/FhirPatientRepository.kt`): capa intermedia entre la interfaz y la base de datos local. Construye los recursos estándar **FHIR R4** (`Patient` y `Observation` de signos vitales con códigos LOINC `29463-7` peso, `8302-2` talla y `39156-5` IMC) y consulta `FhirEngine` para listar los resúmenes de pacientes.
5. **`FhirEngine (SQLite)`** (`BmiApplication.kt`): motor de persistencia local *offline-first* de Google Open Health Stack. Almacena los recursos `Patient` y `Observation` en SQLite en el dispositivo y registra los cambios locales pendientes para trabajar sin conexión.
6. **`HapiFhirSyncWorker`** (`sync/HapiFhirSyncWorker.kt`): worker en segundo plano basado en `FhirSyncWorker` y `WorkManager`. Envía los cambios locales pendientes en bundles (`PUT` / `PATCH`) al servidor, descarga recursos `Patient` y `Observation` mediante `ResourceParamsBasedDownloadWorkManager` y resuelve conflictos con `AcceptLocalConflictResolver`.
7. **HAPI FHIR Server (Docker)**: servidor central **FHIR R4** (`hapiproject/hapi:latest`) ejecutándose en Docker en el puerto `8090` (`http://localhost:8090/fhir/`, o `http://10.0.2.2:8090/fhir/` desde el emulador Android), donde se validan y persisten de forma centralizada los recursos sincronizados.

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
