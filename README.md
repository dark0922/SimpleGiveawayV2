# Simple Giveaway V2

By **dark0922**

Wheel-spin giveaways for Paper 26.2 (Java + Bedrock through Geyser/Floodgate). A host starts a giveaway,
players enter, entries close, and a wheel of player heads spins and lands on the winner. Prizes are
manual: the wheel only picks the winner, and the host hands over the prize.

## Install

1. Stop the server.
2. Remove the V1 jar from `plugins/`. V1 and V2 can't run together because they share commands.
3. Add `SimpleGiveaway-2.0.0.jar` and start the server.

If a V1 `config.yml` is still in `plugins/SimpleGiveaway/`, V2 moves it to `config-v1-backup-<date>.yml`
and creates a fresh one.

## Build

GitHub Actions builds the jar on every push (Actions tab > latest run > Artifacts > SimpleGiveaway).
To build locally, run `gradle build` (Java 25). The jar ends up in `build/libs/`.

## Commands

| Command | Who | What it does |
| --- | --- | --- |
| `/genter`, `/gleave`, `/gstatus` | everyone | enter, leave, check |
| `/gstart [prize]` | host | start a giveaway (the prize is only a label) |
| `/gclose` | host / manager | 3-2-1 countdown, lock, spin |
| `/gcancel` | host / manager | cancel (before entries lock) |
| `/gremove <player>` | host / manager | remove someone before entries lock |
| `/gtest [entries] [beam or center]` | test | the real sequence with fake entries, only you see it (e.g. `/gtest 50 warden`) |
| `/giveaway beam [name]`, `/giveaway block [name]` | test | force a beam or center piece until the next reload |
| `/giveaway history [n]` | admin / manager | recent giveaways |
| `/giveaway reload` | admin | reload all files (blocked while a giveaway runs; broken files are rejected) |
| `/giveaway discord test` | admin | send a test message to the webhook |

## Permissions

`giveaway.enter` (default everyone), `giveaway.host`, `giveaway.manager` (close or cancel any giveaway,
but never withdraw or replace the host), `giveaway.test`, `giveaway.admin`.

## Files

- `config.yml`: timings, wheel layout, center pieces and odds, effects, Discord
- `messages.yml`: every chat and HUD message
- `sounds.yml`: every sound (any Minecraft sound, volume, pitch)
- `announcements.yml`: winner announcement styles (random, fixed or rotate)
- `history.log`: one line per giveaway
- `active.yml` / `pending.yml`: restart and crash handling (don't edit these)

## How it is built

Each job has its own manager. The wheel only animates and never makes decisions.

| Package | Classes |
| --- | --- |
| `core` | `SessionManager` (single source of truth for the phase), `Session`, `Phase`, `LockManager` (one wheel at a time), `TimerManager`, `SequenceManager` (start, close, lock, spin, finish, cancel, test) |
| `players` | `EntryManager` (enter/leave, spam guard), `RoleManager` |
| `wheel` | `Wheel`, `WheelLayout` (growing wheel and second ring), `HeadManager`, `CenterPieceManager` (weighted random), `BeamStyles` (library), `MobBeams` (hard-locked mob beams), `StylePainter`, `ChunkKeeper` |
| `effects` | `SoundManager`, `EffectsManager` (win/lose particles and fireworks) |
| `display` | `Messages`, `HudManager`, `Announcer` (styles), `SmallCaps` |
| `data` | `ConfigManager` (auto-update and reload safeguard), `AbortManager` (restart/crash), `HistoryManager`, `DebugLog` |
| `integrations` | `DiscordManager` (webhook) |
| `listeners` | `ConnectionListener`, `ProtectionListener` |
| `api` | `GiveawayEvents` (Start, Enter, Leave, Lock, Spin, Win) |

## Author

Created by dark0922. Copyright (c) 2026 dark0922. All rights reserved.
