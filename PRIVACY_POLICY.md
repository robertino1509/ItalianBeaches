# Norme sulla privacy — Spiagge Italia

**Ultimo aggiornamento:** 28 dicembre 2026  
**Sviluppatore:** Roberto Aiello (`robi.aiello@gmail.com`)  
**Applicazione:** Spiagge Italia (`net.robertoaiello.spiagge_italia_v2`)  
**Repository:** https://github.com/robertino1509/ItalianBeaches-Android

---

## 1. Principi generali
**Spiagge Italia** è un'applicazione gratuita e open source (licenza MIT) progettata per funzionare senza registrazione, senza pubblicità e senza tracciamento degli utenti.

- **Nessun account richiesto:** non raccogliamo nome, indirizzo email, numero di telefono o altri dati personali identificativi.
- **Nessuna pubblicità e nessuna profilazione:** l'app non integra SDK pubblicitari né strumenti di analytics o tracciamento.
- **Nessun server proprietario:** i tuoi dati non vengono inviati né archiviati su server dello sviluppatore.

## 2. Dati salvati localmente sul dispositivo
Tutte le informazioni create o personalizzate dall'utente vengono salvate **esclusivamente nella memoria locale del dispositivo** tramite database interno (`Room`/`SQLite`) e archivio locale:
- spiagge salvate tra i **Preferiti**, stato **"Visitata"**, **valutazioni** personali e **note**;
- nuove **spiagge o luoghi aggiunti** manualmente dall'utente;
- **foto personali** scattate o selezionate dalla galleria dell'utente.

Le funzioni di **Backup e Ripristino** (Lite o Completo in formato ZIP) generano e leggono file solo nelle cartelle scelte manualmente dall'utente sul dispositivo (es. tramite il selettore file di sistema).

## 3. Permessi richiesti
- **Posizione (`ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`) — facoltativa:** utilizzata esclusivamente sul dispositivo per mostrare la posizione sulla mappa, calcolare la distanza dalle spiagge e ordinare le spiagge "Nelle vicinanze". La posizione non viene registrata né trasmessa a server dello sviluppatore. Puoi negare o revocare il permesso in qualsiasi momento dalle impostazioni di Android.
- **Fotocamera / Galleria (tramite selettore di sistema):** utilizzata solo quando scegli volontariamente di scattare una foto o allegare un'immagine a una spiaggia. Le immagini restano salvate localmente sul dispositivo.
- **Accesso a Internet (`INTERNET`, `ACCESS_NETWORK_STATE`):** utilizzato solo per scaricare tessere cartografiche, immagini pubbliche, meteo e informazioni geografiche richieste dall'utente.

## 4. Servizi di terze parti
Per offrire mappe, meteo, autocompletamento e foto pubbliche, l'app può interrogare direttamente dal dispositivo i seguenti servizi pubblici:
- **OpenStreetMap / Nominatim / Overpass API** e **MapLibre**: visualizzazione mappe, ricerca località e parcheggi vicini.
- **Open-Meteo**: previsioni meteo e condizioni del mare per le coordinate della spiaggia consultata.
- **Wikimedia Commons / Wikipedia**: immagini con licenza libera e collegamenti informativi.

Quando l'app invia una richiesta a questi servizi, il rispettivo fornitore riceve l'indirizzo IP della connessione e le coordinate/termini di ricerca necessari a rispondere, secondo le rispettive informative sulla privacy.

Se premi il pulsante **"Segnala"** o il link email nelle informazioni, l'app apre semplicemente la tua app di posta elettronica (`mailto:`) con un messaggio precompilato: l'invio avviene solo su tua conferma esplicita.

## 5. Conservazione e cancellazione dei dati
Poiché tutti i dati personali risiedono solo sul tuo dispositivo:
- puoi eliminare singole note, foto, preferiti o spiagge aggiunte direttamente dall'app;
- puoi cancellare tutti i dati in qualsiasi momento dalle **Impostazioni di Android → App → Spiagge Italia → Archiviazione → Cancella dati** oppure disinstallando l'app.

## 6. Privacy dei minori
L'app non raccoglie consapevolmente dati personali da minori né da altri utenti.

## 7. Contatti
Per domande o richieste relative alla privacy puoi scrivere a:  
**Roberto Aiello** — `robi.aiello@gmail.com`

---

# Privacy Policy — Spiagge Italia (English)

**Last updated:** December 28, 2026  
**Developer:** Roberto Aiello (`robi.aiello@gmail.com`)  
**Application:** Spiagge Italia (`net.robertoaiello.spiagge_italia_v2`)  
**Repository:** https://github.com/robertino1509/ItalianBeaches-Android

**Spiagge Italia** is a free, open-source (MIT-licensed) application with **no user accounts, no ads, no analytics/tracking SDKs, and no developer-operated servers**.

- **Local-only user data:** favorites, visited status, personal ratings, notes, user-added beaches, personal photos, and local backup/restore files are stored **100% locally** on your device.
- **Optional location permission:** used solely on-device to show your position on the map and find nearby beaches.
- **Camera / Photo picker:** used only when you explicitly choose to take or attach a photo to a beach; photos remain stored locally.
- **Public third-party APIs:** when browsing maps, weather, or public beach info, the app queries **OpenStreetMap / Nominatim / Overpass**, **Open-Meteo**, and **Wikimedia Commons / Wikipedia** directly from your device.
- **Data deletion:** you can delete all local data anytime via Android App Settings ("Clear storage") or by uninstalling the app.
- **Contact:** `robi.aiello@gmail.com`
