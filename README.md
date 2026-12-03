# SolarHub

**SolarHub** es un plugin modular para servidores **Paper** diseñado para ofrecer un sistema completo de Hub/Lobby: spawn, protección del mundo, hotbar con gadgets, menús interactivos, scoreboard y tablist animados, cosméticos (partículas, sombreros, mascotas y trajes), parkour con Top 10, sistema de colas, NPCs, hologramas, moderación, almacenamiento persistente (YAML/SQLite/MySQL) y soporte multi-idioma por jugador.

- **Versión:** `1.0.0`
- **Plataforma:** Paper `26.3` o posterior
- **Java:** `25` o posterior
- **Dependencias opcionales / recomendadas:** `PlaceholderAPI`, `LuckPerms`, `DecentHolograms`, `FancyNpcs`

---

## Tabla de contenidos

- [Características](#-características)
- [Instalación y compilación](#-instalación-y-compilación)
- [Comandos](#-comandos)
- [Permisos](#-permisos)
- [Configuración](#-configuración)
- [Acciones de Hotbar y Menús](#-acciones-de-hotbar-y-menús)
- [Placeholders y formato de texto](#-placeholders-y-formato-de-texto)
- [Almacenamiento persistente](#-almacenamiento-persistente)
- [Arquitectura del proyecto](#-arquitectura-del-proyecto)

---

## ✨ Características

### Entrada al Hub y Spawn
- Configuración de modo de juego al entrar, limpieza de inventario, restauración de salud/hambre y teletransporte automático al spawn.
- Bienvenida personalizable con **Título/Subtítulo**, **ActionBar**, **MOTD**, **sonido** y **fuegos artificiales** (`solarhub.join.firework`).
- Mensajes de entrada/salida configurables y soporte de entrada silenciosa (`solarhub.join.silent`).
- Punto de spawn configurable con `/setspawn`, teletransporte con `/spawn` o `/hub` (`/lobby`) y retorno automático al caer al vacío.

### Protección del mundo
- Protección configurable contra rotura/colocación de bloques, daño, hambre, soltar/recoger ítems, cambios de clima y ciclo día/noche (hora fija).
- Modo construcción (`/build`) por jugador y permisos de bypass individuales.

### Navegación, Hotbar y Gadgets
- Hotbar completamente configurable en `hotbar.yml` con protección contra mover/soltar/intercambiar ítems fuera del modo construcción.
- Menús de **Selector de Modalidades** y **Selector de Lobbies** conectados a proxies compatibles con el canal `BungeeCord` (incluyendo conteo de jugadores de la red).
- **Visibilidad de jugadores** con 3 estados: *Todos*, *Solo Staff* y *Nadie* (desde la hotbar o el menú de perfil).
- **Gadgets del Hub:**
  - **Perla Viajera (`HUB_PEARL`):** lanza una ender pearl y te transporta montado en ella por el aire con cooldown configurable.
  - **Gancho (`GADGET:GRAPPLE`):** caña de pescar que te impulsa hacia el punto de enganche.
  - **Velocidad (`GADGET:SPEED`):** alterna efectos de Velocidad II y Salto I.
  - **Elytra (`GADGET:ELYTRA`):** equipa una elytra y te impulsa hacia el aire.
- **Doble salto** y **Launchpads** (placas de lanzamiento) con velocidades, bloques, cooldown y sonidos configurables.

### Scoreboard y Tablist animados
- Scoreboard lateral con título y líneas animadas por frames e intervalos configurables.
- Tablist con cabecera y pie de página animados, formato de nombre por jugador y soporte para excluir mundos.

### Cosméticos
Accesibles desde `/cosmetics` (o el menú de perfil) con persistencia por jugador:
- **9 Partículas:** Fuego, Corazones, Notas Musicales, Portal, Estrellas, Esmeralda, Nubes, Fuego de Almas y Pétalos de Cerezo.
- **9 Sombreros:** Casco Espacial, TNT, Sandía, Calabaza, Piedra Luminosa, Linterna del Mar, Faro Solar, Bloque de Slime y Bloque de Diamante.
- **9 Mascotas:** Lobo, Gato, Zorro, Allay, Loro, Abeja, Ajolote, Panda y Sniffer — siguen al jugador, se pueden **renombrar** (`/pet name <nombre>`) y **montar** (`/pet ride`).
- **6 Trajes:** armaduras de cuero teñidas (Solar, Carmesí, Oceánico, Esmeralda, Galaxia y Fantasma).

### Parkour con Top 10
- Recorrido configurable en el juego con inicio, múltiples checkpoints y meta (`/solarhub parkour`).
- Cronómetro en tiempo real, reinicio rápido, persistencia de récords en `data/parkour.yml` y ranking **Top 10** (`/solarhub parkour top`) + placeholders para hologramas/scoreboards.

### Sistema de Colas
- Cola de espera hacia modalidades (`/queue <servidor>`, `/leavequeue`) con intervalo de procesamiento configurable y conexión automática vía proxy.

### NPCs y Hologramas
- **NPCs** (requiere `FancyNpcs`): creación y eliminación desde `/solarhub npc`, con acciones ejecutables al interactuar (abrir menús, conectar a servidores, ejecutar comandos) persistidas en `data/npcs.yml`.
- **Hologramas** (requiere `DecentHolograms`): creación multilínea separada por `|` y eliminación desde `/solarhub hologram`.

### Moderación, Chat y Enlaces Sociales
- **Moderación:** silenciar chat (`/solarhub mutechat`), limpiar chat (`/solarhub clearchat`), modo mantenimiento con expulsión automática (`/solarhub maintenance [on|off]`) y bloqueador de comandos/anti-tab configurable (`/pl`, `/plugins`, `/ver`, etc.).
- **Chat y Anuncios:** formato de chat con placeholders, cooldown por jugador y anuncios automáticos periódicos.
- **Redes sociales:** comandos `/discord`, `/website` y `/store` con texto interactivo, hover y apertura directa de URL.

### Perfil y Multi-idioma
- Menú de perfil (`/profile`) con cabeza del jugador para alternar visibilidad, doble salto, vuelo, abrir cosméticos y cambiar el **idioma personal** entre los 4 idiomas incluidos: **Español (`es`)**, **Inglés (`en`)**, **Francés (`fr`)** y **Portugués (`pt`)**.

---

## 📦 Instalación y compilación

### Compilar desde el código fuente
Requiere **Java 25+** y **Apache Maven**:

```bash
mvn clean package
```

El archivo compilado se generará en `target/SolarHub-1.0.0.jar`.

### Instalar en el servidor
1. Copia `SolarHub-1.0.0.jar` dentro de la carpeta `plugins/` de tu servidor **Paper 26.3+**.
2. *(Opcional / Recomendado)* Instala `PlaceholderAPI`, `LuckPerms`, `DecentHolograms` y/o `FancyNpcs`.
3. Inicia el servidor para generar los archivos de configuración en `plugins/SolarHub/`.
4. Edita la configuración a tu gusto y ejecuta `/solarhub reload`.

> **Nota sobre Proxy:** para usar el selector de servidores/lobbies, colas y conteo global (`%network_online%`), ejecuta el servidor detrás de un proxy compatible con el canal `BungeeCord` (como Velocity o BungeeCord) con nombres de servidor coincidentes.

---

## 💻 Comandos

### Comandos de administración

| Comando | Alias | Permiso | Descripción |
| --- | --- | --- | --- |
| `/solarhub reload` | `/sh`, `/hubcore` | `solarhub.command.reload` | Recarga configuraciones, mensajes y módulos. |
| `/solarhub npc spawn <id> <acción> [nombre]` | — | `solarhub.command.use` | Crea un NPC interactivo en tu ubicación *(requiere FancyNpcs)*. |
| `/solarhub npc remove <id>` | — | `solarhub.command.use` | Elimina un NPC por ID. |
| `/solarhub hologram create <id> <linea1\|linea2>` | — | `solarhub.command.use` | Crea un holograma multilínea *(requiere DecentHolograms)*. |
| `/solarhub hologram remove <id>` | — | `solarhub.command.use` | Elimina un holograma por ID. |
| `/solarhub parkour <setstart\|setcheckpoint\|setend\|reset>` | — | `solarhub.command.use` | Configura o reinicia el recorrido de parkour. |
| `/solarhub mutechat` | — | `solarhub.command.moderation` | Silencia o reactiva el chat del Hub. |
| `/solarhub clearchat` | — | `solarhub.command.moderation` | Limpia el chat de los jugadores sin bypass. |
| `/solarhub maintenance [on\|off]` | — | `solarhub.command.moderation` | Activa o desactiva el modo mantenimiento. |
| `/setspawn` | — | `solarhub.command.setspawn` | Establece el punto de spawn en tu ubicación actual. |
| `/build [jugador]` | `/buildmode` | `solarhub.command.build` / `.others` | Alterna el modo construcción propio o de otro jugador. |
| `/fly [jugador]` | — | `solarhub.command.fly` / `.others` | Alterna el vuelo propio o de otro jugador. |

### Comandos de usuario

| Comando | Alias | Permiso | Descripción |
| --- | --- | --- | --- |
| `/spawn` | — | `solarhub.command.spawn` | Teletransporta al spawn del Hub. |
| `/hub` | `/lobby` | `solarhub.command.hub` | Teletransporta al Hub. |
| `/profile` | `/perfil`, `/settings` | — | Abre el menú de perfil, preferencias e idioma. |
| `/cosmetics` | `/cosmeticos` | — | Abre el menú principal de cosméticos. |
| `/pet` | `/mascota` | — | Abre el menú de mascotas. |
| `/pet name <nombre>` | — | `solarhub.cosmetics.pets.rename` | Renombra tu mascota activa (máx. 32 caracteres). |
| `/pet ride` | — | `solarhub.cosmetics.pets.ride` | Monta tu mascota activa. |
| `/queue <servidor>` | — | — | Entra a la cola de una modalidad. |
| `/leavequeue` | `/salircola` | — | Sale de la cola actual. |
| `/solarhub parkour top` | — | — | Muestra el Top 10 de tiempos de parkour. |
| `/discord` | `/dc` | `solarhub.command.social` | Muestra el enlace de Discord. |
| `/website` | `/web`, `/foro` | `solarhub.command.social` | Muestra el enlace del sitio web. |
| `/store` | `/tienda`, `/shop` | `solarhub.command.social` | Muestra el enlace de la tienda. |

---

## 🔐 Permisos

Los nodos de permisos pueden personalizarse en la sección `permissions` de `config.yml`. Los valores por defecto están definidos en `plugin.yml`:

| Grupo / Permiso | Descripción |
| --- | --- |
| `solarhub.*` | Acceso total al plugin (incluye `admin.*`, `mod.*`, `cosmetics.*` y funciones de usuario). |
| `solarhub.admin.*` | Administración completa, comandos de staff y todos los bypasses de protección. |
| `solarhub.mod.*` | Moderación: `/solarhub`, `/fly`, `bypass.chat`, `visibility.staff` y `join.silent`. |
| `solarhub.command.use` / `reload` / `setspawn` | Uso de `/solarhub`, recarga y establecer spawn. |
| `solarhub.command.spawn` / `hub` / `social` | Comandos `/spawn`, `/hub` y enlaces sociales. |
| `solarhub.command.build` / `build.others` | Modo construcción propio o sobre otros jugadores. |
| `solarhub.command.fly` / `fly.others` | Vuelo propio o sobre otros jugadores. |
| `solarhub.command.moderation` | Uso de `mutechat`, `clearchat` y `maintenance`. |
| `solarhub.bypass.build` / `chat` / `drop` / `pickup` / `damage` | Bypasses de protección del mundo y cooldown de chat. |
| `solarhub.bypass.maintenance` | Permite entrar al servidor en modo mantenimiento. |
| `solarhub.bypass.commands` | Omite el bloqueador de comandos y anti-tab. |
| `solarhub.visibility.staff` | Identifica al jugador como Staff en el filtro de visibilidad. |
| `solarhub.join.silent` / `join.firework` | Entrada silenciosa / fuegos artificiales al entrar. |
| `solarhub.doublejump.use` / `launchpad.use` / `pearl.use` | Uso del doble salto, placas de lanzamiento y perla viajera. |
| `solarhub.gadget.grapple` / `speed` / `elytra` | Uso de los gadgets de gancho, velocidad y elytra. |
| `solarhub.scoreboard.view` / `tablist.view` | Visualización de scoreboard y tablist. |
| `solarhub.cosmetics.*` | Acceso a todos los cosméticos (`particles.*`, `hats.*`, `pets.*`, `suits.*`, `pets.ride`, `pets.rename`). |

---

## ⚙️ Configuración

Todos los archivos se generan automáticamente en `plugins/SolarHub/`:

| Archivo | Propósito |
| --- | --- |
| `config.yml` | Marca, idioma por defecto, almacenamiento (`YAML`/`SQLITE`/`MYSQL`), activación de módulos, ajustes de entrada, moderación, spawn, protección, doble salto, launchpads, perla viajera, chat, anuncios, colas, redes sociales y permisos. |
| `hotbar.yml` | Ítems, slots, materiales, lore, estados de visibilidad y acciones de la hotbar. |
| `menus.yml` | Configuración de `server-selector`, `lobby-selector` y menús personalizados de servidores. |
| `scoreboard.yml` | Scoreboard animado, tablist animado, formato de jugadores y mundos excluidos. |
| `messages.yml` | Mensajes de respaldo general. |
| `lang/messages_es.yml`, `messages_en.yml`, `messages_fr.yml`, `messages_pt.yml` | Traducciones completas y textos de los menús en español, inglés, francés y portugués. |
| `data/parkour.yml` | Ubicaciones del recorrido de parkour y récords guardados. |
| `data/npcs.yml` | Acciones persistidas de los NPCs creados con SolarHub. |
| `data/players/` o `data/solarhub.db` | Datos persistentes de jugadores (según el motor de almacenamiento elegido). |

---

## 🧭 Acciones de Hotbar y Menús

En `hotbar.yml` (y acciones de NPCs) puedes asignar:

- `MENU:<id>` — Abre un menú integrado (`server-selector`, `lobby-selector`, `profile` / `settings`, `cosmetics`, `particles`, `hats`, `pets`, `suits`) o cualquier menú personalizado definido en `menus.yml`.
- `VISIBILITY_TOGGLE` — Alterna la visibilidad entre *Todos*, *Solo Staff* y *Nadie*.
- `HUB_PEARL` — Lanza la Perla Viajera del Hub.
- `GADGET:GRAPPLE` — Activa el gancho (requiere material `FISHING_ROD`).
- `GADGET:SPEED` — Alterna el potenciador de velocidad.
- `GADGET:ELYTRA` — Equipa/guarda la elytra con impulso inicial.
- `SERVER:<nombre>` — Conecta al jugador a un servidor del proxy.
- `COMMAND:<comando>` — Ejecuta un comando como el jugador.

---

## 🏷️ Placeholders y formato de texto

### Formato de color
Todos los textos admiten:
- Códigos legacy `&` (`&a`, `&l`, etc.).
- Colores hexadecimales `&#RRGGBB`.
- Etiquetas **MiniMessage** (`<gradient:#FCB75C:#FFFFFF>SolarHub</gradient>`, `<#RRGGBB>`, etc.).

### Placeholders internos
- **Generales:** `%brand%`, `%online%`, `%network_online%`, `%max_players%`
- **Por jugador:** `%player%`, `%displayname%`, `%ping%`, `%world%`
- **LuckPerms** *(si está instalado)*: `%lp_prefix%`, `%lp_suffix%`, `%lp_group%`
- **Menús de servidor:** `%server_online%`
- **Chat:** `%message%`

### Expansión de PlaceholderAPI (`%solarhub_*%`)
Cuando `PlaceholderAPI` está instalado, SolarHub registra automáticamente los siguientes placeholders:

| Placeholder | Descripción |
| --- | --- |
| `%solarhub_online%` | Jugadores conectados en este lobby. |
| `%solarhub_network_online%` | Jugadores conectados en toda la red (vía proxy). |
| `%solarhub_language%` | Idioma activo del jugador (`ES`, `EN`, `FR`, `PT`). |
| `%solarhub_visibility%` | Modo de visibilidad actual (`ALL`, `STAFF`, `NONE`). |
| `%solarhub_flying%` | Si el jugador tiene el vuelo activo (`true`/`false`). |
| `%solarhub_doublejump%` | Si el jugador tiene el doble salto activo (`true`/`false`). |
| `%solarhub_queue_server%` | Servidor en cuya cola está el jugador (o `Ninguna`). |
| `%solarhub_queue_pos%` | Posición actual en la cola (o `-`). |
| `%solarhub_parkour_best%` | Mejor tiempo personal en el parkour. |
| `%solarhub_parkour_in_course%` | Si el jugador está actualmente en un recorrido de parkour. |
| `%solarhub_parkour_top_<1-10>_name%` | Nombre del jugador en el puesto `<1-10>` del parkour. |
| `%solarhub_parkour_top_<1-10>_time%` | Tiempo del puesto `<1-10>` del parkour. |
| `%solarhub_cosmetic_particle%` | Partícula equipada (o `none`). |
| `%solarhub_cosmetic_hat%` | Sombrero equipado (o `none`). |
| `%solarhub_cosmetic_pet%` | Mascota equipada (o `none`). |
| `%solarhub_cosmetic_suit%` | Traje equipado (o `none`). |

---

## 💾 Almacenamiento persistente

Configura `storage.type` en `config.yml`:
- `YAML` *(por defecto)*: guarda los datos en `plugins/SolarHub/data/players/`.
- `SQLITE`: base de datos local en `plugins/SolarHub/data/solarhub.db`.
- `MYSQL`: base de datos remota configurable en `storage.mysql` (con respaldo automático a `YAML` si falla la conexión).

Se persisten por jugador: idioma, modo de visibilidad, estado de vuelo, estado de doble salto, cosméticos activos (partícula, sombrero, mascota, traje) y nombre personalizado de mascota.

---

## 🏗️ Arquitectura del proyecto

```text
src/main/
├── java/dev/eychro/solarHub/
│   ├── SolarHub.java              # Punto de entrada del plugin
│   ├── core/                      # HubManager, interfaz Module y ModuleManager
│   ├── config/                    # ConfigManager, MessagesManager, MenusConfig, ScoreboardConfig
│   ├── model/                     # HubPlayer, ServerEntry, SpawnPoint
│   ├── service/                   # StorageService, YamlStorageService, SqlStorageService, PlayerDataService, ProxyService
│   ├── hook/                      # HookManager, PlaceholderAPIHook, SolarHubExpansion, LuckPermsHook, DecentHologramsHook, FancyNpcsHook
│   ├── module/
│   │   ├── announcement/          # Anuncios automáticos
│   │   ├── cosmetics/             # Partículas, sombreros, mascotas y trajes
│   │   ├── hologram/              # Gestión de hologramas (DecentHolograms)
│   │   ├── hotbar/                # Ítems y estados de la hotbar
│   │   ├── moderation/            # MuteChat, ClearChat, Mantenimiento y bloqueador de comandos
│   │   ├── npc/                   # Gestión de NPCs (FancyNpcs)
│   │   ├── parkour/               # Recorrido, checkpoints y Top 10 de parkour
│   │   ├── queue/                 # Sistema de colas hacia servidores
│   │   ├── scoreboard/            # Scoreboard animado
│   │   ├── spawn/                 # Gestión del punto de spawn
│   │   ├── tablist/               # Tablist animado
│   │   └── visibility/            # Visibilidad de jugadores (ALL / STAFF / NONE)
│   ├── gui/                       # Framework de menús y menús integrados (Server, Lobby, Settings, Cosmetics, Particles, Hats, Pets, Suits)
│   ├── command/                   # CommandManager, BaseCommand, comandos admin/ y user/
│   ├── listener/                  # ListenerManager y 10 listeners de eventos
│   └── util/                      # TextUtil, ItemBuilder, LocationUtil, Permissions, SoundUtil, TaskUtil
└── resources/
    ├── plugin.yml
    ├── config.yml
    ├── hotbar.yml
    ├── menus.yml
    ├── scoreboard.yml
    ├── messages.yml
    └── lang/                      # messages_es.yml, messages_en.yml, messages_fr.yml, messages_pt.yml
```
