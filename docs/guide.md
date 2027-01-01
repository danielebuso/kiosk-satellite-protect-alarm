# Protect Alarm on your tablet

[Installation](../README.md) · [Italiano](guide-it.md)

## Settings

| Plugin setting | What it does |
| --- | --- |
| Protect Alarm · Home Assistant | Select the panel both cards use. |
| Language | Choose the language for the cards and dialogs. |
| Enable real commands | Off by default. Turn it on after enabling commands in Home Assistant. |

| Card setting | What it does |
| --- | --- |
| Name | Give the card a title on this dashboard. The arming dialog still shows the selected profile. |
| Layout | On the control card, choose **Vertical** to put the buttons below the status or **Horizontal** to put them alongside it. |

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="media/triggered-en-dark.png">
  <img src="media/triggered-en-light.png" width="500" alt="Triggered Night alarm in both layouts">
</picture>

## Before you arm

Tap **Night** or **Away** to check the sensors assigned to that profile.

- If you see **open doors or windows** or a **tamper warning**, you can confirm after reviewing the list. Protect may still refuse to arm.
- If a **contact sensor is unavailable** or its profile assignment is invalid, you can’t arm that profile. Check the configuration in Home Assistant.

If a sensor changes while the dialog is open, review the updated list. If the tablet can’t confirm the result of a command, check the alarm in Protect.

## Security Overview

Tap a sensor to see its profiles, battery level when available, and [where the event time comes from](https://github.com/danielebuso/ha-protect-alarm/blob/main/docs/guide.md). Times use the panel’s time zone.

If you open a door at 08:10 and close it two minutes later, **Last opened** shows 08:10 and **Last change** shows 08:12. The same distinction applies to motion and a return to idle. When the event time is unknown, the card hides the line under the sensor’s name.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="media/sensors-en-dark.png">
  <img src="media/sensors-en-light.png" width="334" alt="Night armed with a side door to check">
</picture>

The moon and house mark sensors in the active profile. A triangle means you should check that sensor. The estimate counts only visible sensors and reflects their state when you armed the alarm.

## Permissions and PIN

Kiosk uses `dashboard.card` to display both cards, `ha` to read the panel and send commands, and `overlay` for confirmations and the keypad.

Hiding a row only changes what you see. The tablet still receives the sensor’s attributes. Limit access to the panel accordingly.

The PIN applies only to the shared panel. Home Assistant receives it as part of the disarm service call. Use HTTPS and avoid logging service data.

## Troubleshooting

| Problem | What to check |
| --- | --- |
| Panel missing | Check the Home Assistant connection and refresh the list. If the entity ID changed, select the panel again. |
| Incompatible panel | Update both the Home Assistant integration and the Kiosk plugin. |
| HA data too large | Shorten sensor names and zone labels or reduce the number of sensors in the Home Assistant panel. |

Back up your dashboard and settings before updating. This plugin replaces the older standalone plugin with the same ID. Configure sensor assignments in Home Assistant. To roll back, disable commands in both places and restore the previous versions and their settings.
