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

Set up profiles, PIN and zones once in [Protect Alarm for Home Assistant](https://github.com/danielebuso/ha-protect-alarm). Choose the same panel in Kiosk.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/media/controls-en-dark.png">
    <img src="docs/media/controls-en-light.png" width="560" alt="Vertical and horizontal cards showing the Night and Away buttons">
  </picture>
</p>

## Install on your tablet

Use Kiosk Satellite 2026.12.27 or later on Android 7 or later. Pair this plugin with **Protect Alarm 1.0.0** in Home Assistant. The plugin uses Kiosk’s existing Home Assistant connection, so you don’t need to sign in to the recorder on the tablet.

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=danielebuso/kiosk-satellite-protect-alarm)

1. In **Plugin Manager → Add plugin**, paste `https://github.com/danielebuso/kiosk-satellite-protect-alarm` and choose **Preview**.
2. Review the permissions, choose **Trust and install** and enable **Protect Alarm**.
3. In the plugin settings, choose your language and select the shared Home Assistant panel. Leave **Enable real commands** off while testing.

Only compatible panels appear in the list. If it’s empty, check that Kiosk is connected to the same Home Assistant instance, then refresh the list. You only need to choose the panel once for both cards.

## Add the controls

Edit your dashboard and add **Protect Alarm**. Choose **Vertical** for a narrow column or **Horizontal** to keep the alarm status and buttons on one line. Both layouts follow your Kiosk theme. Use **Name** to give the card a shorter title on this tablet. The confirmation still shows the linked panel’s name.

Try tapping **Night** with a window open. The preview lists the open contacts assigned to that profile. You can step through the confirmation without sending a command or entering a PIN.

When you’re ready, enable commands on the Home Assistant panel and turn on **Enable real commands** in Kiosk. Protect may refuse to arm with a window open. An unavailable contact blocks arming the affected profile. When you return, tap **Disarm** to open the keypad.

## Security Overview

Add **Security Overview** to the same dashboard or a separate page. It uses the areas and custom zones you set up in Home Assistant. Choose **Highlights** to find open doors and other alerts, or tap a sensor to see its profiles and battery level when available.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/media/sensors-en-dark.png">
    <img src="docs/media/sensors-en-light.png" width="334" alt="Night armed with one of three contacts to check">
  </picture>
</p>

The time below each sensor is the last known motion or opening. Tap the row to see when it happened, whether Protect or Home Assistant reported it, and when the state last changed. If there’s no reliable event time, the second line stays hidden.

**Night · Estimate 2/3** means two of the three visible sensors assigned to Night appeared active at arming. The triangle marks the one to check. The state on the right updates live. Protect decides which sensors it excludes.

*Screenshots use simulated devices.*

[Settings, permissions and data](docs/guide.md) · [Report a problem](https://github.com/danielebuso/kiosk-satellite-protect-alarm/issues/new/choose) · [MIT](LICENSE)
