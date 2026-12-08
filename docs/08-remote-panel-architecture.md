# Remote Panel (stretch): architecture plan

Goal (Sky): one customizable widget/app to control smart devices: switch which streaming speaker plays Spotify, Spotify control, a Hatch Baby Wi-Fi light, Smart Life lights, Wi-Fi air conditioners.

Status: planned only. Built after the main app is solid, in demo mode only. No real accounts, credentials or device traffic until Sky approves and supplies his own setup.

## Layers

```
UI (Compose app + Glance widgets)  ->  PanelRepository  ->  DeviceAdapter (one per ecosystem)
                                           |                    DemoAdapter (default, fake devices, latency, failures)
                                           |                    SpotifyAdapter (Web API, OAuth PKCE, needs Premium for playback control)
                                           |                    HatchAdapter (no public API; unofficial, risky)
                                           |                    TuyaSmartLifeAdapter (Tuya cloud API or local LAN keys)
                                           |                    AcAdapter (per brand cloud, or Matter if supported)
                                           +-- Scenes, Shortcuts, Layout store (JSON)
```

Adapter contract: `discover()`, `state(deviceId)`, `command(deviceId, Command)`, `capabilities`. Commands: power, brightness, color/temp, volume, play/pause/next, transfer playback to device, set mode, set temperature.

Widget rule: widgets send commands through a short-lived broadcast to the repository and render the last known state. Optimistic state with rollback on failure.

## Feasibility notes by ecosystem (to verify when Sky answers)

| Ecosystem | Likely route | Caveat |
| --- | --- | --- |
| Spotify | Spotify Web API (OAuth), transfer playback to a Connect device | Playback control needs Premium; app registration needed |
| Streaming speakers | Through Spotify Connect device list | Depends on brand |
| Hatch Baby | No official API | Unofficial cloud API, may break, terms risk |
| Smart Life | Tuya Cloud (developer account) or Tuya local protocol | Needs Tuya IoT project or local keys |
| Wi-Fi air conditioners | Brand cloud, or Matter / IR bridge | Brand dependent |

## Demo mode

Fake rooms and devices, scene buttons, Spotify mock with 3 speakers, random latency and occasional failures to exercise the optimistic UI. Same widget layouts as the real thing.

## Layout model

Panels are grids of tiles (1x1, 2x1, 2x2). Tile types: toggle, slider, speaker picker, now playing, scene, AC dial. Per-panel theme from the same engine as Grok Bot Widget (shared design module later).
