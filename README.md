<div align="center">

# 🎡 Simple Giveaway V2

**A manual giveaway plugin for Paper with a spinning wheel of player heads.**

![Version](https://img.shields.io/badge/Version-2.0.0-purple) ![Paper](https://img.shields.io/badge/Paper-26.2-blue) ![Java](https://img.shields.io/badge/Java-25-orange) ![Bedrock](https://img.shields.io/badge/Bedrock-supported-green) ![Author](https://img.shields.io/badge/By-dark0922-lightgrey)

</div>

---

A wheel-spin giveaway plugin for Minecraft servers. A host starts a giveaway and players enter. When
entries close, a giant wheel of player heads spins in the sky and lands on the winner.

> **The plugin never touches items.** The wheel only picks the winner. The host hands over the prize, so
> it works with any item, rank or custom plugin reward.

---

## ✨ Features

**The wheel**
- A wheel of real player heads that floats in the sky where everyone can see it
- Grows with the number of entries, and adds a second ring (spinning the other way) for big giveaways
- A long spin with heartbeat sounds and ticks that slow down as the wheel slows
- The winner is picked first, so the animation is always fair

**Center pieces and beams**
- A spinning center piece: gold, diamond, beacon or emerald block, or one of 5 mob heads
- Mob heads are rarer (20%): Warden, Blaze, Enderman, Villager and Elder Guardian
- Each mob head fires its own beam (sonic booms, fire charges, ender particles and more) in a random style
- Blocks fire a random beam from a library of 100+
- Beams hop between heads, then lock onto the winner

**Winner moment**
- 15 winner announcement styles (Royal, Rainbow, Fire, Ice, Small Caps and more)
- A title screen for everyone who entered
- Hearts and a happy villager sound for the winner; a sad wolf and thunder for everyone else
- A firework show that never damages anyone

**Smart and safe**
- Live action bar HUD showing entries, locked and spinning
- Entries close automatically after 2 minutes, even if the host goes offline
- A server restart or crash cancels the giveaway cleanly and tells staff and players afterward
- The wheel can't be hit, broken or unloaded mid-spin, and only one wheel can run at a time
- Spam guard on enter/leave, and a reload that rejects broken config files
- Bedrock players fully supported

**Staff tools**
- Test spins with fake players that only you can see (`/gtest 50 warden`)
- Giveaway history log
- Optional Discord winner announcements by webhook
- Update checker: admins get a clickable download link when a new version is released
- Paged, clickable `/giveaway help` that only shows commands you're allowed to use

---

## 🎮 How a Giveaway Works

1. **Start:** the host runs `/gstart 32 Diamonds`.
2. **Enter:** players type `/genter` or click **[Click to Enter]** in chat.
3. **Close:** the host runs `/gclose`, or it closes automatically. A 3-2-1 countdown gives late players a last chance.
4. **Spin:** entries lock and the wheel appears and spins.
5. **Win:** the beam locks onto the winner, the announcement plays, and the host hands over the prize.

---

## 📜 Commands

`/giveaway help` shows these as clickable pages, and each player only sees the sections they can use.

**Player**

| Command | Description |
| --- | --- |
| `/genter` | Enter the current giveaway |
| `/gleave` | Leave the giveaway |
| `/gstatus` | See the giveaway's status |
| `/giveaway help [page]` | Show your commands |

**Host** (`giveaway.host`)

| Command | Description |
| --- | --- |
| `/gstart [prize]` | Start a giveaway (the prize is only a label) |
| `/gclose` | Countdown, lock entries and spin |
| `/gcancel` | Cancel before entries lock |
| `/gremove <player>` | Remove a player before entries lock |

**Manager** (`giveaway.manager`)

| Command | Description |
| --- | --- |
| `/giveaway history [amount]` | Recent giveaways and winners |

**Testing** (`giveaway.test`)

| Command | Description |
| --- | --- |
| `/gtest [entries] [beam/center]` | Test spin only you can see; the report shows what's enabled |
| `/giveaway beam [name]` | Force a beam |
| `/giveaway block [name]` | Force a center piece and see the odds |

**Giveaway Utilities** (`giveaway.admin`): win/lose sound, particle, effect and fireworks

| Command | Description |
| --- | --- |
| `/giveaway toggles` | See what's enabled and disabled |
| `/giveaway enable <option>` | Turn on `win-sound`, `lose-sound`, `win-particle`, `lose-particle`, `win-effects`, `lose-effects` or `fireworks` |
| `/giveaway disable <option>` | Turn one of those off |
| `/giveaway set <option> <value> [level]` | Pick the win/lose sound, particle or Minecraft effect (one of each) |

Enable, disable and set are locked while a giveaway, test or wheel is active.

**Admin** (`giveaway.admin`)

| Command | Description |
| --- | --- |
| `/giveaway reload` | Reload all config files |
| `/giveaway discord test` | Send a Discord test message |

## 🔑 Permissions

| Permission | Who | Default |
| --- | --- | --- |
| `giveaway.enter` | Enter and leave giveaways | Everyone |
| `giveaway.host` | Start giveaways and run your own | OP |
| `giveaway.manager` | Close or cancel any giveaway as a backup (can never replace the host) | OP |
| `giveaway.test` | Test spins and previews | OP |
| `giveaway.admin` | Reload, history, Discord (includes test) | OP |
| `giveaway.*` | All of the above | OP |

---

## 📦 Installation

1. Download `SimpleGiveaway-2.0.0.jar`.
2. Stop your server and put the jar in your `plugins` folder.
3. Start the server. The console shows `Simple Giveaway 2.0.0 by dark0922 ready.`

**Coming from V1?** Remove the V1 jar first, since the two can't run together. Your old `config.yml`
is backed up automatically and a fresh V2 config is created.

**Requirements:** Paper 26.2 or newer and Java 25. Geyser and Floodgate are optional (for Bedrock players).

---

## ⚙️ Configuration

Each file covers one part of the plugin, and missing settings are added automatically after updates.

| File | What's in it |
| --- | --- |
| `config.yml` | Timings, wheel size, center pieces and their odds, effects, Discord |
| `messages.yml` | Every chat message, the HUD and the help menu |
| `sounds.yml` | Every sound (any Minecraft sound, with volume and pitch) |
| `announcements.yml` | The 15 winner announcement styles |

**Bedrock note:** mob heads use custom skins. To show them to Bedrock players, add the textures to
Geyser's custom skulls config. Otherwise Bedrock players see a plain head.

---

## 📄 License

Copyright © 2026 dark0922. All Rights Reserved.

Free to download and use on your server. The source code is public to read, but it may not be copied,
modified, redistributed or claimed as your own without permission. See [LICENSE](LICENSE).
