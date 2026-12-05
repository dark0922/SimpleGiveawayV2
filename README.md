<div align="center">

# 🎡 Simple Giveaway V2

**A manual giveaway plugin for Paper with a spinning wheel of player heads.**

![Version](https://img.shields.io/badge/Version-2.0.0-purple) ![Paper](https://img.shields.io/badge/Paper-26.2-blue) ![Java](https://img.shields.io/badge/Java-25-orange) ![Bedrock](https://img.shields.io/badge/Bedrock-supported-green) ![Author](https://img.shields.io/badge/By-dark0922-lightgrey)

</div>

---

A host starts a giveaway, players enter, and a giant wheel of **player heads** spins in mid-air to pick a
random winner. A mob head or block in the middle fires beams at the heads until one locks onto the winner,
followed by an announcement, effects, sounds and fireworks.

> **The plugin never touches items.** The host decides the prize and hands it over by hand, so it works
> with any item, rank or custom plugin reward.

## Features

- 🎡 **Spinning head wheel.** Every entrant's head appears on the wheel. It grows with the number of entries and adds a second ring, spinning the other way, for big giveaways.
- 🐉 **Center pieces.** A spinning gold, diamond, beacon or emerald block, or a rarer mob head: Warden, Blaze, Enderman, Villager or Elder Guardian.
- ⚡ **Beams.** Each mob head fires its own beam (sonic booms, fire charges, ender particles and more) in a random style. Blocks fire one of 100+ library beams. Beams hop between heads, then lock onto the winner.
- 🏆 **Winner moment.** 15 announcement styles (Royal, Rainbow, Fire, Ice, Small Caps and more), a title screen, hearts for the winner, a sad wolf and thunder for everyone else, and a fireworks show.
- 🔊 **Ominous spin.** A heartbeat plays through the spin, and the tick sounds slow down as the wheel slows. Every sound can be changed.
- 📟 **Action-bar HUD.** Shows entries, locked and spinning to everyone who joined. The host sees the auto-close timer.
- 🛡️ **Safe.** A restart or crash cancels the giveaway cleanly and tells staff and players afterward. The wheel can't be hit, broken or unloaded mid-spin, and only one wheel runs at a time.
- 🧪 **Test spins.** Run the real sequence with fake players that only you can see.
- 📱 **Bedrock support.** Geyser/Floodgate players can join and win like anyone else.
- ⚖️ **Fair and simple.** The winner is picked before the wheel spins, at random from everyone who entered. The host can't enter their own giveaway.

## How it works

1. The host starts a giveaway with **`/gstart`** (a prize name is optional).
2. Players join with **`/genter`** or by clicking **[Click to Enter]** in chat.
3. The host closes the queue with **`/gclose`**, or it **closes by itself** after 2 minutes. At least 2 players are needed.
4. A 3-2-1 countdown gives players a last chance to join, then entries **lock**.
5. The wheel spins, the beam locks onto the winner, and the winner is announced.
6. The host hands the winner the prize.

## Commands

Everything starts with `/giveaway <argument>`. The short alias in brackets does the same thing.
`/giveaway help` is paged and clickable, and only shows the commands you're allowed to use.

| Command | Description | Permission |
|---|---|---|
| `/giveaway help [page]` | Shows the commands you can use | `giveaway.enter` |
| `/giveaway enter` (`/genter`) | Join the giveaway | `giveaway.enter` |
| `/giveaway leave` (`/gleave`) | Leave the giveaway (until entries lock) | `giveaway.enter` |
| `/giveaway status` (`/gstatus`) | Check the giveaway status | `giveaway.enter` |
| `/giveaway start [prize]` (`/gstart`) | Start a giveaway. The prize is optional | `giveaway.host` |
| `/giveaway close` (`/gclose`) | Countdown, lock entries and spin the wheel | `giveaway.host` / `giveaway.manager` |
| `/giveaway cancel` (`/gcancel`) | Cancel before entries lock | `giveaway.host` / `giveaway.manager` |
| `/giveaway remove <player>` (`/gremove`) | Remove a player before entries lock | `giveaway.host` / `giveaway.manager` |
| `/giveaway history [amount]` | Recent giveaways and winners | `giveaway.manager` |
| `/giveaway test [entries] [beam/center]` (`/gtest`) | Test spin with fake players, only you see it | `giveaway.test` |
| `/giveaway beam [name]` | Force a beam until the next reload | `giveaway.test` |
| `/giveaway block [name]` | Force a center piece and see the odds | `giveaway.test` |
| `/giveaway reload` | Reload all config files | `giveaway.admin` |
| `/giveaway discord test` | Send a test message to the Discord webhook | `giveaway.admin` |

**Test examples:** `/gtest 30` (bigger wheel), `/gtest 50` (second ring), `/gtest 10 warden` (force a mob head).

## Permissions

Staff permissions default to `op`, so **the plugin works immediately with zero configuration**, and everyone
can join a giveaway. No permissions plugin is required.

To let specific ranks (for example a "Staff" group) host giveaways without opping them, grant these nodes in
[LuckPerms](https://luckperms.net/) or any other permissions plugin:

| Node | Description | Default |
|---|---|---|
| `giveaway.enter` | Join, leave and check a giveaway | everyone |
| `giveaway.host` | Start a giveaway and close, cancel or remove players from your own | `op` |
| `giveaway.manager` | Close or cancel any giveaway as a backup for the host. Can never replace the host | `op` |
| `giveaway.test` | Test spins and beam / center piece previews | `op` |
| `giveaway.admin` | Reload, history and Discord test (includes `giveaway.test`) | `op` |
| `giveaway.*` | Wildcard covering all giveaway nodes | `op` |

**Example (LuckPerms):**

```
/lp group staff permission set giveaway.host true
```

This lets everyone in the `staff` group start and run their own giveaways, while the other staff nodes stay
op-only unless separately granted.

## Install

1. Put the jar in your **backend Paper server's** `plugins` folder.
2. Floodgate and Geyser are optional.
3. Start the server and give your staff the permissions above.

**Coming from V1?** Remove the V1 jar first, since the two can't run together. Your old `config.yml` is backed
up automatically and a fresh V2 config is created.

**Requires:** Paper 26.2 and Java 25.

## Configuration

Each file covers one part of the plugin. Missing settings are added automatically after updates, so you
never need to delete a file.

| File | What's in it |
|---|---|
| `config.yml` | Timings, wheel size, center pieces and their odds, effects, Discord |
| `messages.yml` | Every chat message, the HUD and the help menu |
| `sounds.yml` | Every sound (any Minecraft sound, with volume and pitch) |
| `announcements.yml` | The 15 winner announcement styles (random, fixed or rotating) |

**Bedrock note:** mob heads use custom skins. Bedrock players see a plain head unless the textures are added
to Geyser's custom skulls config.

## Build

With JDK 25 and Gradle:

    gradle build

The jar is written to `build/libs/`. You can also push this repo to GitHub: the included workflow builds
the jar. Open the **Actions** tab and download the `SimpleGiveaway` artifact.

## License

Copyright © 2026 **dark0922**. All Rights Reserved.

Free to download and use on your server. The source code is public to read, but it may not be copied,
modified, redistributed or claimed as your own without permission. See [LICENSE](LICENSE).
