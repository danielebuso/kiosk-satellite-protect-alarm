# Il pannello sul tablet

[Installazione](it.md) · [English](guide.md)

## Impostazioni

| Opzione | Uso |
| --- | --- |
| Lingua | L’inglese è predefinito. Scegli Italiano nelle impostazioni del plugin. |
| Pannello HA | Seleziona il pannello unificato. Aggiorna l’elenco se manca. |
| Abilita comandi reali | Disattivato all’inizio. In prova puoi aprire le conferme senza PIN e senza inviare comandi. |
| Nome | Facoltativo. La card di controllo usa il nome del pannello HA. La conferma di inserimento mostra il profilo scelto. |
| Layout | Verticale o orizzontale. Il tema segue la plancia. |

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="media/triggered-it-dark.png">
  <img src="media/triggered-it-light.png" width="500" alt="Allarme Night scattato, nei due layout">
</picture>

## Security Overview

Home Assistant invia l’ultimo movimento o l’ultima apertura e la fonte del dato. Kiosk usa il fuso orario del pannello anche se quello del tablet è diverso. Tocca un sensore per vedere l’orario esatto. **Ultimo cambio** comprende anche le chiusure e i ritorni a riposo. [Come il pannello recupera gli eventi](https://github.com/danielebuso/ha-protect-alarm/blob/main/docs/guide-it.md).

Tocca un sensore per i dettagli e usa **In evidenza** per filtrare le anomalie. La luna e la casa indicano una stima al momento dell’inserimento. Il triangolo indica incertezza. Il conteggio considera solo le righe visibili.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="media/sensors-it-dark.png">
  <img src="media/sensors-it-light.png" width="334" alt="Night inserito con una porta laterale da verificare">
</picture>

Puoi confermare un’apertura o un avviso di manomissione dopo averlo verificato. Protect potrebbe rifiutare l’inserimento. Un contatto indisponibile o un’associazione non valida bloccano l’inserimento del profilo interessato. Se il popup cambia, rileggi gli avvisi. Quando l’esito è incerto verifica direttamente in Protect.

## Permessi e dati

Il plugin usa `dashboard.card` per le card, `ha` per leggere il pannello e inviare comandi e `overlay` per le conferme e il tastierino. Sfrutta la connessione HA già configurata in Kiosk. Non richiede credenziali aggiuntive per il registratore.

Il tablet riceve anche gli attributi delle righe nascoste. Limita l’accesso agli utenti autorizzati. Il PIN passa nei dati di servizio HA e non viene salvato nelle impostazioni del plugin. Usa una connessione protetta ed evita di registrare le chiamate. Il PIN vale solo per il pannello unificato.

## Compatibilità

Il plugin è compatibile con Protect Alarm 1.0.0 e 1.0.1 su Home Assistant. Se il pannello è incompatibile, aggiorna entrambe le estensioni. Se cambia l’ID, selezionalo di nuovo. Se i dati superano la dimensione consentita, abbrevia nomi e zone o riduci le righe in HA.

Prima di aggiornare salva plancia e impostazioni. Il vecchio plugin autonomo ha lo stesso ID e viene sostituito. Le associazioni ai profili vanno configurate in HA. Per il ripristino disabilita i comandi e torna alla coppia e alle impostazioni salvate.
