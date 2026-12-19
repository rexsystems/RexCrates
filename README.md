<p align="center">
  <img src=".github/icon.png" alt="RexCrates logo" width="128">
</p>

# RexCrates

Crates for Paper, Purpur, and Folia. Turn any block into a crate, open it with a physical or virtual key, and watch the reward spin into place.

<p>
  <img src="https://img.shields.io/badge/Minecraft-1.21%2B-62B47A?style=for-the-badge" alt="Minecraft 1.21+">
  <img src="https://img.shields.io/badge/Java-21-blue?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21">
</p>

## Features

- Any block becomes a crate with `/rexcrates set <crate>`
- Physical keys (tagged items, renaming keeps them working) and virtual keys stored per player
- Weighted rewards that give items, run console commands, or both
- Spinning roll menu that slows down onto the reward, with a color-changing border and sounds
- `instant` animation per crate, and sneak + right-click to skip the roll
- Preview menu with the chance of every reward, paged when a crate has more than 54
- Optional text display hologram and circling particles above each crate
- Broadcasts and fireworks for rare rewards
- Push back, preview, or a message when a player has no key
- Crates can't be broken, blown up, or moved by pistons
- MiniMessage, legacy `&` codes, `&#RRGGBB`, and `#RRGGBB`
- PlaceholderAPI for keys and open counts
- Folia: every block, player, and entity task runs on the region that owns it

## Requirements

- Java 21
- Paper, Purpur, or Folia 1.21+
- PlaceholderAPI is optional

## Install

1. Put the jar in `plugins/`
2. Restart
3. Edit `plugins/RexCrates/config.yml` and `plugins/RexCrates/crates.yml`
4. Look at a block and run `/rexcrates set vote`
5. Run `/rexcrates give <player> vote 1`

`config.yml` picks up new keys on reload. `crates.yml` is created when it is missing and is not overwritten after that.

## Commands

| Command | Permission |
|---|---|
| `/rexcrates help` | `rexcrates.use` |
| `/rexcrates list` | `rexcrates.use` |
| `/rexcrates keys` | `rexcrates.use` |
| `/rexcrates keys <player>` | `rexcrates.keys.others` |
| `/rexcrates preview <crate>` | `rexcrates.preview` |
| `/rexcrates give <player\|all> <crate> [amount] [physical\|virtual]` | `rexcrates.give` |
| `/rexcrates take <player> <crate> <amount>` | `rexcrates.take` |
| `/rexcrates open <crate> [player]` | `rexcrates.forceopen` |
| `/rexcrates set <crate>` | `rexcrates.set` |
| `/rexcrates remove` | `rexcrates.set` |
| `/rexcrates reload` | `rexcrates.reload` |

Opening a placed crate needs `rexcrates.open` (default: everyone). `rexcrates.admin` grants everything.

Aliases: `/crates`, `/crate`, `/rcrates`

## Placeholders

| Placeholder | Value |
|---|---|
| `%rexcrates_keys_<crate>%` | Virtual keys for that crate |
| `%rexcrates_keys_total%` | All virtual keys |
| `%rexcrates_opened_<crate>%` | Times that crate was opened |
| `%rexcrates_opened_total%` | Crates opened in total |

## Files

```
plugins/RexCrates/
  config.yml      settings, menu look, messages
  crates.yml      crates, keys, rewards, animation, hologram, particles
  locations.yml   placed crates (written by /rexcrates set and remove)
  players.yml     virtual keys and open counts
```

## License

Licensed under the [GNU Affero General Public License v3.0](LICENSE).
