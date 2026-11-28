# Fireball Fight Utils (Ornithe 1.8.9)

**Essential Fireball Fight utilities for Minemen Club 1.8.9, built for Ornithe and OneClient.**

## Features

- **Blockhit Sound.** Plays a configurable sound cue whenever you block an incoming hit with your sword. Includes 13 built-in 1.8.9 presets, custom sound IDs, volume and pitch sliders, and an in-game preview button.
- **End Stone Glass.** Renders End Stone defense blocks around beds (`3 blocks`, `5 blocks`, or `Always`) as see-through glass so you can spot beds through defenses. Automatically falls back to translucent ghost blocks on clear-glass resource packs, with full Argentum chunk renderer support.
- **SpawnProt Timer.** Shows opponent respawn and spawn protection countdowns above the crosshair after kills, with multi-player tracking, team colors, and self spawn-protection alerts.
- **Match Timer.** Automatically starts, stops, and resets on Minemen Club Fireball Fight match start and end messages, with manual `/timer` controls.
- **Built for OneClient.** Configure every toggle, preset, and slider inside the OneClient mod menu (OneConfig), and drag or resize both HUD overlays in the OneClient HUD editor.
- **Minemen Club aware.** Automatically activates on Minemen Club (`minemen.club`, `mmc.gg`, `mineman.club`) and stays inactive on other servers.

## Commands & Controls

- Press **Right Shift** in OneClient to open **Fireball Fight Utils** in the mod menu.
- `/endstone [on|off|3|5|always]` to toggle End Stone Glass or change its bed radius.
- `/timer [start|stop|reset]` to manually control the match timer.

## Building

```bash
./gradlew test build
```
