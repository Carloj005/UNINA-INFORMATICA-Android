# UNINA Informatica — App Android Nativa

App Android nativa (**Kotlin + Jetpack Compose + Material 3**) per gli studenti di Informatica dell'Università degli Studi di Napoli Federico II, alimentata a **costo server zero** dal feed statico `api/v1/` pubblicato su GitHub Pages dal repository [Carloj005/UNINA-INFORMATICA](https://github.com/Carloj005/UNINA-INFORMATICA).

## Funzionalità Principali

- **Zero backend e zero rate-limit su `eduroam`:** sincronizzazione incrementale tramite `api/v1/meta.json` (< 1.2 KB) con cache SQLite (`Room` + ricerca FTS4).
- **Navigazione a 5 Tab:** `Oggi` · `Archivio` · `Corsi` · `Agenda` · `Hub`.
- **Lettore nativo multi-formato:**
  - **PDF Viewer nativo (`PdfRenderer`)** con zoom, salto pagina, salvataggio automatico ultima pagina (*Continua a leggere*), **Dark Mode intelligente** per slide bianche e switch **1-tap EN ↔ IT**.
  - **Syntax highlighting** per sorgenti (`.c`, `.java`, `.js`, `.ts`, `.sql`, `.pro`, `.lisp`, `.md`).
  - **Navigatore ZIP in-app** per esplorare pacchetti di esercizi senza estrazione esterna.
- **Offline LFS-safe & Full-Text Search:** download selettivo per singolo file con indicizzazione testo locale (PDFBox-Android + Room FTS4) per cercare argomenti dentro i PDF salvati e saltare direttamente alla pagina.
- **Notifiche `WorkManager` & Widget Home (`Jetpack Glance`):** nuovi materiali nei corsi fissati, promemoria esami (-7g/-1g), variazioni calendario DIETI, stato servizi UNINA e due widget per la Home (`Prossimo Esame` e `Lezioni di Oggi`).
- **Carriera & Studio:** Libretto voti locale, formula ufficiale di laurea **Federico II (Sez. 11 Guida 2026/2027)** con simulatore *"What-If"*, grafo propedeuticità & 180 CFU, checklist di studio per corso, **Flashcard Orali** generate dai Markdown `esami/orale/` e **Timer Pomodoro**.
- **Campus, Community & Backup:** Mappe zoomabili MSA/Via Claudio + ricerca aule con navigazione Google Maps, bacheca richieste community, **Android Share Sheet**, App Shortcuts, export/import backup JSON locale e login **GitHub OAuth Device Flow** opzionale (token cifrato in Android Keystore, creazione Issue nativa e backup su Gist privato).
- **Auto-updater in-app:** controllo nuove release GitHub con verifica integrità SHA-256.

## Build Locale

Requisiti: **JDK 17+ / 21**, **Android SDK (API 36)** configurato in `local.properties`.

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
