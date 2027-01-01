<h1 align="center">
  <img src="assets/icon.png" width="72" height="72" alt=""><br>
  Protect Alarm for Kiosk Satellite
</h1>

<p align="center">Control UniFi Protect from your wall tablet and check sensors room by room.</p>

<p align="center">
  <a href="https://github.com/danielebuso/kiosk-satellite-protect-alarm/actions/workflows/build.yml"><img src="https://github.com/danielebuso/kiosk-satellite-protect-alarm/actions/workflows/build.yml/badge.svg?branch=main&amp;event=push" alt="Build and tests"></a>
  &nbsp;·&nbsp; <a href="docs/it.md">Italiano</a>
  &nbsp;·&nbsp; <a href="https://github.com/danielebuso/ha-protect-alarm">Home Assistant</a>
  &nbsp;·&nbsp; <a href="docs/development.md">Development</a>
</p>

Set up your profiles, PIN and zones in [Protect Alarm for Home Assistant](https://github.com/danielebuso/ha-protect-alarm). The **Protect Alarm** card controls Night and Away. **Security Overview** shows what’s happening in each zone.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/media/controls-en-dark.png">
    <img src="docs/media/controls-en-light.png" width="560" alt="Vertical and horizontal cards showing the Night and Away buttons">
  </picture>
</p>

## Installation

You’ll need Kiosk Satellite 2026.12.27 or later, Android 7 or later and Protect Alarm 1.0.0 or 1.0.1 in Home Assistant.

On the tablet, turn on **Enable Plugins** in **Settings → Plugin Manager**, then open the link below.

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=danielebuso/kiosk-satellite-protect-alarm)

### Manual installation

1. In **Plugin Manager → Add plugin**, paste `https://github.com/danielebuso/kiosk-satellite-protect-alarm` and choose **Preview**.
2. Review the permissions, choose **Trust and install** and enable **Protect Alarm**.

### Connect your panel

In the plugin settings, select the Home Assistant panel to use for both cards. Leave **Enable real commands** off for the first test.

If the list is empty, check that Kiosk is connected to the Home Assistant instance where you set up Protect Alarm, then refresh the list.

## Protect Alarm

Add **Protect Alarm** to your dashboard. Choose **Vertical** for a narrow column or **Horizontal** to fit the status and buttons on one line. Both layouts follow your Kiosk theme.

With a window open, tap a profile that includes it, such as **Night**. The confirmation should list the window. In preview mode you can confirm without sending a command or entering a PIN.

To control the alarm, enable commands on the Home Assistant panel and turn on **Enable real commands** in Kiosk. Protect may refuse to arm with a window open. Tap **Disarm** to open the keypad.

**Use HTTPS for the Kiosk connection to Home Assistant.** This connection carries sensor data, alarm commands and the disarm PIN. The plugin never saves the PIN in its settings or connects directly to the recorder.

## Security Overview

This card groups sensors by Home Assistant area or by the zones you defined in Protect Alarm. Tap **Highlights** to find open doors, motion and warnings.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/media/sensors-en-dark.png">
    <img src="docs/media/sensors-en-light.png" width="334" alt="Night armed with one of three contacts to check">
  </picture>
</p>

The time under a sensor’s name shows its last opening or motion. The state on the right updates live. Tap the row for the exact time, source and most recent state change.

**Night · Estimate 2/3** means two of the three visible sensors assigned to Night appeared active when you armed the alarm. The triangle marks the one to check. Protect decides which sensors to exclude.

[Settings and troubleshooting](docs/guide.md) · [Report a problem](https://github.com/danielebuso/kiosk-satellite-protect-alarm/issues/new/choose) · [MIT](LICENSE)

*Screenshots use simulated devices.*

*Protect Alarm is an unofficial plugin. It is not affiliated with or endorsed by Ubiquiti.*
