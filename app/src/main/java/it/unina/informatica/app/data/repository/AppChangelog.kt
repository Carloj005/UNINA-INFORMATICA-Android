package it.unina.informatica.app.data.repository

import it.unina.informatica.app.data.model.AppReleasePayload
import java.util.Locale

data class ChangelogHighlight(
    val title: String,
    val detail: String,
)

data class ReleaseChangelog(
    val versionCode: Int,
    val versionName: String,
    val subtitle: String,
    val highlights: List<ChangelogHighlight>,
)

object AppChangelog {

    private val CURATED: Map<Int, ReleaseChangelog> = mapOf(
        10400 to ReleaseChangelog(
            versionCode = 10400,
            versionName = "1.4.0",
            subtitle = "Nuova identità indipendente NeaCode (io.github.carloj005.neacode) per il debutto su Google Play",
            highlights = listOf(
                ChangelogHighlight(
                    title = "L'app diventa NeaCode",
                    detail = "Nuovo nome e pacchetto indipendente (io.github.carloj005.neacode) dedicati alla community studentesca di Informatica a Napoli, pronti per la pubblicazione sul Google Play Store senza conflitti di marchio.",
                ),
                ChangelogHighlight(
                    title = "Stessi dati, sync cloud e archivio completo",
                    detail = "Restano invariati l'accesso a oltre 1.400 file dell'archivio, orario live, appelli DIETI, BDD Esame 30L Suite, mappe MSA/Via Claudio e la sincronizzazione gratuita con Google o GitHub.",
                ),
            ),
        ),
        10302 to ReleaseChangelog(
            versionCode = 10302,
            versionName = "1.3.2",
            subtitle = "Integrazione BDD Esame 30L Suite nella scheda di Basi di Dati e supporto suite interattive",
            highlights = listOf(
                ChangelogHighlight(
                    title = "BDD Esame 30L Suite in Basi di Dati",
                    detail = "Dalla scheda corso di Basi di Dati puoi aprire con un tocco la nuova web app interattiva con compilatori AR, SQLite WASM, Vincoli, PL/SQL, Wizard UML e 192 esercizi 2022–2026.",
                ),
                ChangelogHighlight(
                    title = "Catalogo dinamico degli strumenti di studio",
                    detail = "L'app sincronizza automaticamente l'elenco degli strumenti interattivi dal portale UNINA Informatica, pronta ad accogliere future suite senza dover aggiornare l'app.",
                ),
                ChangelogHighlight(
                    title = "Apertura sicura e conforme a Google Play",
                    detail = "Le suite web si aprono direttamente in Chrome Custom Tab verificando sempre che l'indirizzo sia HTTPS sicuro, mantenendo piena conformità sia su Google Play sia su GitHub.",
                ),
            ),
        ),
        10301 to ReleaseChangelog(
            versionCode = 10301,
            versionName = "1.3.1",
            subtitle = "Presentazione interattiva ridisegnata da zero con tutte le funzioni dell'app recitate dal vivo",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Presentazione interattiva in 8 capitoli dal vivo",
                    detail = "Al posto delle vecchie slide statiche, ogni funzione dell'app viene ora dimostrata direttamente sull'interfaccia con tocchi, digitazione, filtri, Pagina Scura PDF, Torre 110, Pomodoro, Mappe e tema AMOLED.",
                ),
                ChangelogHighlight(
                    title = "Controlli completi e salto rapido alle scene",
                    detail = "Aggiunti Play/Pausa, Avanti/Indietro, barra segmentata per capitolo, chip di navigazione rapida, pillole scena 1/2/3 e pulsante Salta presentazione (sempre rivedibile da Impostazioni).",
                ),
                ChangelogHighlight(
                    title = "Fluidità 60fps e supporto animazioni ridotte",
                    detail = "Animazioni ottimizzate per schermi compatti e modalità scura, con pieno rispetto dell'impostazione di accessibilità Android per la riduzione delle animazioni.",
                ),
            ),
        ),
        10300 to ReleaseChangelog(
            versionCode = 10300,
            versionName = "1.3.0",
            subtitle = "Presentazione animata, login Google con Firebase gratuito, Flashcard contrassegnate in sviluppo e sicurezza Play Store",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Nuova presentazione animata e scelta account",
                    detail = "Al primo avvio trovi una presentazione animata delle funzioni (sempre rivedibile da Impostazioni) e scegli subito tra Account Locale, Google Cloud gratuito o GitHub.",
                ),
                ChangelogHighlight(
                    title = "Accesso con Google e sincronizzazione gratuita",
                    detail = "Sincronizza libretto, corsi, appelli salvati e progressi sul cloud Firebase (piano gratuito) con ripristino automatico su nuovi telefoni ed eliminazione account e dati cloud in-app.",
                ),
                ChangelogHighlight(
                    title = "Pronta per Google Play Store e Android 16",
                    detail = "Aggiornata ad Android 16 (API 36), con versione dedicata per Play Store, informativa privacy integrata in Impostazioni e controlli di sicurezza rafforzati su allegati, backup e gateway.",
                ),
                ChangelogHighlight(
                    title = "Flashcard contrassegnate come funzione in sviluppo",
                    detail = "La sezione Flashcard / Quiz orale è ora chiaramente etichettata come in via di sviluppo su Hub, schede corso, presentazione e schermata quiz.",
                ),
            ),
        ),
        10209 to ReleaseChangelog(
            versionCode = 10209,
            versionName = "1.2.9-beta",
            subtitle = "Agenda aggiornabile al volo, mappe e ZIP più stabili e preferenze atomiche",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Aggiorna appelli e orario con un gesto",
                    detail = "Trascina verso il basso in Agenda, sia sugli Esami sia sull'Orario, per sincronizzare subito eventuali novità DIETI.",
                ),
                ChangelogHighlight(
                    title = "Mappe e aule più solide",
                    detail = "L'aula selezionata resta attiva anche ruotando lo schermo, le barre di sistema tornano pulite dopo la mappa a schermo intero e edificio/piano sono sempre ben formattati.",
                ),
                ChangelogHighlight(
                    title = "Quiz orale e archivi ZIP migliorati",
                    detail = "Aggiunto il pulsante Riprova nelle flashcard in caso di rete assente e il file aperto dentro uno ZIP resta visibile anche alla rotazione.",
                ),
                ChangelogHighlight(
                    title = "Configurazione iniziale, collegamenti e preferenze più affidabili",
                    detail = "Barra di stato adattiva durante lo scorrimento iniziale, apertura corretta di scorciatoie e condivisioni all'avvio, salvataggio atomico delle preferenze e switch Nero pieno coerente col tema.",
                ),
            ),
        ),
        10208 to ReleaseChangelog(
            versionCode = 10208,
            versionName = "1.2.8-beta",
            subtitle = "Schede corso rifinite, anteprime ZIP/testo più sicure, allegati salvati e aggiornamenti verificati",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Schede corso più leggibili e reattive",
                    detail = "Le icone della barra di stato si adattano con precisione allo scorrimento dell'intestazione colorata e i filtri vuoti propongono subito Mostra tutti i file.",
                ),
                ChangelogHighlight(
                    title = "Anteprime testo e archivi ZIP più resilienti",
                    detail = "Lettura limitata in memoria sui file lunghi con avviso chiaro per aprirli in un'altra app e gestione pulita di eventuali archivi ZIP danneggiati.",
                ),
                ChangelogHighlight(
                    title = "Allegati Community preservati e ricerca rapida",
                    detail = "Gli allegati scelti in Community non si perdono ruotando lo schermo e in Archivio hai il pulsante Azzera filtri quando una ricerca filtrata non dà risultati.",
                ),
                ChangelogHighlight(
                    title = "Orario weekend, aule e promemoria esami",
                    detail = "Nel fine settimana l'orario si apre direttamente su Lunedì, le aule delle lezioni concluse restano apribili su mappa e i promemoria esami sono formattati in modo pulito.",
                ),
                ChangelogHighlight(
                    title = "Aggiornamenti APK più sicuri",
                    detail = "L'auto-updater verifica che il link provenga solo dalle release ufficiali GitHub e sanifica i nomi dei file scaricati.",
                ),
            ),
        ),
        10207 to ReleaseChangelog(
            versionCode = 10207,
            versionName = "1.2.7-beta",
            subtitle = "Link diretti dal portale web, vai a pagina nei PDF, condividi corsi e sicurezza rafforzata",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Link del portale aperti direttamente in app",
                    detail = "I link di UNINA Informatica per archivio, corsi, calendario esami e mappe si aprono subito nella schermata giusta dell'app con i filtri già impostati.",
                ),
                ChangelogHighlight(
                    title = "Vai a pagina nel viewer PDF",
                    detail = "Tocca il contatore di pagina in basso per saltare subito alla pagina che ti serve senza scorrere l'intero documento.",
                ),
                ChangelogHighlight(
                    title = "Condividi corsi e file con link precisi",
                    detail = "Nuovo pulsante Condividi nelle schede corso con link diretto e codici Teams, e link di condivisione dei file sistemati per filtrare anche sul portale web.",
                ),
                ChangelogHighlight(
                    title = "Schermo sempre acceso durante il Pomodoro",
                    detail = "Mentre il timer di studio scorre lo schermo resta leggibile sulla scrivania, e torna normale appena metti in pausa o chiudi la schermata.",
                ),
                ChangelogHighlight(
                    title = "Sicurezza token e backup più solidi",
                    detail = "Controllo sugli indirizzi esterni, verifica dei file di backup prima del ripristino e token GitHub escluso dal backup automatico di Android.",
                ),
            ),
        ),
        10206 to ReleaseChangelog(
            versionCode = 10206,
            versionName = "1.2.6-beta",
            subtitle = "Ricerca nei PDF precisa, pulizia lettura, riepilogo libretto condivisibile e backup più sicuro",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Ricerca dentro i PDF esatta",
                    detail = "I risultati in Archivio → Dentro i PDF mostrano il numero di pagina corretto, aprono subito quella pagina e puliscono i caratteri sporchi dei PDF matematici.",
                ),
                ChangelogHighlight(
                    title = "Continua a leggere più ordinato",
                    detail = "Rimuovi singole voci con la X oppure svuota l'elenco con Pulisci direttamente dalla schermata Oggi.",
                ),
                ChangelogHighlight(
                    title = "Condividi il riepilogo del libretto",
                    detail = "Copia o condividi in un tap esami superati, CFU, media ponderata e stima del voto di laurea dalla barra di Carriera.",
                ),
                ChangelogHighlight(
                    title = "Backup GitHub più affidabile",
                    detail = "Supporto completo ai backup Gist più grandi con verifica sicura dell'host e migliore tenuta su errori temporanei di rete.",
                ),
                ChangelogHighlight(
                    title = "Archivio offline atomico e data compatta",
                    detail = "Indicizzazione offline protetta da righe orfane durante le eliminazioni e data sempre leggibile senza tagli sugli schermi compatti.",
                ),
            ),
        ),
        10205 to ReleaseChangelog(
            versionCode = 10205,
            versionName = "1.2.5-beta",
            subtitle = "Modalità pausa Pomodoro, export appelli .ics, pull-to-refresh e download più leggeri",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Pausa nel timer Pomodoro",
                    detail = "Alterna Studio e Pausa (5, 10 o 15 min) con notifica di fine pausa senza sporcare le statistiche di studio dei corsi.",
                ),
                ChangelogHighlight(
                    title = "Esporta gli appelli salvati (.ics)",
                    detail = "Porta tutti i tuoi prossimi appelli salvati nel calendario del telefono in un colpo solo, con promemoria il giorno prima.",
                ),
                ChangelogHighlight(
                    title = "Trascina per aggiornare",
                    detail = "Scorri verso il basso su Oggi e Stato servizi per aggiornare al volo orario, appelli e stato del portale DIETI.",
                ),
                ChangelogHighlight(
                    title = "Widget più pronti e offline",
                    detail = "Il widget esami mostra subito il prossimo appello del tuo anno e canale e i widget si aggiornano anche senza rete.",
                ),
                ChangelogHighlight(
                    title = "Download interrompibili e Agenda più stabile",
                    detail = "Uscire durante un download chiude subito la connessione risparmiando dati; in Agenda resti su Orario anche ruotando lo schermo.",
                ),
            ),
        ),
        10204 to ReleaseChangelog(
            versionCode = 10204,
            versionName = "1.2.4-beta",
            subtitle = "Ricerca nel testo, PDF più veloci, quiz orale migliorato e stato sempre preservato",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Trova nel testo",
                    detail = "Cerca parole e argomenti dentro appunti Markdown e codice sorgente con evidenziazione e salto rapido tra i risultati.",
                ),
                ChangelogHighlight(
                    title = "PDF più reattivi e puliti",
                    detail = "Cache in memoria delle pagine vicine con precaricamento della pagina successiva; la tastiera si chiude automaticamente aprendo un file.",
                ),
                ChangelogHighlight(
                    title = "Quiz orale più comodo",
                    detail = "Tocca direttamente la card per mostrare o nascondere la risposta e usa Ricomincia per azzerare i progressi di un singolo corso.",
                ),
                ChangelogHighlight(
                    title = "Stato preservato su rotazione e cambio tema",
                    detail = "Resti sulla stessa pagina del PDF, sulla stessa domanda del quiz e nella stessa scheda di Carriera senza perdere filtri o bozze in Community.",
                ),
                ChangelogHighlight(
                    title = "Pulizia automatica e rifiniture",
                    detail = "Rimozione automatica dei file temporanei scaduti, sotto-opzioni notifiche coerenti e aggiornamento automatico della giornata in Oggi.",
                ),
            ),
        ),
        10203 to ReleaseChangelog(
            versionCode = 10203,
            versionName = "1.2.3-beta",
            subtitle = "Viewer più fluido, apertura in app esterne, quiz orale e propedeuticità più precisi",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Apri e condividi i file offline",
                    detail = "Apri PDF, slide Office e file dentro gli ZIP con le app del telefono e condividi direttamente i file salvati da una barra più pulita.",
                ),
                ChangelogHighlight(
                    title = "PDF e galleria foto più fluidi",
                    detail = "Sfoglia le pagine dei PDF e le foto d'esame con uno swipe orizzontale e sposta il cursore pagina senza scatti.",
                ),
                ChangelogHighlight(
                    title = "Quiz orale migliorato",
                    detail = "Aggiunti Precedente e Mescola e corretto il ripasso in modalità Da ripassare per non saltare nessuna domanda.",
                ),
                ChangelogHighlight(
                    title = "Propedeuticità e mappe più affidabili",
                    detail = "Prerequisiti esatti e date d'esame del Nuovo Regolamento; mappe campus con avviso offline e pulsante Riprova.",
                ),
                ChangelogHighlight(
                    title = "Backup sicuro e accessibilità",
                    detail = "Ripristino backup atomico, migliore supporto a TalkBack e schermata iniziale chiara anche senza connessione.",
                ),
            ),
        ),
        10202 to ReleaseChangelog(
            versionCode = 10202,
            versionName = "1.2.2-beta",
            subtitle = "Widget più furbi, orario esportabile, multi-allegati e gestione offline",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Widget Home più intelligenti",
                    detail = "Prossimo appello calibrato su anno e canale, lezioni ordinate per orario, badge stato DIETI e anteprima del giorno successivo quando oggi sei libero.",
                ),
                ChangelogHighlight(
                    title = "Condivisione multipla dalla Galleria",
                    detail = "Puoi selezionare più foto, PDF o archivi ZIP insieme e condividerli direttamente in Community in un solo passaggio.",
                ),
                ChangelogHighlight(
                    title = "Orario con aule cliccabili ed export calendario",
                    detail = "Tocca il badge di qualsiasi aula nell'orario per aprirla subito sulla mappa ed esporta la settimana in formato .ics sul calendario del telefono.",
                ),
                ChangelogHighlight(
                    title = "Notifiche Pomodoro e aggiornamenti",
                    detail = "Ricevi un avviso con vibrazione quando finisce una sessione di studio anche a schermo spento e una notifica quando esce una nuova versione.",
                ),
                ChangelogHighlight(
                    title = "Schede corso e spazio offline",
                    detail = "Appelli divisi per regolamento con supporto alle note (es. Inglese CLA) e nuovo pulsante Libera spazio in Archivio Offline.",
                ),
            ),
        ),
        10201 to ReleaseChangelog(
            versionCode = 10201,
            versionName = "1.2.1-beta",
            subtitle = "Nuova icona, riepilogo novità e tutto il portale web in tasca",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Nuova icona ufficiale",
                    detail = "L'app usa ora la stessa icona del portale web UNINA Informatica.",
                ),
                ChangelogHighlight(
                    title = "Novità a ogni aggiornamento",
                    detail = "Dopo ogni update un riepilogo rapido ti mostra subito cosa cambia.",
                ),
                ChangelogHighlight(
                    title = "Archivio e corsi completi",
                    detail = "Trovi anche contributi studenti, guide ufficiali, filtri per anno, corso e docente e ricerca per sigla (ADE, APSD, BD...).",
                ),
                ChangelogHighlight(
                    title = "Agenda esami migliorata",
                    detail = "Vista cronologica mese per mese, filtro Nuovo/Vecchio Regolamento, note come Inglese CLA ed email rapida al docente.",
                ),
                ChangelogHighlight(
                    title = "Hub, stato servizi e viewer",
                    detail = "Gruppi Telegram, moduli anonimi, guide leggibili in-app, storico stato DIETI e sfoglia foto degli esami.",
                ),
            ),
        ),
        10200 to ReleaseChangelog(
            versionCode = 10200,
            versionName = "1.2.0-beta",
            subtitle = "Tutto il portale web UNINA Informatica, direttamente nell'app",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Archivio più potente",
                    detail = "Aggiunti contributi degli studenti e guide ufficiali, filtri per anno, corso e docente, ordinamento e ricerca per sigle.",
                ),
                ChangelogHighlight(
                    title = "Materiali recenti in Oggi",
                    detail = "Subito in evidenza gli ultimi appunti, slide ed esercitazioni caricati nella repository.",
                ),
                ChangelogHighlight(
                    title = "Schede corso complete",
                    detail = "Ricerca corsi per nome o sigla, obiettivi formativi, modalità d'esame completa, link GitHub e comandi di download per PC.",
                ),
                ChangelogHighlight(
                    title = "Agenda esami più chiara",
                    detail = "Vista cronologica per mese, filtro regolamento, note importanti (come Inglese CLA) ed email rapida al docente.",
                ),
                ChangelogHighlight(
                    title = "Hub, stato servizi e viewer",
                    detail = "Guide apribili in-app, gruppi Telegram, moduli anonimi, storico stato DIETI e galleria foto con avanti/indietro.",
                ),
            ),
        ),
        10101 to ReleaseChangelog(
            versionCode = 10101,
            versionName = "1.1.1-beta",
            subtitle = "Grafica rifinita, temi più coerenti e bug risolti",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Timeline e propedeuticità più pulite",
                    detail = "Linea continua tra le lezioni della giornata e grafico delle propedeuticità più leggibile.",
                ),
                ChangelogHighlight(
                    title = "Layout curato su ogni schermo",
                    detail = "Spaziature migliorate su schermi compatti, barra di navigazione e tema scuro con colori dinamici.",
                ),
                ChangelogHighlight(
                    title = "Pomodoro e viewer più affidabili",
                    detail = "Selezione corso più chiara nel timer e gestione migliore di immagini e archivi ZIP.",
                ),
            ),
        ),
    )

    private val LINK_REGEX = Regex("""\[([^\]\n]+)\]\((https?://[^)\s]+)\)""")
    private val BOLD_REGEX = Regex("""\*\*([^*\n]+)\*\*""")
    private val ITALIC_REGEX = Regex("""\*([^*\n]+)\*""")
    private val CODE_REGEX = Regex("""`([^`\n]+)`""")
    private val BULLET_REGEX = Regex("""^[-*•]\s+(.+)$""")
    private val TECH_SECTION_REGEX = Regex(
        """^#{1,4}\s+.*(dettagli tecnici|checksum|technical|build info).*""",
        RegexOption.IGNORE_CASE,
    )

    private val IGNORED_PHRASES = listOf(
        "versione beta pubblica",
        "aiutaci a migliorarla",
        "versioncode",
        "sha256",
        "compatibile con android",
    )

    /**
     * Estrae fino a 7 punti sintetici e leggibili per gli studenti dalle note di una release GitHub,
     * filtrando boilerplate beta, sezioni tecniche e sintassi Markdown grezza.
     */
    fun parseReleaseNotesForUsers(rawNotes: String): List<ChangelogHighlight> {
        if (rawNotes.isBlank()) return emptyList()
        val out = mutableListOf<ChangelogHighlight>()
        val lines = rawNotes.replace("\r\n", "\n").lines()
        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue
            if (TECH_SECTION_REGEX.matches(trimmed)) break

            val low = trimmed.lowercase(Locale.ITALIAN)
            if (trimmed.startsWith("⚠️") || IGNORED_PHRASES.any { low.contains(it) }) continue

            val bulletMatch = BULLET_REGEX.matchEntire(trimmed) ?: continue
            val cleaned = cleanMarkdownText(bulletMatch.groupValues[1])
            val cleanLow = cleaned.lowercase(Locale.ITALIAN)
            if (cleaned.length < 4 || IGNORED_PHRASES.any { cleanLow.contains(it) }) continue

            val highlight = splitTitleAndDetail(cleaned)
            out += highlight
            if (out.size >= 7) break
        }
        return out
    }

    fun forInstalledVersion(
        versionCode: Int,
        versionName: String,
        remoteRelease: AppReleasePayload = AppReleasePayload(),
    ): ReleaseChangelog {
        CURATED[versionCode]?.let { return it }

        val cleanVer = normalizeVersionLabel(versionName)
        if (remoteRelease.versionCode == versionCode && remoteRelease.notes.isNotBlank()) {
            val parsed = parseReleaseNotesForUsers(remoteRelease.notes)
            if (parsed.isNotEmpty()) {
                return ReleaseChangelog(
                    versionCode = versionCode,
                    versionName = cleanVer,
                    subtitle = "Ecco cosa c'è di nuovo in questo aggiornamento",
                    highlights = parsed,
                )
            }
        }

        return ReleaseChangelog(
            versionCode = versionCode,
            versionName = cleanVer,
            subtitle = "App aggiornata all'ultima versione",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Miglioramenti e correzioni",
                    detail = "Esperienza più fluida, dati sincronizzati e correzioni di stabilità.",
                )
            ),
        )
    }

    fun forAvailableUpdate(remoteRelease: AppReleasePayload): ReleaseChangelog {
        val cleanVer = normalizeVersionLabel(
            remoteRelease.versionName.ifBlank { remoteRelease.tagName }
        )
        val parsed = parseReleaseNotesForUsers(remoteRelease.notes)
        if (parsed.isNotEmpty()) {
            return ReleaseChangelog(
                versionCode = remoteRelease.versionCode,
                versionName = cleanVer,
                subtitle = "Ecco cosa troverai aggiornando l'app",
                highlights = parsed,
            )
        }
        CURATED[remoteRelease.versionCode]?.let { curated ->
            return curated.copy(
                versionName = cleanVer.ifBlank { curated.versionName },
                subtitle = "Ecco cosa troverai aggiornando l'app",
            )
        }
        return ReleaseChangelog(
            versionCode = remoteRelease.versionCode,
            versionName = cleanVer,
            subtitle = "È disponibile una nuova versione dell'app",
            highlights = listOf(
                ChangelogHighlight(
                    title = "Miglioramenti e novità",
                    detail = "Aggiorna ora per ottenere le ultime funzioni e correzioni di stabilità.",
                )
            ),
        )
    }

    internal fun cleanMarkdownText(raw: String): String {
        var s = raw.trim()
        s = LINK_REGEX.replace(s) { it.groupValues[1] }
        s = CODE_REGEX.replace(s) { it.groupValues[1] }
        s = BOLD_REGEX.replace(s) { it.groupValues[1] }
        s = ITALIC_REGEX.replace(s) { it.groupValues[1] }
        return s.replace(Regex("""\s{2,}"""), " ").trim()
    }

    private fun splitTitleAndDetail(cleaned: String): ChangelogHighlight {
        val separators = listOf(" — ", " – ", ": ", " - ")
        var bestIdx = -1
        var bestSep = ""
        for (sep in separators) {
            val idx = cleaned.indexOf(sep)
            if (idx in 2..56 && (bestIdx == -1 || idx < bestIdx)) {
                bestIdx = idx
                bestSep = sep
            }
        }
        return if (bestIdx > 0) {
            val title = cleaned.substring(0, bestIdx).trim()
            val detail = cleaned.substring(bestIdx + bestSep.length).trim()
                .replaceFirstChar { it.uppercase() }
            ChangelogHighlight(title = title, detail = detail)
        } else {
            ChangelogHighlight(title = "", detail = cleaned)
        }
    }

    private fun normalizeVersionLabel(raw: String): String =
        raw.trim().removePrefix("v").removeSuffix("-debug").ifBlank { "1.0" }
}
