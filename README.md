# SolarHub

**SolarHub** is a modular Hub/Lobby plugin for **Paper** servers featuring spawn management, world protection, customizable hotbar & gadgets, interactive GUI menus, animated scoreboard and tablist, persistent cosmetics (particles, hats, pets, and suits), parkour with Top 10 leaderboard, queue system, NPCs, holograms, moderation tools, persistent storage (YAML/SQLite/MySQL), and per-player multi-language support.

- **Version:** `1.2.1`
- **Platform:** Paper `26.4` or higher
- **Java:** `25` or higher
- **Optional / Recommended Dependencies:** `PlaceholderAPI`, `LuckPerms`, `DecentHolograms`, `FancyNpcs`

---

## Table of Contents

- [Features](#-features)
- [Installation & Building](#-installation--building)
- [Commands](#-commands)
- [Permissions](#-permissions)
- [Configuration](#-configuration)
- [Hotbar & Menu Actions](#-hotbar--menu-actions)
- [Placeholders & Text Formatting](#-placeholders--text-formatting)
- [Persistent Storage](#-persistent-storage)
- [Project Architecture](#-project-architecture)

---

## ✨ Features

### Spawn & Join Experience
- Configurable join gamemode, inventory clearing, health/hunger restoration, and automatic teleport to spawn.
- Customizable welcome experience with **Title/Subtitle**, **ActionBar**, **MOTD**, **sound**, and **join fireworks** (`solarhub.join.firework`).
- Customizable join/quit messages with silent join support (`solarhub.join.silent`).
- Set spawn via `/setspawn`, teleport back via `/spawn` or `/hub` (`/lobby`), and automatic void recovery.

### World Protection
- Toggleable protection against block breaking/placing, damage, hunger, item dropping/picking up, weather changes, and daylight cycle (locked time).
- Per-player build mode (`/build`) and granular bypass permissions.

### Navigation, Hotbar & Gadgets
- Fully configurable hotbar in `hotbar.yml` with inventory interaction protection outside build mode.
- **Server Selector** and **Lobby Selector** menus powered by the `BungeeCord` plugin messaging channel (including live network player counts, automatic current-lobby detection via `GetServer` with `server-id` fallback, visual highlighting, and redundant-reconnect protection).
- **3-State Player Visibility:** *All*, *Staff Only*, and *None* (toggled via hotbar item or profile menu).
- **Hub Gadgets:**
  - **Hub Pearl (`HUB_PEARL`):** ride an ender pearl across the hub with configurable velocity and cooldown.
  - **Grappling Hook (`GADGET:GRAPPLE`):** fishing rod grapple to launch yourself toward the hook.
  - **Speed Boost (`GADGET:SPEED`):** toggles Speed II and Jump Boost I.
  - **Elytra (`GADGET:ELYTRA`):** equips an elytra and launches the player into the air.
- **Double Jump** and **Launchpads** with configurable velocity, blocks/plates, cooldown, and sounds.

### Animated Scoreboard & Tablist
- Sidebar scoreboard with frame-based animated title and lines at configurable tick intervals.
- Animated tablist header and footer, custom player name format, and per-world exclusions.

### Cosmetics
Accessible via `/cosmetics` (or the profile menu) and persisted per player:
- **9 Particles:** Flame, Hearts, Music Notes, Portal, End Rod, Emerald, Clouds, Soul Flame, and Cherry Petals.
- **9 Hats:** Space Helmet, TNT, Melon, Pumpkin, Glowstone, Sea Lantern, Solar Beacon, Slime Block, and Diamond Block.
- **9 Pets:** Wolf, Cat, Fox, Allay, Parrot, Bee, Axolotl, Panda, and Sniffer — follow their owner, can be **ridden** (`/pet ride`), and support **individual custom names per pet** (`/pet name <name>`).
- **6 Suits:** dyed leather armor sets (Solar, Crimson, Ocean, Emerald, Galaxy, and Ghost).

### Parkour & Top 10 Leaderboard
- In-game setup for start, multiple checkpoints, and finish (`/solarhub parkour`).
- Live timer, quick reset, persistent records in `data/parkour.yml`, **Top 10 leaderboard** (`/solarhub parkour top`), and PlaceholderAPI placeholders for holograms/scoreboards.

### Queue System
- Server queue management (`/queue <server>`, `/leavequeue`) with configurable processing interval and automatic proxy transfer.

### NPCs & Holograms
- **NPCs** *(requires `FancyNpcs`)*: create and remove interactive NPCs via `/solarhub npc` with persistent click actions stored in `data/npcs.yml`.
- **Holograms** *(requires `DecentHolograms`)*: create multiline holograms (split with `|`) and remove them via `/solarhub hologram`.

### Moderation, Chat & Social Links
- **Moderation:** mute/unmute hub chat (`/solarhub mutechat`), clear chat (`/solarhub clearchat`), maintenance mode with automatic kick (`/solarhub maintenance [on|off]`), and configurable command blocker / anti-tab (`/pl`, `/plugins`, `/ver`, etc.).
- **Chat & Announcements:** customizable chat format with placeholders, per-player cooldown, and periodic automated announcements.
- **Social Links:** `/discord`, `/website`, and `/store` commands with clickable URLs and hover text.

### Profile & Multi-language
- Profile menu (`/profile`) displaying the player's head to toggle visibility, double jump, flight, open cosmetics, and switch their **personal language** among 4 built-in locales: **English (`en`)**, **Spanish (`es`)**, **French (`fr`)**, and **Portuguese (`pt`)**.

---

## 📦 Installation & Building

### Build from Source
Requires **Java 25+** and **Apache Maven**:

```bash
mvn clean package
```

The compiled JAR will be output to `target/SolarHub-1.2.1.jar`.

### Server Installation
1. Copy `SolarHub-1.2.1.jar` into the `plugins/` folder of your **Paper 26.4+** server.
2. *(Optional / Recommended)* Install `PlaceholderAPI`, `LuckPerms`, `DecentHolograms`, and/or `FancyNpcs`.
3. Start the server to generate default configuration files in `plugins/SolarHub/`.
4. Customize your configuration and run `/solarhub reload`.

> **Proxy Note:** Server/lobby transfers, queues, current-lobby auto-detection, and global player counts (`%network_online%`) require running behind a proxy supporting the `BungeeCord` plugin messaging channel (such as Velocity or BungeeCord) with matching server names.

---

## 💻 Commands

### Admin Commands

| Command | Aliases | Permission | Description |
| --- | --- | --- | --- |
| `/solarhub reload` | `/sh`, `/hubcore` | `solarhub.command.reload` | Reloads configurations, messages, and modules. |
| `/solarhub npc spawn <id> <action> [name]` | — | `solarhub.command.use` | Spawns an interactive NPC at your location *(requires FancyNpcs)*. |
| `/solarhub npc remove <id>` | — | `solarhub.command.use` | Removes an NPC by ID. |
| `/solarhub hologram create <id> <line1\|line2>` | — | `solarhub.command.use` | Creates a multiline hologram *(requires DecentHolograms)*. |
| `/solarhub hologram remove <id>` | — | `solarhub.command.use` | Removes a hologram by ID. |
| `/solarhub parkour <setstart\|setcheckpoint\|setend\|reset>` | — | `solarhub.command.use` | Configures or resets the parkour course. |
| `/solarhub mutechat` | — | `solarhub.command.moderation` | Mutes or unmutes hub chat. |
| `/solarhub clearchat` | — | `solarhub.command.moderation` | Clears chat for players without chat bypass. |
| `/solarhub maintenance [on\|off]` | — | `solarhub.command.moderation` | Toggles maintenance mode. |
| `/setspawn` | — | `solarhub.command.setspawn` | Sets the hub spawn point at your current location. |
| `/build [player]` | `/buildmode` | `solarhub.command.build` / `.others` | Toggles build mode for yourself or another player. |
| `/fly [player]` | — | `solarhub.command.fly` / `.others` | Toggles flight for yourself or another player. |

### Player Commands

| Command | Aliases | Permission | Description |
| --- | --- | --- | --- |
| `/spawn` | — | `solarhub.command.spawn` | Teleports to the hub spawn. |
| `/hub` | `/lobby` | `solarhub.command.hub` | Teleports to the hub. |
| `/profile` | `/perfil`, `/settings` | — | Opens the profile, settings, and language menu. |
| `/cosmetics` | `/cosmeticos` | — | Opens the cosmetics menu. |
| `/pet` | `/mascota` | — | Opens the pets menu. |
| `/pet name <name>` | — | `solarhub.cosmetics.pets.rename` | Renames your active pet (saved per pet, max 32 chars). |
| `/pet ride` | — | `solarhub.cosmetics.pets.ride` | Rides your active pet. |
| `/queue <server>` | — | — | Joins the queue for a server. |
| `/leavequeue` | `/salircola` | — | Leaves your current queue. |
| `/solarhub parkour top` | — | — | Displays the Top 10 parkour leaderboard. |
| `/discord` | `/dc` | `solarhub.command.social` | Displays the Discord invite link. |
| `/website` | `/web`, `/foro` | `solarhub.command.social` | Displays the website link. |
| `/store` | `/tienda`, `/shop` | `solarhub.command.social` | Displays the store link. |

---

## 🔐 Permissions

Permission nodes can be remapped under the `permissions` section of `config.yml`. Defaults and inheritance are declared in `plugin.yml`:

| Group / Permission | Description |
| --- | --- |
| `solarhub.*` | Full plugin access (includes `admin.*`, `mod.*`, `cosmetics.*`, and user features). |
| `solarhub.admin.*` | Full administration, staff commands, and all protection bypasses. |
| `solarhub.mod.*` | Moderation bundle: `/solarhub`, `/fly`, `bypass.chat`, `visibility.staff`, and `join.silent`. |
| `solarhub.command.use` / `reload` / `setspawn` | `/solarhub` usage, reload, and setting spawn. |
| `solarhub.command.spawn` / `hub` / `social` | `/spawn`, `/hub`, and social link commands. |
| `solarhub.command.build` / `build.others` | Build mode for self or other players. |
| `solarhub.command.fly` / `fly.others` | Flight for self or other players. |
| `solarhub.command.moderation` | Access to `mutechat`, `clearchat`, and `maintenance`. |
| `solarhub.bypass.build` / `chat` / `drop` / `pickup` / `damage` | World protection and chat cooldown bypasses. |
| `solarhub.bypass.maintenance` | Allows joining while maintenance mode is active. |
| `solarhub.bypass.commands` | Bypasses the command blocker and anti-tab filter. |
| `solarhub.visibility.staff` | Marks the player as Staff for the visibility filter. |
| `solarhub.join.silent` / `join.firework` | Silent join/quit messages / join fireworks. |
| `solarhub.doublejump.use` / `launchpad.use` / `pearl.use` | Double jump, launchpads, and Hub Pearl usage. |
| `solarhub.gadget.grapple` / `speed` / `elytra` | Grapple, speed boost, and elytra gadgets. |
| `solarhub.scoreboard.view` / `tablist.view` | Scoreboard and tablist visibility. |
| `solarhub.cosmetics.*` | All cosmetics (`particles.*`, `hats.*`, `pets.*`, `suits.*`, `pets.ride`, `pets.rename`). |

---

## ⚙️ Configuration

All files are generated automatically in `plugins/SolarHub/`:

| File | Purpose |
| --- | --- |
| `config.yml` | Brand, default language, `server-id` fallback, storage (`YAML`/`SQLITE`/`MYSQL`), module toggles, join settings, moderation, spawn, world protection, double jump, launchpads, hub pearl, chat, announcements, queue, social links, and permission nodes. |
| `hotbar.yml` | Hotbar items, slots, materials, lore, visibility states, and click actions. |
| `menus.yml` | `server-selector`, `lobby-selector` (with `current-lobby` / `other-lobby` styling), and custom server menus. |
| `scoreboard.yml` | Animated scoreboard, animated tablist, player name format, and disabled worlds. |
| `messages.yml` | Fallback messages file. |
| `lang/messages_en.yml`, `messages_es.yml`, `messages_fr.yml`, `messages_pt.yml` | Full translations and GUI texts in English, Spanish, French, and Portuguese. |
| `data/parkour.yml` | Saved parkour course locations and leaderboard records. |
| `data/npcs.yml` | Persisted NPC actions managed by SolarHub. |
| `data/players/` or `data/solarhub.db` | Persistent player data (depending on the configured storage backend). |

---

## 🧭 Hotbar & Menu Actions

Available actions in `hotbar.yml` (and NPC click actions):

- `MENU:<id>` — Opens a built-in menu (`server-selector`, `lobby-selector`, `profile` / `settings`, `cosmetics`, `particles`, `hats`, `pets`, `suits`) or any custom menu defined in `menus.yml`.
- `VISIBILITY_TOGGLE` — Cycles player visibility between *All*, *Staff Only*, and *None*.
- `HUB_PEARL` — Launches the rideable Hub Pearl.
- `GADGET:GRAPPLE` — Enables the grappling hook *(requires `FISHING_ROD` material)*.
- `GADGET:SPEED` — Toggles the speed & jump boost gadget.
- `GADGET:ELYTRA` — Equips/unequips an elytra with an upward launch.
- `SERVER:<name>` — Connects the player to a proxy server.
- `COMMAND:<command>` — Executes a command as the player.

---

## 🏷️ Placeholders & Text Formatting

### Color & Text Formats
All messages and menus support:
- Legacy `&` color/format codes (`&a`, `&l`, etc.).
- Hex colors using `&#RRGGBB`.
- **MiniMessage** tags (`<gradient:#FCB75C:#FFFFFF>SolarHub</gradient>`, `<#RRGGBB>`, etc.).

### Built-in Placeholders
- **Global:** `%brand%`, `%online%`, `%network_online%`, `%max_players%`
- **Per-player:** `%player%`, `%displayname%`, `%ping%`, `%world%`
- **LuckPerms** *(if installed)*: `%lp_prefix%`, `%lp_suffix%`, `%lp_group%`
- **Server/Lobby menus:** `%server_online%`, `%lobby_status%`
- **Chat format:** `%message%`

### PlaceholderAPI Expansion (`%solarhub_*%`)
When `PlaceholderAPI` is installed, SolarHub automatically registers the following placeholders:

| Placeholder | Description |
| --- | --- |
| `%solarhub_online%` | Players currently online on this lobby. |
| `%solarhub_network_online%` | Total players online across the proxy network. |
| `%solarhub_language%` | Player's active language (`EN`, `ES`, `FR`, `PT`). |
| `%solarhub_visibility%` | Current visibility mode (`ALL`, `STAFF`, `NONE`). |
| `%solarhub_flying%` | Whether flight is enabled (`true`/`false`). |
| `%solarhub_doublejump%` | Whether double jump is enabled (`true`/`false`). |
| `%solarhub_queue_server%` | Queued server name (or `Ninguna`). |
| `%solarhub_queue_pos%` | Current queue position (or `-`). |
| `%solarhub_parkour_best%` | Player's personal best parkour time. |
| `%solarhub_parkour_in_course%` | Whether the player is currently running the parkour course. |
| `%solarhub_parkour_top_<1-10>_name%` | Player name at rank `<1-10>` on the parkour leaderboard. |
| `%solarhub_parkour_top_<1-10>_time%` | Best time at rank `<1-10>` on the parkour leaderboard. |
| `%solarhub_cosmetic_particle%` | Equipped particle ID (or `none`). |
| `%solarhub_cosmetic_hat%` | Equipped hat ID (or `none`). |
| `%solarhub_cosmetic_pet%` | Equipped pet ID (or `none`). |
| `%solarhub_cosmetic_suit%` | Equipped suit ID (or `none`). |

---

## 💾 Persistent Storage

Configure `storage.type` in `config.yml`:
- `YAML` *(default)*: stores per-player files in `plugins/SolarHub/data/players/`.
- `SQLITE`: local SQLite database at `plugins/SolarHub/data/solarhub.db` powered by **HikariCP** connection pooling.
- `MYSQL`: remote MySQL database configured under `storage.mysql` powered by **HikariCP** (automatically falls back to `YAML` if the connection fails).

Player data is preloaded asynchronously on login (`AsyncPlayerPreLoginEvent`). When using `SQLITE` or `MYSQL`, parkour Top 10 records are also stored in `solarhub_parkour_records` and periodically synchronized across lobbies.

Persisted per player: language preference, visibility mode, flight state, double jump toggle, active cosmetics (particle, hat, pet, suit), and individual custom pet names.

---

## 🏗️ Project Architecture

```text
src/main/
├── java/dev/eychro/solarHub/
│   ├── SolarHub.java              # Plugin entrypoint
│   ├── core/                      # HubManager, Module interface, ModuleManager
│   ├── config/                    # ConfigManager, MessagesManager, MenusConfig, ScoreboardConfig
│   ├── model/                     # HubPlayer, ServerEntry, SpawnPoint
│   ├── service/                   # StorageService, YamlStorageService, SqlStorageService, PlayerDataService, ProxyService
│   ├── hook/                      # HookManager, PlaceholderAPIHook, SolarHubExpansion, LuckPermsHook, DecentHologramsHook, FancyNpcsHook
│   ├── module/
│   │   ├── announcement/          # Periodic announcements
│   │   ├── cosmetics/             # Particles, hats, pets, and suits
│   │   ├── hologram/              # Hologram management (DecentHolograms)
│   │   ├── hotbar/                # Hotbar items and dynamic states
│   │   ├── moderation/            # MuteChat, ClearChat, Maintenance, command blocker
│   │   ├── npc/                   # NPC management (FancyNpcs)
│   │   ├── parkour/               # Parkour course, checkpoints, and Top 10
│   │   ├── queue/                 # Server queue processing
│   │   ├── scoreboard/            # Animated scoreboard
│   │   ├── spawn/                 # Spawn point management
│   │   ├── tablist/               # Animated tablist
│   │   └── visibility/            # Player visibility (ALL / STAFF / NONE)
│   ├── gui/                       # Menu framework and built-in GUIs (Server, Lobby, Settings, Cosmetics, Particles, Hats, Pets, Suits)
│   ├── command/                   # CommandManager, BaseCommand, admin/ and user/ commands
│   ├── listener/                  # ListenerManager and 10 event listeners
│   └── util/                      # TextUtil, ItemBuilder, LocationUtil, Permissions, SoundUtil, TaskUtil
└── resources/
    ├── plugin.yml
    ├── config.yml
    ├── hotbar.yml
    ├── menus.yml
    ├── scoreboard.yml
    ├── messages.yml
    └── lang/                      # messages_en.yml, messages_es.yml, messages_fr.yml, messages_pt.yml
```
