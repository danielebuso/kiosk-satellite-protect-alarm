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

Configura profili, PIN e zone una volta in [Protect Alarm per Home Assistant](https://github.com/danielebuso/ha-protect-alarm/blob/main/docs/it.md). Seleziona lo stesso pannello su Kiosk.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="media/controls-it-dark.png">
    <img src="media/controls-it-light.png" width="560" alt="I due layout della card con i pulsanti Night e Away">
  </picture>
</p>

## Installazione sul tablet

Servono Kiosk Satellite 2026.12.27 o successivo e Android 7 o successivo. Abbina il plugin a **Protect Alarm 1.0.0** su Home Assistant. Il plugin usa la connessione a Home Assistant già configurata in Kiosk, quindi sul tablet non servono le credenziali del registratore.

[![Installa in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=danielebuso/kiosk-satellite-protect-alarm)

1. In **Gestione plugin → Aggiungi plugin** incolla `https://github.com/danielebuso/kiosk-satellite-protect-alarm` e apri l’anteprima.
2. Controlla i permessi, scegli **Fidati e installa** e abilita **Protect Alarm**.
3. Nelle impostazioni del plugin scegli **Italiano** e seleziona il pannello unificato di Home Assistant. Durante la prova lascia disattivato **Abilita comandi reali**.

L’elenco mostra solo i pannelli compatibili. Se è vuoto, verifica che Kiosk sia collegato alla stessa istanza di Home Assistant e aggiorna l’elenco. Basta scegliere il pannello una volta per entrambe le card.

## Aggiungere i comandi

Modifica la plancia e aggiungi **Protect Alarm**. Scegli **Verticale** per una colonna stretta oppure **Orizzontale** per tenere stato e pulsanti sulla stessa riga. Entrambi i layout seguono il tema di Kiosk. Nel campo **Nome** puoi scegliere un titolo più corto per questo tablet. La conferma mostra comunque il nome del pannello collegato.

Prova a toccare **Night** con una finestra aperta. L’anteprima elenca i contatti aperti associati al profilo. Puoi provare la conferma senza inviare comandi né digitare il PIN.

Dopo la prova, abilita i comandi sul pannello di Home Assistant e attiva **Abilita comandi reali** in Kiosk. Con una finestra aperta Protect potrebbe rifiutare l’inserimento. Se un contatto è indisponibile, il pannello blocca l’inserimento del profilo interessato. Al rientro tocca **Disinserisci** per aprire il tastierino.

## Security Overview

Aggiungi **Security Overview** alla stessa plancia o a una pagina dedicata. La card riprende le aree e le zone personalizzate di Home Assistant. Tocca **In evidenza** per trovare porte aperte e altre anomalie. Tocca un sensore per vedere i profili associati e, se disponibile, il livello della batteria.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="media/sensors-it-dark.png">
    <img src="media/sensors-it-light.png" width="334" alt="Night inserito con un contatto da verificare su tre">
  </picture>
</p>

Sotto il nome del sensore trovi l’ultimo movimento o l’ultima apertura. Tocca la riga per vedere l’orario esatto, la fonte del dato e l’ultimo cambio di stato. Se manca un orario affidabile, la seconda riga rimane nascosta.

Con **Night · Stima 2/3**, la card stima che due dei tre sensori visibili associati a Night fossero attivi all’inserimento. Il triangolo segnala quello da verificare. Lo stato a destra si aggiorna in tempo reale. Le esclusioni effettive dipendono da Protect.

*Le schermate usano dispositivi simulati.*

[Impostazioni, permessi e dati](guide-it.md) · [Segnala un problema](https://github.com/danielebuso/kiosk-satellite-protect-alarm/issues/new/choose) · [MIT](../LICENSE)
