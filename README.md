# Minecraft Forge Mods (1.20.1 & 1.20.2)

Коллекция PvP-модов персонажей для **Minecraft Forge** с готовыми `.jar`-файлами, обязательными зависимостями и исходным кодом.

> **Актуальная ветка разработки — `Minecraft 1.20.1 (Forge 47.3.0)`** (включая **Канэки Кэна**, обновлённый **Кодекс**, полную интеграцию с **Epic Fight 20.15.2** + **GeckoLib 4.8.6** и финальный PvP-ребаланс). Сборки под `1.20.2` сохранены как архивные.

## Структура репозитория

- [`1.20.1/`](./1.20.1) — актуальные скомпилированные моды (`.jar`) для **Minecraft 1.20.1** (Forge 47.3.0)
- [`Обязательно/`](./Обязательно) — **обязательные моды-зависимости** для `1.20.1` (**GeckoLib 4.8.6** + **Epic Fight 20.15.2**)
- [`1.20.2/`](./1.20.2) — архивные `.jar` для **Minecraft 1.20.2** (Forge 48.1.0)
- [`source/`](./source) — исходный код всех модов:
  - [`source/1.20.1/`](./source/1.20.1)
  - [`source/1.20.2/`](./source/1.20.2)
- [`Персонажи_и_способности_1.20.1.txt`](./Персонажи_и_способности_1.20.1.txt) — подробный справочник всех 8 персонажей `1.20.1` (классовая сетка брони, урон, КД, формулы и клавиши)

## Список модов

| Mod ID | Название | Версия `1.20.1` | Minecraft 1.20.1 | Minecraft 1.20.2 (архив) |
| --- | --- | --- | --- | --- |
| `arlecchino` | Arlecchino - Crimson Moon's Semblance | `1.0.6` | [jar](./1.20.1/arlecchino-1.0.6.jar) / [src](./source/1.20.1/arlecchino-forge-1.20.1) | [jar](./1.20.2/arlecchino-1.0.2.jar) / [src](./source/1.20.2/arlecchino-forge-1.20.2) |
| `doomslayer` | Doom Slayer - Crucible | `1.0.7` | [jar](./1.20.1/doomslayer-1.0.7.jar) / [src](./source/1.20.1/doomslayer-forge-1.20.1) | [jar](./1.20.2/doomslayer-1.0.3.jar) / [src](./source/1.20.2/doomslayer-forge-1.20.2) |
| `juggernaut` | Juggernaut - Blade of the Isle | `1.0.7` | [jar](./1.20.1/juggernaut-1.0.7.jar) / [src](./source/1.20.1/juggernaut-forge-1.20.1) | [jar](./1.20.2/juggernaut-1.0.3.jar) / [src](./source/1.20.2/juggernaut-forge-1.20.2) |
| `kaneki` | Kaneki Ken - Rinkaku Kagune | `1.2.7` | [jar](./1.20.1/kaneki-1.2.7.jar) / [src](./source/1.20.1/kaneki-forge-1.20.1) | — |
| `miyabi` | Hoshimi Miyabi - Frostburn Void Hunter | `1.0.8` | [jar](./1.20.1/miyabi-1.0.8.jar) / [src](./source/1.20.1/miyabi-forge-1.20.1) | [jar](./1.20.2/miyabi-1.0.4.jar) / [src](./source/1.20.2/miyabi-forge-1.20.2) |
| `raidenshogun` | Raiden Shogun - Musou Isshin | `1.0.7` | [jar](./1.20.1/raidenshogun-1.0.7.jar) / [src](./source/1.20.1/raiden-shogun-forge-1.20.1) | [jar](./1.20.2/raidenshogun-1.0.2.jar) / [src](./source/1.20.2/raiden-shogun-forge-1.20.2) |
| `remielle` | Remielle Dan - Moonlight Whispers | `1.0.8` | [jar](./1.20.1/remielle-1.0.8.jar) / [src](./source/1.20.1/remielle-forge-1.20.1) | [jar](./1.20.2/remielle-1.0.2.jar) / [src](./source/1.20.2/remielle-forge-1.20.2) |
| `ronova` | Ronova - Ruler of Death | `1.4.8` | [jar](./1.20.1/ronova-1.4.8.jar) / [src](./source/1.20.1/ronova-forge-1.20.1) | [jar](./1.20.2/ronova-1.4.2.jar) / [src](./source/1.20.2/ronova-forge-1.20.2) |
| `charactercodex` | Character Codex — Кодекс Персонажей | `1.1.3` | [jar](./1.20.1/charactercodex-1.1.3.jar) / [src](./source/1.20.1/charactercodex-forge-1.20.1) | [jar](./1.20.2/charactercodex-1.0.0.jar) / [src](./source/1.20.2/charactercodex-forge-1.20.2) |
| `zombiesiege` | Smart Zombie Siege | `1.0.0` | [jar](./1.20.1/zombiesiege-1.0.0.jar) / [src](./source/1.20.1/zombiesiege-forge-1.20.1) | [jar](./1.20.2/zombiesiege-1.0.0.jar) / [src](./source/1.20.2/zombiesiege-forge-1.20.2) |

## Сборка из исходников

Для сборки любого мода требуется **JDK 17**:

```powershell
cd source/1.20.1/kaneki-forge-1.20.1
.\gradlew.bat build
```

Готовый файл появится в `build/libs/`.
