# Configurazione Firebase (Piano Gratuito Spark — 0 € garantiti)

Questa cartella contiene la configurazione Cloud Firestore per la sincronizzazione cloud dell'account Google in **UNINA Informatica Android**.

## Perché rimane al 100% nel piano gratuito Spark (senza carta di credito)

- **Firebase Authentication (Google Sign-In)**: gratuito fino a 50.000 utenti attivi/mese (Spark).
- **Cloud Firestore (piano Spark)**: 1 GiB storage, 50.000 letture/giorno, 20.000 scritture/giorno, 20.000 eliminazioni/giorno.
- **Architettura a singolo documento**: ogni studente salva il proprio backup in **1 solo documento** (`users/{uid}`) con dimensione massima blindata a **256 KB** nelle `firestore.rules`. Un login/ripristino consuma **1 lettura**, una sincronizzazione consuma **1 scrittura**.
- **Zero Cloud Functions / Zero Cloud Storage / Zero piano Blaze**: nessun servizio a consumo è usato o richiesto.

## Guida rapida setup (5 minuti su Firebase Console)

1. **Crea il progetto Firebase**
   - Apri https://console.firebase.google.com/ → **Aggiungi progetto** (es. `unina-informatica-app`).
   - Verifica che il piano resti **Spark (senza costi)** (disabilita Google Analytics se non necessario).

2. **Attiva Authentication → Google**
   - Nel menu laterale: **Build → Authentication → Inizia**.
   - Tab **Sign-in method** → abilita **Google**, imposta email di supporto e salva.

3. **Crea Cloud Firestore (regione Europa)**
   - **Build → Firestore Database → Crea database**.
   - Scegli regione europea (`eur3` o `europe-west1`) e avvia in **modalità produzione** (deny all iniziale).

4. **Pubblica le Security Rules (`firestore.rules`)**
   - Da terminale dentro questa cartella (`firebase/`):
     ```bash
     npx -y firebase-tools@latest login
     npx -y firebase-tools@latest use --add   # seleziona il tuo progetto
     npx -y firebase-tools@latest deploy --only firestore:rules
     ```
   - In alternativa, copia il contenuto di `firebase/firestore.rules` nella tab **Regole** di Firestore su Firebase Console e clicca **Pubblica**.

5. **Registra le app Android e gli SHA-1 / SHA-256**
   - In **Impostazioni progetto → Le tue app → Aggiungi app Android**:
     - App produzione: package `it.unina.informatica.app`
     - App debug (opzionale per test locali): package `it.unina.informatica.app.debug`
   - Aggiungi le impronte **SHA-1** e **SHA-256**:
     - Keystore debug locale: `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android`
     - Keystore release locale / upload key: `keytool -list -v -keystore <tuo-release.jks> -alias <alias>`
     - **Google Play App Signing** (dopo aver creato l'app su Play Console → Integrità dell'app → Firma dell'app di Google Play → copia SHA-1 e SHA-256 del certificato di firma dell'app e aggiungili su Firebase Console!).

6. **Scarica `google-services.json` e configuralo in locale + CI**
   - Scarica `google-services.json` da Impostazioni progetto e copialo in:
     `app/google-services.json` (è ignorato da `.gitignore` per pulizia del repo pubblico).
   - Per GitHub Actions (`.github/workflows/android-ci.yml`), codificalo in Base64 e aggiungilo come Repository Secret `GOOGLE_SERVICES_JSON_BASE64`:
     ```bash
     base64 -w 0 app/google-services.json
     ```
   - La build compila comunque anche **senza** `app/google-services.json` (in quel caso il login Google resta disattivato in modo sicuro senza crash).
