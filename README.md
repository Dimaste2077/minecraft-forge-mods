# Minecraft Forge Mods (1.20.1 & 1.20.2)

Коллекция модов для **Minecraft Forge** (`1.20.1` и `1.20.2`) с готовыми `.jar`-файлами и исходным кодом.

## Структура репозитория

- [`1.20.1/`](./1.20.1) — готовые скомпилированные моды (`.jar`) для **Minecraft 1.20.1** (Forge 47.3.0)
- [`1.20.2/`](./1.20.2) — готовые скомпилированные моды (`.jar`) для **Minecraft 1.20.2** (Forge 48.1.0)
- [`Необязательно/`](./Необязательно) — опциональный мод **Epic Fight** (`epic-fight-20.15.2-mc1.20.1-forge.jar` для `1.20.1`), включающий 3D-анимации и уникальные стили боя для всех персонажей (моды работают и без него)
- [`source/`](./source) — исходный код всех модов, разделённый по версиям:
  - [`source/1.20.1/`](./source/1.20.1)
  - [`source/1.20.2/`](./source/1.20.2)

## Список модов

| Mod ID | Название | Версия мода | Minecraft 1.20.1 | Minecraft 1.20.2 |
| --- | --- | --- | --- | --- |
| `arlecchino` | Arlecchino - Crimson Moon's Semblance | `1.0.2` | [jar](./1.20.1/arlecchino-1.0.2.jar) / [src](./source/1.20.1/arlecchino-forge-1.20.1) | [jar](./1.20.2/arlecchino-1.0.2.jar) / [src](./source/1.20.2/arlecchino-forge-1.20.2) |
| `charactercodex` | Character Codex — Книга Персонажей | `1.0.0` | [jar](./1.20.1/charactercodex-1.0.0.jar) / [src](./source/1.20.1/charactercodex-forge-1.20.1) | [jar](./1.20.2/charactercodex-1.0.0.jar) / [src](./source/1.20.2/charactercodex-forge-1.20.2) |
| `doomslayer` | Doom Slayer - Crucible | `1.0.3` | [jar](./1.20.1/doomslayer-1.0.3.jar) / [src](./source/1.20.1/doomslayer-forge-1.20.1) | [jar](./1.20.2/doomslayer-1.0.3.jar) / [src](./source/1.20.2/doomslayer-forge-1.20.2) |
| `juggernaut` | Juggernaut - Blade of the Isle | `1.0.3` | [jar](./1.20.1/juggernaut-1.0.3.jar) / [src](./source/1.20.1/juggernaut-forge-1.20.1) | [jar](./1.20.2/juggernaut-1.0.3.jar) / [src](./source/1.20.2/juggernaut-forge-1.20.2) |
| `miyabi` | Hoshimi Miyabi - Frostburn Void Hunter | `1.0.4` | [jar](./1.20.1/miyabi-1.0.4.jar) / [src](./source/1.20.1/miyabi-forge-1.20.1) | [jar](./1.20.2/miyabi-1.0.4.jar) / [src](./source/1.20.2/miyabi-forge-1.20.2) |
| `raidenshogun` | Raiden Shogun - Musou Isshin | `1.0.2` | [jar](./1.20.1/raidenshogun-1.0.2.jar) / [src](./source/1.20.1/raiden-shogun-forge-1.20.1) | [jar](./1.20.2/raidenshogun-1.0.2.jar) / [src](./source/1.20.2/raiden-shogun-forge-1.20.2) |
| `remielle` | Remielle Dan - Moonlight Whispers | `1.0.2` | [jar](./1.20.1/remielle-1.0.2.jar) / [src](./source/1.20.1/remielle-forge-1.20.1) | [jar](./1.20.2/remielle-1.0.2.jar) / [src](./source/1.20.2/remielle-forge-1.20.2) |
| `ronova` | Ronova - Ruler of Death | `1.4.2` | [jar](./1.20.1/ronova-1.4.2.jar) / [src](./source/1.20.1/ronova-forge-1.20.1) | [jar](./1.20.2/ronova-1.4.2.jar) / [src](./source/1.20.2/ronova-forge-1.20.2) |
| `zombiesiege` | Smart Zombie Siege | `1.0.0` | [jar](./1.20.1/zombiesiege-1.0.0.jar) / [src](./source/1.20.1/zombiesiege-forge-1.20.1) | [jar](./1.20.2/zombiesiege-1.0.0.jar) / [src](./source/1.20.2/zombiesiege-forge-1.20.2) |

## Сборка из исходников

Для сборки любого мода требуется **JDK 17**:

```powershell
cd source/1.20.2/arlecchino-forge-1.20.2
.\gradlew.bat build
```

Готовый файл появится в `build/libs/`.
