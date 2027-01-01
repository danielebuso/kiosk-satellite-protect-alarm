<h1 align="center">
  <img src="../assets/icon.png" width="72" height="72" alt=""><br>
  Protect Alarm per Kiosk Satellite
</h1>

<p align="center">Gestisci l’allarme UniFi Protect dal tablet e controlla i sensori stanza per stanza.</p>

<p align="center">
  <a href="https://github.com/danielebuso/kiosk-satellite-protect-alarm/actions/workflows/build.yml"><img src="https://github.com/danielebuso/kiosk-satellite-protect-alarm/actions/workflows/build.yml/badge.svg?branch=main&amp;event=push" alt="Build e test"></a>
  &nbsp;·&nbsp; <a href="../README.md">English</a>
  &nbsp;·&nbsp; <a href="https://github.com/danielebuso/ha-protect-alarm">Home Assistant</a>
  &nbsp;·&nbsp; <a href="development.md">Sviluppo</a>
</p>

Configura profili, PIN e zone in [Protect Alarm per Home Assistant](https://github.com/danielebuso/ha-protect-alarm/blob/main/docs/it.md). Dal tablet puoi gestire Night e Away con la card **Protect Alarm** e controllare i sensori di ogni zona con **Security Overview**.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="media/controls-it-dark.png">
    <img src="media/controls-it-light.png" width="560" alt="I due layout della card con i pulsanti Night e Away">
  </picture>
</p>

## Installazione

Servono Kiosk Satellite 2026.12.27 o successivo, Android 7 o successivo e Protect Alarm 1.0.0 o 1.0.1 su Home Assistant.

Sul tablet abilita i plugin in **Impostazioni → Gestione plugin**, poi apri il link qui sotto.

[![Installa in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=danielebuso/kiosk-satellite-protect-alarm)

### Installazione manuale

1. In **Gestione plugin → Aggiungi plugin** incolla `https://github.com/danielebuso/kiosk-satellite-protect-alarm` e apri l’anteprima.
2. Controlla i permessi, scegli **Fidati e installa** e abilita **Protect Alarm**.

### Collega il pannello

Nelle impostazioni del plugin seleziona il pannello di Home Assistant che vuoi usare per entrambe le card. Per la prima prova lascia disattivato **Enable real commands**.

Se l’elenco è vuoto, verifica che Kiosk sia collegato all’istanza di Home Assistant su cui hai configurato Protect Alarm, poi aggiorna l’elenco.

## Protect Alarm

Aggiungi **Protect Alarm** alla plancia. Scegli **Vertical** per una colonna stretta oppure **Horizontal** per avere stato e pulsanti sulla stessa riga. Entrambi i layout seguono il tema di Kiosk.

Con una finestra aperta, tocca un profilo che la include, ad esempio **Night**. Dovresti vederla nell’elenco delle aperture. In anteprima puoi confermare senza inviare comandi né digitare il PIN.

Finita la prova, abilita i comandi sul pannello di Home Assistant e attiva **Enable real commands** in Kiosk. Se una finestra è aperta, Protect potrebbe rifiutare l’inserimento. Per aprire il tastierino tocca **Disinserisci**.

**Usa HTTPS per la connessione tra Kiosk e Home Assistant.** Su questa connessione passano i dati dei sensori, i comandi e il PIN di disinserimento. Il plugin non salva il PIN nelle impostazioni e non si collega direttamente al registratore.

## Security Overview

La card raggruppa i sensori per area di Home Assistant o per zona personalizzata di Protect Alarm. Tocca **In evidenza** per vedere porte aperte, movimenti e anomalie.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="media/sensors-it-dark.png">
    <img src="media/sensors-it-light.png" width="334" alt="Night inserito con un contatto da verificare su tre">
  </picture>
</p>

Sotto il nome del sensore trovi l’ultima apertura o l’ultimo movimento. A destra vedi lo stato in tempo reale. Tocca la riga per vedere l’ora esatta, la fonte del dato e l’ultimo cambio di stato.

**Night · Stima 2/3** indica che, al momento dell’inserimento, due dei tre sensori visibili associati a Night risultavano attivi. Il triangolo segnala quello da verificare. È Protect a decidere quali sensori escludere.

[Impostazioni e risoluzione dei problemi](guide-it.md) · [Segnala un problema](https://github.com/danielebuso/kiosk-satellite-protect-alarm/issues/new/choose) · [MIT](../LICENSE)

*Le schermate mostrano dispositivi simulati.*

*Protect Alarm è un plugin non ufficiale, senza affiliazione o approvazione da parte di Ubiquiti.*
