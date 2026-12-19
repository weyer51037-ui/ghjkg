# Solus Tier List (Fabric, Minecraft 26.2, JDK 25, client-side)

## Build
    gradle wrapper --gradle-version latest     # once, needs Gradle installed (or copy a wrapper from any Fabric template)
    ./gradlew build                          # Windows: gradlew.bat build
Jar: build/libs/solustierlist-1.0.0.jar

## Install
Needs Minecraft 26.2, JDK 25, Fabric Loader 0.19.3+, Fabric API 0.156.0+26.2 (or newer 26.2 build).
Drop the jar and Fabric API into .minecraft/mods.

## Edit roles by hand
File: .minecraft/config/solustierlist/roles.json  (then /role reload in game)
[
  { "username": "venzilmc", "roleName": "Owner", "color": "#FF3B3B",
    "color2": "#FFB000", "icon": "\u265B", "bold": true, "animated": true,
    "permissions": ["admin", "edit_roles", "open_panel"] }
]

## Use
K (rebindable) or /role panel  -> admin panel (needs open_panel)
/role reload                   -> reload roles.json
Save/Add/Remove need edit_roles (or admin).

## Tier looks
Optional fields per entry: color2 (gradient end), icon (symbol before the name),
bold (true/false), animated (true/false, rippling gradient; needs color2).
In the panel, the Preset button cycles ready-made looks (Owner, Admin, Mod, Helper, VIP, Member).

## Build with GitHub Actions
Create .github/workflows/build.yml in your repo on github.com (see build.yml next to this zip), then
the jar is built on every push. Download it from the run's Artifacts.

## Tiers (new)
Each entry can have "region" and "tiers": {"crystal":"HT1","sword":"LT2","uhc":"HT3","spearmace":"LT4"}.
Codes run LT5 (lowest) ... HT1 (highest). roleName is now optional (empty = no staff role).
Nametag shows the highest tier: "ender-crystal-glyph HT1 | name". In the panel, click a gamemode button to cycle its tier.

## Website sync (read-only)
On start (and every 5 minutes) the mod downloads https://www.vantaclient.cfd/api/roles.json and shows it.
It never uploads anything and contains no token. Settings: config/solustierlist/settings.json
(remoteEnabled, remoteUrl, intervalMinutes). /role reload forces a refresh. Offline copy: remote-cache.json.
Tiers are changed in Discord with /tier set; when sync is on the in-game panel is view-only.
