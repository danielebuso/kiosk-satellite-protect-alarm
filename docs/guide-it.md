# Protect Alarm sul tablet

[Installazione](it.md) · [English](guide.md)

## Impostazioni

| Impostazione del plugin | A cosa serve |
| --- | --- |
| Protect Alarm · Home Assistant | Seleziona il pannello da usare per entrambe le card. |
| Language | Scegli la lingua delle card e dei popup. |
| Enable real commands | Inizialmente è disattivato. Attivalo dopo aver abilitato i comandi su Home Assistant. |

| Impostazione della card | A cosa serve |
| --- | --- |
| Name | Cambia il titolo della card su questa plancia. La conferma di inserimento continua a mostrare il profilo scelto. |
| Layout | Sulla card di controllo scegli **Vertical** per avere i pulsanti sotto lo stato dell’allarme o **Horizontal** per averli a fianco. |

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="media/triggered-it-dark.png">
  <img src="media/triggered-it-light.png" width="500" alt="Allarme Night scattato, nei due layout">
</picture>

## Prima di inserire l’allarme

Tocca **Night** o **Away** per controllare i sensori associati al profilo.

- Se trovi **porte o finestre aperte** o un **avviso di manomissione**, puoi confermare dopo aver controllato l’elenco. Protect potrebbe comunque rifiutare l’inserimento.
- Se un **sensore di apertura non è disponibile** o l’associazione al profilo non è valida, l’inserimento è bloccato per quel profilo. Verifica la configurazione su Home Assistant.

Se nel frattempo cambia lo stato di un sensore, rileggi l’elenco aggiornato. Se il tablet non riceve conferma di un comando, verifica lo stato dell’allarme in Protect.

## Security Overview

Tocca un sensore per vedere i profili associati, la batteria (se disponibile) e [l’origine del dato](https://github.com/danielebuso/ha-protect-alarm/blob/main/docs/guide-it.md). Gli orari seguono il fuso orario del pannello.

Se apri una porta alle 08:10 e la richiudi due minuti dopo, **Ultima apertura** indica le 08:10 e **Ultimo cambio** le 08:12. Lo stesso vale per un sensore che rileva un movimento e poi torna a riposo. Se manca un orario attendibile, la riga sotto il nome resta nascosta.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="media/sensors-it-dark.png">
  <img src="media/sensors-it-light.png" width="334" alt="Night inserito con una porta laterale da verificare">
</picture>

La luna e la casa identificano i sensori del profilo attivo. Il triangolo segnala un sensore da verificare. La stima tiene conto solo dei sensori visibili e del loro stato al momento dell’inserimento.

## Permessi e PIN

Kiosk usa `dashboard.card` per mostrare le due card, `ha` per leggere il pannello e inviare comandi e `overlay` per le conferme e il tastierino.

Anche se nascondi una riga, il tablet continua a ricevere gli attributi del sensore. Limita l’accesso al pannello alle persone autorizzate.

Il PIN vale solo per il pannello condiviso. Home Assistant lo riceve insieme al comando di disinserimento. Usa HTTPS ed evita di registrare nei log i dati delle chiamate di servizio.

## Risoluzione dei problemi

| Problema | Cosa controllare |
| --- | --- |
| Il pannello non compare | Controlla la connessione a Home Assistant e aggiorna l’elenco. Se l’ID dell’entità è cambiato, seleziona di nuovo il pannello. |
| Pannello incompatibile | Aggiorna sia l’integrazione Home Assistant sia il plugin Kiosk. |
| Dati HA troppo grandi | Abbrevia i nomi dei sensori e delle zone o riduci il numero di sensori nel pannello di Home Assistant. |

Prima di aggiornare salva la plancia e le impostazioni. Il plugin sostituisce la vecchia versione autonoma con lo stesso ID. Configura le associazioni dei sensori su Home Assistant. Per tornare indietro, disabilita i comandi su entrambi i sistemi e ripristina le versioni precedenti con le rispettive impostazioni.
