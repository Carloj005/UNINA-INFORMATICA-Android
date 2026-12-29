# Informativa sulla Privacy e Cancellazione Dati — NeaCode (Android)

**Ultimo aggiornamento**: 29 dicembre 2026  
**Sviluppatore / Referente**: Carlo De Gregorio (`Carloj005`)  
**Repository ufficiale**: https://github.com/Carloj005/UNINA-INFORMATICA-Android  
**Contatto**: tramite GitHub Issues su https://github.com/Carloj005/UNINA-INFORMATICA-Android/issues

---

## 1. Principio generale: i tuoi dati restano sul telefono

L'app **NeaCode** (app indipendente della community studentesca di Informatica a Napoli) funziona completamente in **modalità Account Locale** senza alcuna registrazione. In modalità locale tutti i tuoi dati (anno, canale, corsi fissati, appelli salvati, voti del libretto, checklist studio, preferiti, cronologia lettura, sessioni Pomodoro e progressi flashcard) restano memorizzati esclusivamente sul tuo dispositivo.

## 2. Dati raccolti solo se scegli di collegare un account cloud

L'accesso con account esterno è **interamente facoltativo**:

### A) Account Google (Firebase Authentication + Cloud Firestore — piano gratuito)
Se scegli di accedere con Google per sincronizzare i progressi tra dispositivi:
- **Dati trattati**: identificativo univoco Firebase (`uid`), indirizzo email Google e nome visualizzato (solo per mostrare l'account connesso in app), più il backup cifrato in transito del tuo profilo app salvato in un singolo documento Firestore privato (`users/{uid}`).
- **Finalità**: autenticazione dell'utente e sincronizzazione/ripristino del proprio backup personale.
- **Protezione**: trasmissione protetta via HTTPS/TLS; regole di sicurezza Firestore (`firestore.rules`) che consentono accesso in lettura, scrittura ed eliminazione **esclusivamente** al proprietario autenticato (`request.auth.uid == userId`).
- **Condivisione con terze parti**: nessun dato viene venduto, condiviso a fini pubblicitari o usato per profilazione/tracking. Nessun SDK pubblicitario è presente nell'app.

### B) Account GitHub (OAuth Device Flow — facoltativo)
Se scegli di collegare GitHub:
- Il token OAuth viene salvato localmente sul dispositivo cifrato con **Android Keystore (AES-256-GCM)** ed escluso dal backup automatico di Android.
- Viene usato solo su tua azione esplicita per salvare/ripristinare il backup in un tuo **Gist privato** o per pubblicare segnalazioni pubbliche (GitHub Issues).

### C) Segnalazioni Community (facoltativo)
Quando invii una segnalazione o condividi materiale tramite la sezione **Community**:
- Titolo, descrizione, allegati scelti e (solo se attivi l'apposito interruttore) diagnostica tecnica del dispositivo (versione app, versione Android, modello) vengono inviati per aprire una GitHub Issue pubblica sul repository del progetto.
- Se invii senza account GitHub, la richiesta passa dal gateway Cloudflare Worker del progetto che applica controlli anti-spam (rate-limit temporaneo basato su hash anonimizzato dell'IP con scadenza automatica di 2 ore, mai persistito a lungo termine).

## 3. Contenuti didattici pubblici

Catalogo corsi, orari lezioni, calendario esami DIETI, mappe campus e stato servizi vengono scaricati in sola lettura da GitHub Pages (`carloj005.github.io/UNINA-INFORMATICA`) e GitHub. I file che apri vengono memorizzati nella memoria privata dell'app per la lettura offline.

## 4. Come eliminare il tuo account e tutti i dati

### Direttamente dall'app (immediato)
1. Apri **Hub → Impostazioni**.
2. Nella sezione **Account Google (Cloud)** tocca **Elimina account e dati cloud**.
3. Conferma l'operazione: l'app elimina immediatamente il tuo documento personale su Cloud Firestore (`users/{uid}`) e cancella il tuo utente da Firebase Authentication. I dati locali sul dispositivo restano intatti (o possono essere rimossi disinstallando l'app).

Per l'account GitHub, tocca **Disconnetti GitHub** in Impostazioni (e, se desideri, elimina il Gist privato `unina_informatica_backup.json` dal tuo profilo GitHub).

### Richiesta di eliminazione via web
Se non hai più accesso all'app installata e desideri richiedere l'eliminazione del tuo account Firebase e del relativo documento Firestore, apri una richiesta su https://github.com/Carloj005/UNINA-INFORMATICA-Android/issues/new indicando l'oggetto `[Privacy] Richiesta eliminazione account` (senza pubblicare dati sensibili: verrai contattato per la verifica dell'indirizzo email associato all'account). La cancellazione viene eseguita entro 7 giorni lavorativi.

## 5. Diritti dell'utente (GDPR)

Puoi esportare in qualsiasi momento tutti i tuoi dati in formato aperto JSON da **Impostazioni → Backup → Esporta**, disconnettere gli account cloud o eliminare definitivamente il tuo account e i dati cloud direttamente dall'app.
