# Your wall panel

[Installation](../README.md) · [Italiano](guide-it.md)

## Settings

| Option | How it works |
| --- | --- |
| Language | English by default. Choose Italiano in the plugin settings. |
| HA panel | Select the shared panel. Refresh the list if it is missing. |
| Enable real commands | Off by default. Preview lets you review actions without entering a PIN or sending commands. |
| Name | Optional. The control card uses the HA panel name by default. The arming dialog shows the selected profile. |
| Layout | Vertical or horizontal. Both follow your dashboard theme. |

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="media/triggered-en-dark.png">
  <img src="media/triggered-en-light.png" width="500" alt="Triggered Night alarm in both layouts">
</picture>

## Security Overview

Home Assistant sends the last known motion or opening and the source of the event. Kiosk uses the panel’s time zone, even when the tablet is set to another one. Tap a sensor for the exact time. **Last change** also includes closures and returns to idle. [How the panel finds an event](https://github.com/danielebuso/ha-protect-alarm/blob/main/docs/guide.md).

Tap a sensor for details. Choose **Highlights** to show visible alerts. The moon and house badges estimate which sensors were active at arming. A warning triangle marks uncertainty. The count covers visible sensors only.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="media/sensors-en-dark.png">
  <img src="media/sensors-en-light.png" width="334" alt="Night armed with a side door to check">
</picture>

You can confirm open contacts and tamper warnings after reviewing them. Protect may refuse to arm. Missing contacts and invalid assignments block the affected profile. If the review changes, check the updated list before confirming. Check Protect directly if a command is unconfirmed.

## Permissions and data

The plugin uses `dashboard.card` for both cards, `ha` for panel data and commands, and `overlay` for confirmation and PIN entry. It uses Kiosk’s existing HA connection. No separate recorder credentials are needed.

The tablet receives hidden sensor attributes too. Restrict panel access. The PIN travels in HA service data and is never saved in plugin settings. Protect the connection and avoid logging service calls. The PIN only applies to the shared panel.

## Compatibility

This plugin works with Protect Alarm 1.0.0 and 1.0.1 in Home Assistant. Update both extensions if the panel is incompatible. Reselect the panel after an entity ID change. Shorten labels or reduce the number of rows in HA if an event is too large.

Back up the dashboard and settings before updating. This plugin replaces the older standalone plugin with the same ID. Configure its sensor assignments in HA. For rollback, disable commands on both sides and restore the previous pair and matching settings.
