package com.charactercodex.mod;

import java.util.List;

public final class CodexData {
    public record AbilityEntry(
            String nameRu,
            String nameEn,
            String keyId,
            String fallbackKeyRu,
            String fallbackKeyEn,
            String cooldownRu,
            String cooldownEn,
            String descRu,
            String descEn
    ) {}

    public record CharacterEntry(
            String modId,
            String shortNameRu,
            String shortNameEn,
            String titleRu,
            String titleEn,
            String roleRu,
            String roleEn,
            int accentColor,
            boolean slimBossModel,
            String bossEntityId,
            String fallbackTexture,
            String helmetId,
            String chestplateId,
            String leggingsId,
            String bootsId,
            String mainWeaponId,
            String offhandWeaponId,
            String armorTitleRu,
            String armorTitleEn,
            List<String> armorLinesRu,
            List<String> armorLinesEn,
            String weaponTitleRu,
            String weaponTitleEn,
            List<String> weaponLinesRu,
            List<String> weaponLinesEn,
            String passiveNameRu,
            String passiveNameEn,
            String passiveCooldownRu,
            String passiveCooldownEn,
            String passiveDescRu,
            String passiveDescEn,
            List<AbilityEntry> abilities
    ) {}

    public static final List<CharacterEntry> CHARACTERS = List.of(
            // 1. ARLECCHINO
            new CharacterEntry(
                    "arlecchino",
                    "Арлекино", "Arlecchino",
                    "Арлекино — Слуга Алой луны", "Arlecchino — The Knave",
                    "Дуэлянт с косой • Скейлинг риска и Отсрочка Долга", "Scythe Duelist • Risk Scaling & Debt Deferral",
                    0xFFE63946, false,
                    "arlecchino:arlecchino_boss", "charactercodex:textures/entity/arlecchino_boss.png",
                    "arlecchino:arlecchino_helmet", "arlecchino:arlecchino_chestplate",
                    "arlecchino:arlecchino_leggings", "arlecchino:arlecchino_boots",
                    "arlecchino:crimson_moon_scythe", null,
                    "Комплект Алой луны (Класс: Дуэлянт • 22 брони)", "Crimson Moon Set (Duelist • 22 Armor)",
                    List.of(
                            "Части: Диадема Алой луны, Камзол Дома Очага, Поножи и Сапоги Алой луны.",
                            "Защита: 4 + 8 + 6 + 4 = 22 | Твёрдость: 3.0 | Сопр. отбрасыванию: 0.2 за часть.",
                            "Снижение урона: -6.25% за каждую часть (-25% при полном комплекте 4/4).",
                            "Сопротивление огню и лаве (-75% урона) при удержании Косы Алой луны.",
                            "Ремонт: Пепел Алой луны в наковальне. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Crimson Moon Diadem, House of the Hearth Coat, Leggings & Boots.",
                            "Defense: 4 + 8 + 6 + 4 = 22 | Toughness: 3.0 | Knockback Resist: 0.2 per piece.",
                            "Damage Reduction: -6.25% per equipped piece (-25% at full 4/4 set).",
                            "75% Fire & Lava resistance while holding Crimson Moon's Semblance.",
                            "Repair: Crimson Moon Ash on anvil. Enchanting: Mending book only."
                    ),
                    "Очертания алой луны (Коса Арлекино)", "Crimson Moon's Semblance (Scythe)",
                    List.of(
                            "Урон: 13.5 | Скорость: 1.55 | Прочность: 2500.",
                            "Epic Fight стиль: Двуручная коса (Spear/Scythe) с алым шлейфом (одноручный хват со щитом).",
                            "Удар по цели с меткой Долга жизни: +3.5 магического урона, Иссушение II (3с) и +1.0 щита Поглощения (до 4.0).",
                            "В стойке Маски Красной смерти: вампиризм +1.2 HP (КД 0.5с) и огненный замах по области (3.5 урона в радиусе 3.6 бл.)."
                    ),
                    List.of(
                            "Damage: 13.5 | Speed: 1.55 | Durability: 2500.",
                            "Epic Fight Style: Two-handed Scythe moveset with crimson trail (1H fallback with shield).",
                            "Hitting a Blood-Debt target deals +3.5 magic damage, Wither II (3s), and +1.0 Absorption (max 4.0).",
                            "During Masque of the Red Death: +1.2 HP lifesteal (0.5s ICD) and 3.6-block fiery cleave (3.5 dmg)."
                    ),
                    "Скейлинг риска & Отсрочка Долга (4/4)", "Risk Scaling & Debt Deferral (4/4)",
                    "Отсрочка: КД 75с", "Deferral: 75s CD",
                    "• Риск: +1% к урону косой и способностями за каждые 2% недостающего HP (макс. +25% при HP <= 50%).\n• Отсрочка Долга (при смертельном ударе или HP <= 20% с 4/4): предотвращает смерть (оставляет мин. 2.0 HP), снимает станы и дебаффы, даёт щит Поглощения +6.0 HP (4с) и ударную волну в 4.5 бл. со станом 1.2с.",
                    "• Risk: +1% scythe & ability damage per 2% missing HP (max +25% at <=50% HP).\n• Debt Deferral (lethal hit or <=20% HP with 4/4): prevents death (min 2.0 HP), cleanses stuns/debuffs, grants +6.0 HP Absorption (4s) and a 4.5-block 1.2s-stun shockwave.",
                    List.of(
                            new AbilityEntry(
                                    "E — Всё прах", "E — All Is Ash",
                                    "key.arlecchino.all_is_ash", "G / ПКМ", "G / RMB",
                                    "КД: 11с", "CD: 11s",
                                    "Рывок вперёд с широким алым взмахом до 5.5 бл.: наносит 8.5 (+риск) огненного урона, поджигает (5с), накладывает Иссушение (6с) и 3 метки Долга жизни на 12с. Включает стойку «Маска Красной смерти» на 9с, лечит +2.0 HP и даёт Огнестойкость (14с).",
                                    "Forward dash with wide crimson cleave (5.5 blocks): deals 8.5 (+risk) fire dmg, burns (5s), inflicts Wither (6s), applies 3 Blood-Debt marks (12s), heals +2.0 HP, grants Fire Resistance (14s), and activates Masque of the Red Death (9s)."
                            ),
                            new AbilityEntry(
                                    "Q — Восход алой луны", "Q — Balemoon Rising",
                                    "key.arlecchino.balemoon_rising", "B / Shift+ПКМ", "B / Shift+RMB",
                                    "КД: 20с", "CD: 20s",
                                    "Раскрывает багровые крылья в радиусе 6.8 бл., нанося 10.0 (+риск) магического урона с поджогом (6с), Иссушением II (5с), Слабостью II (5с) и отбрасыванием. Можно нажать даже в стане — мгновенно снимает оглушения и дебаффы, лечит +2.0 HP, даёт Сопротивление I (3с) и Маску на 10с.",
                                    "Unleashes crimson wings across 6.8 blocks dealing 10.0 (+risk) magic dmg, burn (6s), Wither II (5s), Weakness II (5s) and knockback. Usable while stunned — cleanses all stuns/debuffs, heals +2.0 HP, grants Resistance I (3s), and 10s Masque."
                            ),
                            new AbilityEntry(
                                    "Бросок косы", "Thrown Scythe Boomerang",
                                    "key.arlecchino.throw_scythe", "H", "H",
                                    "КД: 30с", "CD: 30s",
                                    "Бросает 3D-косу вперёд: при попадании взрывается в радиусе 4.5 бл. (10.0 огненного урона, огонь 5с, Иссушение II 5с), оглушает цель на 2.0с и возвращается владельцу как бумеранг.",
                                    "Hurls the 3D scythe forward: explodes on impact across 4.5 blocks (10.0 fire dmg, burn 5s, Wither II 5s), stuns the struck enemy for 2.0s, and boomerangs back."
                            )
                    )
            ),

            // 2. DOOM SLAYER
            new CharacterEntry(
                    "doomslayer",
                    "Палач Рока", "Doom Slayer",
                    "Палач Рока — Повелитель Горнила", "Doom Slayer — Crucible",
                    "Тяжёлый штурмовик • Стойкость к станам и натиск", "Heavy Assault • Stun Resistance & Rush",
                    0xFFFF5A26, false,
                    "doomslayer:doom_boss", "charactercodex:textures/entity/doom_boss.png",
                    "doomslayer:doom_helmet", "doomslayer:doom_chestplate",
                    "doomslayer:doom_leggings", "doomslayer:doom_boots",
                    "doomslayer:crucible", null,
                    "Броня Претора (Класс: Штурмовик • 28 брони)", "Praetor Suit (Heavy Assault • 28 Armor)",
                    List.of(
                            "Части: Шлем, Нагрудник, Поножи и Сапоги Претора.",
                            "Защита: 5 + 10 + 8 + 5 = 28 | Твёрдость: 6.0 | Сопр. отбрасыванию: 0.2 за часть.",
                            "Снижение урона: -8.75% за часть (-35% при полном комплекте 4/4).",
                            "Постоянно при 4/4: Сила I, -50% длительность всех входящих станов и +50% урона по обычным враждебным мобам (кроме боссов).",
                            "Ремонт: Аргентовая частица в наковальне. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Praetor Helmet, Chestplate, Leggings & Boots.",
                            "Defense: 5 + 10 + 8 + 5 = 28 | Toughness: 6.0 | Knockback Resist: 0.2 per piece.",
                            "Damage Reduction: -8.75% per piece (-35% at full 4/4 set).",
                            "Permanent 4/4 effects: Strength I, -50% incoming stun duration, +50% damage vs non-boss hostile mobs.",
                            "Repair: Argent Core on anvil. Enchanting: Mending book only."
                    ),
                    "Клинок Горнила (Crucible)", "The Crucible Blade",
                    List.of(
                            "Урон: 13.5 | Скорость: 1.55 (-2.45F) | Прочность: 3000.",
                            "Epic Fight стиль: Двуручный меч (crucible_greatsword) с тяжёлой анимацией и багрово-огненным следом."
                    ),
                    List.of(
                            "Damage: 13.5 | Speed: 1.55 (-2.45F) | Durability: 3000.",
                            "Epic Fight Style: Two-handed Greatsword moveset with hellfire slash trail."
                    ),
                    "Адская ярость (Комбо-усиление 4/4)", "Hellish Fury (4/4 Combo)",
                    "КД: 60с", "CD: 60s",
                    "Попадание любыми 2 разными способностями (Кара / Крюк / Прорыв) открывает окно на 10с. Нажатие клавиши Ярости активирует 15с баффа: Скорость II, +50% урона с руки, огненный АоЕ-сплеш по врагам в 3.75 бл. при сильных ударах и хил +2.5 HP (раз в 1с).",
                    "Landing hits with 2 different Crucible abilities opens a 10s trigger window. Activating Hellish Fury grants 15s of Speed II, +50% melee damage, 3.75-block AoE cleave on strong hits, and +2.5 HP heal (1s ICD).",
                    List.of(
                            new AbilityEntry(
                                    "E — Кара преисподней", "E — Hellfire Slam",
                                    "key.doomslayer.hellfire_slam", "Z / ПКМ", "Z / RMB",
                                    "КД: 8.5с", "CD: 8.5s",
                                    "Мощный прыжок вверх (~4 блока) с иммунитетом к урону от падения и огненным взрывом при приземлении: наносит 14.0 урона в радиусе 4.35 бл., поджигает на 5с и оглушает врагов на 1.25с (25 тиков).",
                                    "Leaps ~4 blocks upward with fall immunity and slams down for 14.0 damage across 4.35 blocks, burning targets (5s) and stunning them for 1.25s (25 ticks)."
                            ),
                            new AbilityEntry(
                                    "H — Мясной крюк", "H — Meat Hook",
                                    "key.doomslayer.meat_hook", "H / Shift+ПКМ", "H / Shift+RMB",
                                    "КД: 8.5с", "CD: 8.5s",
                                    "Выстреливает цепью до 10 блоков. При попадании притягивает Палача к цели, ломает щит, наносит 10.0 урона, поджигает (2с) и накладывает Замедление II (1.5с) + Слабость I (2.5с) без оглушения.",
                                    "Fires a 10-block chain that pulls Doom Slayer to the struck target, disables shields, deals 10.0 damage, ignites (2s), and inflicts Slowness II (1.5s) + Weakness I (2.5s) with no stun."
                            ),
                            new AbilityEntry(
                                    "Q — Прорыв рока", "Q — Slayer Charge",
                                    "key.doomslayer.slayer_charge", "X (Зажать)", "X (Hold)",
                                    "КД: 20с", "CD: 20s",
                                    "Нельзя нажать в стане! При удержании зависает в воздухе (до 2.5с) с иммунитетом к новым станам и дебаффам. При отпускании совершает таранный полёт до 30 блоков: столкновение наносит 20.0 урона, оглушает на 2.0с (40 тиков) и лечит Палача на +6.0 HP.",
                                    "Cannot be started while stunned. Hold to hover (up to 2.5s) with immunity to new stuns/debuffs. Release to dash up to 30 blocks; collision deals 20.0 dmg, stuns for 2.0s, and heals +6.0 HP."
                            ),
                            new AbilityEntry(
                                    "Активация Адской ярости", "Activate Hellish Fury",
                                    "key.doomslayer.hellish_fury", "C", "C",
                                    "Окно: 10с | КД: 60с", "Window: 10s | CD: 60s",
                                    "Запускает 15-секундный режим берсерка после 2 попаданий разными навыками при надетом полном сете Претора.",
                                    "Unleashes the 15s berserk state once primed by 2 different ability hits while wearing full Praetor armor."
                            )
                    )
            ),

            // 3. JUGGERNAUT
            new CharacterEntry(
                    "juggernaut",
                    "Джаггернаут", "Juggernaut",
                    "Джаггернаут — Мастер Клинка", "Juggernaut — Blade of the Isle",
                    "Мобильный дуэлянт • Криты, тотем и неуязвимость", "Agile Skirmisher • Crits, Ward & Omnislash",
                    0xFFF2B438, false,
                    "juggernaut:juggernaut_boss", "charactercodex:textures/entity/juggernaut_boss.png",
                    "juggernaut:juggernaut_helmet", "juggernaut:juggernaut_chestplate",
                    "juggernaut:juggernaut_leggings", "juggernaut:juggernaut_boots",
                    "juggernaut:juggernaut_blade", null,
                    "Комплект Острова Масок (Класс: Дуэлянт • 22 брони)", "Isle of Masks Set (Duelist • 22 Armor)",
                    List.of(
                            "Части: Маска Джаггернаута, Нагрудник Острова Масок, Поножи Юрнеро, Сапоги Мастера Клинка.",
                            "Защита: 4 + 8 + 6 + 4 = 22 | Твёрдость: 3.0 | Сопр. отбрасыванию: 0.2 за часть.",
                            "Снижение урона: -6.25% за часть (-25% при полном комплекте 4/4) + постоянная Скорость I.",
                            "Ремонт: Осколок маски Острова. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Juggernaut Mask, Isle Chestplate, Yurnero Leggings & Blademaster Boots.",
                            "Defense: 4 + 8 + 6 + 4 = 22 | Toughness: 3.0 | Knockback Resist: 0.2 per piece.",
                            "Damage Reduction: -6.25% per piece (-25% at full 4/4 set) + permanent Speed I.",
                            "Repair: Essence of the Mask. Enchanting: Mending book only."
                    ),
                    "Клинок Куур-Ишиминари", "Edge of the Isle (Kuun-Ishiminari)",
                    List.of(
                            "Урон: 10.0 | Скорость: 1.8 | Прочность: 2500.",
                            "Epic Fight стиль: Двуручный мастер клинка (blade_master) с золотистым взмахом (1H при щите).",
                            "Встроенная пассивка «Танец клинка»: каждый 3-й сильный удар наносит +5.0 крит-урона и лечит +1.5 HP."
                    ),
                    List.of(
                            "Damage: 10.0 | Speed: 1.8 | Durability: 2500.",
                            "Epic Fight Style: Two-handed Blade Master moveset with golden trail (1H with shield).",
                            "Weapon Passive — Blade Dance: every 3rd strong strike crits for +5.0 dmg and heals +1.5 HP."
                    ),
                    "Стойкость Мастера (Ниже 50% HP, 4/4)", "Isle Resolve (<50% HP, 4/4)",
                    "КД: 45с", "CD: 45s",
                    "Когда здоровье падает до <=50% с полным комплектом брони: мгновенно снимает оглушения и дебаффы, даёт щит Поглощения (+4.0 HP на 5с), Регенерацию II (4с), Силу I и Скорость II (5с), отталкивает врагов в радиусе 4 бл. и оглушает их на 1.0с.",
                    "At <=50% HP with full armor: cleanses stuns and debuffs, grants +4.0 HP Absorption (5s), Regeneration II (4s), Strength I & Speed II (5s), pushes enemies within 4 blocks and stuns them for 1.0s.",
                    List.of(
                            new AbilityEntry(
                                    "Вихрь клинков (Blade Fury)", "Blade Fury",
                                    "key.juggernaut.blade_fury", "Y / ПКМ", "Y / RMB",
                                    "КД: 12с | Длит.: 4с", "CD: 12s | Dur: 4s",
                                    "Мгновенно снимает все дебаффы и оглушения, даёт иммунитет к станам, -85% входящего магического урона и Скорость I на 4с. Каждые 0.4с круговым взмахом наносит 1.6 маг. урона в радиусе 3.6 бл. (до 16.0 суммарно с обходом i-frames).",
                                    "Cleanses stuns/debuffs, grants stun immunity, 85% magic damage reduction, and Speed I for 4s while pulsing 1.6 magic dmg every 0.4s across 3.6 blocks (up to 16.0 total, bypassing i-frames)."
                            ),
                            new AbilityEntry(
                                    "Целебный тотем (Healing Ward)", "Healing Ward",
                                    "key.juggernaut.healing_ward", "K / Shift+ПКМ", "K / Shift+RMB",
                                    "КД: 22с | Длит.: 6с", "CD: 22s | Dur: 6s",
                                    "Призывает парящий тотем на 6 секунд, который лечит союзников в 5.5 бл. (+0.75 HP каждые 0.5с). Неуязвим к непрямому и АоЕ-урону — ломается с 1 удара только прямой атакой ЛКМ или прямым снарядом врага.",
                                    "Summons a hovering totem for 6s healing nearby allies (+0.75 HP per 0.5s). Immune to indirect/AoE damage — broken in 1 hit only by direct LMB melee or direct enemy projectile."
                            ),
                            new AbilityEntry(
                                    "Всеобщий разрез (Omnislash)", "Omnislash",
                                    "key.juggernaut.omnislash", "N", "N",
                                    "КД: 26с", "CD: 26s",
                                    "Находит цель до 14 бл., очищает оглушения, даёт полную неуязвимость на 1.1с и совершает 5 молниеносных прыжков-разрезов (по 4.8 урона: 60% физ. + 40% маг. = 24.0 суммарно с обходом i-frames; первый удар ломает щит).",
                                    "Locks onto an enemy within 14 blocks, cleanses stuns, becomes invulnerable for 1.1s, and performs 5 blitz slashes (4.8 dmg each: 60% phys + 40% magic = 24.0 total bypassing i-frames; first slash breaks shields)."
                            )
                    )
            ),

            // 4. KEN KANEKI
            new CharacterEntry(
                    "kaneki",
                    "Канэки Кэн", "Ken Kaneki",
                    "Канэки Кэн — Одноглазый Гуль", "Ken Kaneki — The Eyepatch Ghoul",
                    "Мобильный ассасин • Бой 3D-кагунэ пустой рукой (без оружия) и Сколопендра", "Mobile Assassin • Empty-Hand 3D Kagune & Centipede Rage",
                    0xFFD61F33, false,
                    "kaneki:kaneki_boss", "charactercodex:textures/entity/kaneki_boss.png",
                    "kaneki:kaneki_helmet", "kaneki:kaneki_chestplate",
                    "kaneki:kaneki_leggings", "kaneki:kaneki_boots",
                    null, null,
                    "Боевой комплект Канэки (Класс: Ассасин • 18 брони)", "Kaneki Combat Set (Assassin • 18 Armor)",
                    List.of(
                            "Части: Волосы и Какуган, Боевой костюм, Брюки и Обувь Канэки (полный 3D-скин при экипировке).",
                            "Защита: 3 + 7 + 5 + 3 = 18 | Твёрдость: 2.0 | Сопр. отбрасыванию: 0.2 за часть.",
                            "Epic Fight (4/4): Вес 12.0 | Stun Armor 8.5 | Скорость I (+10%) при активном Кагунэ.",
                            "Снижение урона: -5% за часть (-20% при 4/4). В Режиме Ярости: +10% входящего урона (эффективный DR -10%).",
                            "Ремонт: Концентрат RC-клеток в наковальне. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Hair & Kakugan, Black Combat Suit, Trousers & Boots (renders full Kaneki skin).",
                            "Defense: 3 + 7 + 5 + 3 = 18 | Toughness: 2.0 | Knockback Resist: 0.2 per piece.",
                            "Epic Fight (4/4): Weight 12.0 | Stun Armor 8.5 | Speed I (+10%) while Kagune is active.",
                            "Damage Reduction: -5% per piece (-20% at 4/4). In Enraged Mode: +10% incoming damage (effective DR -10%).",
                            "Repair: Concentrated RC Cell on anvil. Enchanting: Mending book only."
                    ),
                    "Кагунэ Ринкаку (Пустая рука • БЕЗ предмета оружия)", "Rinkaku Kagune (Empty-Hand Combat • No Weapon Item)",
                    List.of(
                            "Канэки не использует отдельный предмет оружия — при надетом 4/4 сете и [R] атаки выполняются ПУСТОЙ РУКОЙ (ЛКМ) чередованием 4 3D-щупалец.",
                            "Урон ЛКМ: 9.8 (85% физ. + 15% маг.) | Скорость: 1.7 | Дальность: 3.4 бл. (3.8 бл. в Ярости) | Целей: до 3.",
                            "Порча «Ничего кроме страданий»: каждый 3-й сильный удар по цели наносит +3.0 маг. урона и Замедление I (2с), КД 4с.",
                            "RC-клетки (0–100): +6 за удар ЛКМ, +12 за «Свободных нет», +15 за Цепной Захват Прыжка."
                    ),
                    List.of(
                            "Kaneki has no separate weapon item — with full 4/4 armor and [R], attacks use EMPTY-HAND LMB with alternating 4x 3D tentacles.",
                            "LMB Damage: 9.8 (85% phys + 15% magic) | Speed: 1.7 | Reach: 3.4m (3.8m Enraged) | Max Targets: 3.",
                            "Hex — Nothing But Misery: every 3rd strong hit on a target deals +3.0 magic dmg & Slowness I (2s), 4s CD.",
                            "RC Cells (0-100): +6 on LMB hit, +12 on None Are Free, +15 on Chain Kagune Grab."
                    ),
                    "Регенерация Гуля & Вечная связь (4/4)", "Ghoul Regeneration & Forever Entwined (4/4)",
                    "Инстинкт: КД 50с | Связь: 12с", "Instinct: 50s CD | Entwined: 12s",
                    "• Регенерация Гуля: вампиризм +0.8 HP при ударах Кагунэ (КД 1.2с). При HP <= 35% (КД 50с): снимает станы и замедления, лечит +3.0 HP, даёт +25 RC и отбрасывает врагов в 3.5 бл. (без урона и щита).\n• Вечная связь: попадания скиллами дают стаки (макс. 6, спадают за 12с вне боя), каждый стак ускоряет откат «Прыжка Кагунэ» на +3% (до +18%).",
                    "• Ghoul Regeneration: +0.8 HP lifesteal on Kagune hits (1.2s ICD). At <=35% HP (50s CD): cleanses stuns/slows, heals +3.0 HP, grants +25 RC and pushes enemies back 3.5m (no dmg/shield).\n• Forever Entwined: ability hits grant stacks (max 6, 12s OOC decay), accelerating Kagune Leap recharge by +3% each (+18% max).",
                    List.of(
                            new AbilityEntry(
                                    "Активация Кагунэ", "Toggle Rinkaku Kagune",
                                    "key.kaneki.toggle_kagune", "R", "R",
                                    "КД: 1.5с", "CD: 1.5s",
                                    "Раскрывает или скрывает 4 крупных 3D-щупальца на спине и переводит бой на пустую руку (ЛКМ).",
                                    "Deploys or retracts the 4 large 3D Rinkaku tentacles and switches basic attacks to empty-hand LMB."
                            ),
                            new AbilityEntry(
                                    "E — Прыжок Кагунэ (Прицел и рывок)", "E — Kagune Leap (Aim & Dash)",
                                    "key.kaneki.kagune_lunge", "G (Зажать → отпустить)", "G (Hold → release)",
                                    "Заряды: 2 (3) | КД: 10с", "Charges: 2 (3) | CD: 10s",
                                    "Зажмите [G] или ПКМ пустой рукой для прицеливания до 15 бл. (алый маркер и траектория без замедления) и отпустите для мгновенного 100% прыжка в цель (ПКМ во время прицела с [G] — отмена без траты КД). Окно цепочки 2.5с; на 2–3 прыжке (после >=4.5 бл.) по врагу без Метки — Цепной Захват на 10.0 урона (6.5 физ. + 3.5 маг.), пробой щита, Глубокая рана (4с), Метка (10с), +15 RC и 3-й заряд.",
                                    "Hold [G] or empty-hand RMB to aim up to 15m (crimson marker & trajectory arc without slowness) and release to leap instantly at 100% power (RMB while holding [G] cancels without spending a charge). 2.5s chain window; 2nd/3rd chain leap after >=4.5m travel into an unmarked foe executes Chain Grab: 10.0 dmg (6.5 phys + 3.5 magic), shield break, Deep Wound (4s), Mark (10s), +15 RC, and 3rd charge."
                            ),
                            new AbilityEntry(
                                    "H — Свободных нет", "H — None Are Free",
                                    "key.kaneki.tentacle_slam", "H", "H",
                                    "КД: 14с", "CD: 14s",
                                    "Веерный хлыст щупальцами в конусе 5.5 бл.: пробивает щит, наносит 6.0 физ. + 3.0 маг. урона (= 9.0), подтягивает цель, оглушает на 1.1с (22 тика) и накладывает Замедление II (2.0с). Даёт +12 RC и стак Вечной связи.",
                                    "5.5-block tentacle cone whip: breaks shields, deals 6.0 phys + 3.0 magic dmg (9.0), pulls targets inward, stuns for 1.1s (22 ticks), and inflicts Slowness II (2.0s). Grants +12 RC & Forever Entwined."
                            ),
                            new AbilityEntry(
                                    "Q — Режим Ярости: Сколопендра", "Q — Enraged Mode: Centipede",
                                    "key.kaneki.kakuja_centipede", "B / Shift+ПКМ", "B / Shift+RMB",
                                    "КД: 26с | >=60 RC / Метка", "CD: 26s | >=60 RC / Mark",
                                    "Можно нажать в стане! Снимает станы/дебаффы и взрывается в 5.0 бл. на 8.0 маг. урона. На 8с даёт 3-й заряд Прыжка, Скорость II, дальность 3.8 бл., +20% к урону Кагунэ и вампиризм +1.3 HP (КД 1.0с), но +10% входящего урона (DR -10%).",
                                    "Usable while stunned! Cleanses stuns/debuffs and bursts 5.0m for 8.0 magic dmg. For 8s: 3rd Leap charge, Speed II, 3.8m reach, +20% Kagune damage, +1.3 HP lifesteal (1.0s ICD), at the cost of +10% incoming damage (DR -10%)."
                            )
                    )
            ),

            // 5. HOSHIMI MIYABI
            new CharacterEntry(
                    "miyabi",
                    "Хосими Мияби", "Hoshimi Miyabi",
                    "Хосими Мияби — Охотник Каверн", "Hoshimi Miyabi — Void Hunter",
                    "Скоростная катана • Заряды Инея и активное Иайдо-парирование", "Frostburn Katana • Fallen Frost & Active Iaido Parry",
                    0xFF4CE0FF, true,
                    "miyabi:miyabi_boss", "charactercodex:textures/entity/miyabi_boss.png",
                    "miyabi:miyabi_helmet", "miyabi:miyabi_chestplate",
                    "miyabi:miyabi_leggings", "miyabi:miyabi_boots",
                    "miyabi:tailless", null,
                    "Комплект Секции 6 (Класс: Ассасин • 18 брони)", "Section 6 Void Hunter Set (Assassin • 18 Armor)",
                    List.of(
                            "Части: Уши и заколка (3D-ушки), Мундир главы Секции 6, Юбка клана Хосими, Сапоги Инейного Шага.",
                            "Защита: 3 + 7 + 5 + 3 = 18 | Твёрдость: 2.0 | Epic Fight Stun Armor: 8.0 | Сопр. отбр.: 0.2.",
                            "Снижение урона: -5% за часть (-20% при полном сете 4/4), +10% скорости (Скорость I) и иммунитет к замерзанию.",
                            "Ремонт: Кристалл Морозного Пламени. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Fox Ears & Hairpin (3D ears), Section 6 Coat, Hoshimi Skirt & Froststride Boots.",
                            "Defense: 3 + 7 + 5 + 3 = 18 | Toughness: 2.0 | Epic Fight Stun Armor: 8.0 | KB Resist: 0.2.",
                            "Damage Reduction: -5% per piece (-20% at full 4/4 set), permanent Speed I (+10%), and freeze immunity.",
                            "Repair: Frostburn Crystal. Enchanting: Mending book only."
                    ),
                    "Бесхвостая (3D-катана Таиллесс)", "Tailless (3D GLB Katana)",
                    List.of(
                            "Урон: 11.5 | Скорость: 1.8 | Прочность: 2500 | 3D-модель из ZZZ с духом-глазом.",
                            "Epic Fight стиль: Иайдо Катана (frostburn_katana) с морозно-голубым шлейфом и кастомными анимациями.",
                            "Каждый сильный удар даёт +1 Опавший Иней (до 6) и накладывает метку «Ледяной Ожог» на 10с."
                    ),
                    List.of(
                            "Damage: 11.5 | Speed: 1.8 | Durability: 2500 | Authentic 3D GLB model.",
                            "Epic Fight Style: Iaido Katana (frostburn_katana) with frost-cyan trail & custom animations.",
                            "Each strong strike builds +1 Fallen Frost (max 6) and applies Icefire mark (10s)."
                    ),
                    "Прорыв Морозного Пламени & Скилловое Парирование Иайдо", "Frostburn Break & Active Iaido Parry",
                    "Прорыв: КД 6с | Парирование: [;] (0.45с)", "Break: 6s CD | Parry: [;] (0.45s)",
                    "• Прорыв: каждый 4-й удар серии взрывает Ледяной Ожог (+3.0 маг. урона, Замедление II 2.5с, +2 Инея, КД 6с на цель).\n• Парирование Иайдо (при 4/4 броне через клавишу [;]): открывает 0.45с (9 тиков) окно парирования — блокирует 85% урона и любой стан, наносит 4.5 маг. ответного урона в 3.5 бл. и даёт +3 Инея!",
                    "• Break: every 4th combo hit detonates Icefire (+3.0 magic dmg, Slowness II 2.5s, +2 Frost, 6s target CD).\n• Iaido Parry (4/4 armor via [;]): opens a 0.45s (9-tick) parry window blocking 85% dmg and any stun, dealing 4.5 magic counter dmg across 3.5m and granting +3 Frost!",
                    List.of(
                            new AbilityEntry(
                                    "Навык E — Хисэцу (Ледяной выпад)", "Skill E — Hisetsu",
                                    "key.miyabi.hisetsu", "L / ПКМ", "L / RMB",
                                    "КД: 8с", "CD: 8s",
                                    "Мгновенный рывок сквозь врагов на 6.5 блоков с двойным морозным взмахом: наносит 6.5 магического урона всем на пути, мгновенно детонирует Ледяной Ожог, даёт +2 заряда Инея и Скорость I на 3с.",
                                    "Dashes 6.5 blocks forward slashing through foes for 6.5 magic damage, immediately detonates Icefire marks, grants +2 Fallen Frost and Speed I (3s)."
                            ),
                            new AbilityEntry(
                                    "Особое — Стойка Симоцуки / Парирование", "Special — Shimotsuki / Parry",
                                    "key.miyabi.shimotsuki", "; (точка с запятой)", "; (Semicolon)",
                                    "КД: 4с / 6с | 3–6 Инея", "CD: 4s / 6s | 3-6 Frost",
                                    "При <3 Инея (КД 6с): чистая защитная стойка Парирования Иайдо (0.45с). При 3 или 6 Инея (КД 4с): окно парирования 0.45с в начале, затем серия иайдо-ударов — 3×3.0 маг. (6.2 бл.) или 5×1.9 + 4.0 = 13.5 маг. (8.0 бл., стан 1.2с + Прорыв).",
                                    "With <3 Frost (6s CD): pure defensive Iaido Parry (0.45s). With 3 or 6 Frost (4s CD): 0.45s parry start then 3x3.0 magic (6.2m) or 5x1.9 + 4.0 = 13.5 magic slashes (8.0m, 1.2s stun + Frostburn Break)."
                            ),
                            new AbilityEntry(
                                    "Ульта Q — Последний Снег", "Ult Q — Lingering Snow",
                                    "key.miyabi.lingering_snow", "' / Shift+ПКМ", "' / Shift+RMB",
                                    "КД: 22с", "CD: 22s",
                                    "После 0.45с телеграфа обрушивает ледяной вихрь радиусом 7 блоков: наносит 10.5 магического урона, оглушает на 1.4с, детонирует Ледяной Ожог, даёт +3 заряда Инея и на 6с окружает Аурой Секции 6 (Скорость I + бонус +1.8 маг. урона к каждой атаке катаной).",
                                    "After 0.45s telegraph, erupts a 7-block frost vortex dealing 10.5 magic dmg, 1.4s stun, detonating Icefire, granting +3 Fallen Frost and 6s Section 6 Aura (Speed I + +1.8 bonus magic damage per katana hit)."
                            )
                    )
            ),

            // 6. RAIDEN SHOGUN
            new CharacterEntry(
                    "raidenshogun",
                    "Райдэн Сёгун", "Raiden Shogun",
                    "Сёгун Райдэн — Защитник Вечности", "Raiden Shogun — Ruler of Eternity",
                    "Скоростная Электро-дуэль • Пробой щита и молнии", "High-Tempo Electro Duelist • Shield Break & Lightning",
                    0xFFB66BFF, false,
                    "raidenshogun:raiden_boss", "charactercodex:textures/entity/raiden_boss.png",
                    "raidenshogun:raiden_helmet", "raidenshogun:raiden_chestplate",
                    "raidenshogun:raiden_leggings", "raidenshogun:raiden_boots",
                    "raidenshogun:musou_isshin", null,
                    "Одеяние Вечности Инадзумы (Класс: Дуэлянт • 22 брони)", "Inazuma Eternity Set (Duelist • 22 Armor)",
                    List.of(
                            "Части: Заколка Электро Архонта, Кимоно Сёгуната, Шёлковый подол Инадзумы, Гэта Сёгун Райдэн.",
                            "Защита: 4 + 8 + 6 + 4 = 22 | Твёрдость: 3.0 | Сопр. отбрасыванию: 0.2 за часть.",
                            "Снижение урона: -6.25% за часть (-25% при полном комплекте 4/4) + постоянная Скорость I и Спешка I.",
                            "Ремонт: Электро-сердце Вечности. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Electro Archon Hairpin, Shogunate Kimono, Silk Tassets & Geta.",
                            "Defense: 4 + 8 + 6 + 4 = 22 | Toughness: 3.0 | Knockback Resist: 0.2 per piece.",
                            "Damage Reduction: -6.25% per piece (-25% at full 4/4 set) + permanent Speed I & Haste I.",
                            "Repair: Electro Core of Eternity. Enchanting: Mending book only."
                    ),
                    "Мусо Иссин (Клинок Вечности)", "Musou Isshin",
                    List.of(
                            "Урон: 9.0 | Скорость: 2.0 (очень быстрый клинок) | Прочность: 2500.",
                            "Epic Fight стиль: Тати (musou_tachi) с фиолетовым Электро-следом.",
                            "Во время действия Глаза и Ульты пробивает щиты, вызывает цепные разряды и ускоряет стаки."
                    ),
                    List.of(
                            "Damage: 9.0 | Speed: 2.0 (fast duel blade) | Durability: 2500.",
                            "Epic Fight Style: Tachi (musou_tachi) with electro-violet slash trail.",
                            "During E & Q stances, triggers coordinated Electro strikes, mini-lightning, and shield break."
                    ),
                    "Грозовой шквал (Ниже 50% HP, 4/4)", "Storm of Eternity (<=50% HP, 4/4)",
                    "КД: 45с | Шквал: 10с", "CD: 45s | Shroud: 10s",
                    "При падении здоровья до <= 50% с полным комплектом 4/4 (КД 45с): бьёт цепной молнией до 5 врагов (по 8.0 урона), очищает станы/дебаффы, даёт щит +4.0 HP, +2 стака Небесной кары и включает «Грозовой шквал» на 10с: Скорость II, Спешка II и +30% ускорение перезарядки E/Q.",
                    "At <=50% HP with 4/4 armor (45s CD): strikes up to 5 foes with 8.0 chain lightning, cleanses stuns/debuffs, grants +4.0 HP shield, +2 Sky Stacks, and 10s Storm Shroud (Speed II, Haste II, +30% E/Q cooldown recovery).",
                    List.of(
                            new AbilityEntry(
                                    "E — Глаз грозового суждения", "E — Transcendence: Baleful Omen",
                                    "key.raidenshogun.elemental_skill", "R / ПКМ", "R / RMB",
                                    "КД: 8с | Стойка: 15с", "CD: 8s | Dur: 15s",
                                    "Наносит 5.5 маг. урона вокруг (4.2 бл.) и на 15с пробуждает Глаз: каждая сильная атака клинком бьёт Электро-разрезом по области 3.3 бл. (+2.5 маг. урона с обходом i-frames) и копит заряды Чакры (до 5).",
                                    "Deals 5.5 magic dmg nearby (4.2 blocks) and activates Baleful Eye for 15s: strong blade hits cleave for +2.5 magic dmg (3.3 blocks, bypassing i-frames) and build Resolve stacks (up to 5)."
                            ),
                            new AbilityEntry(
                                    "Q — Мусо Синсэцу", "Q — Secret Art: Musou Shinsetsu",
                                    "key.raidenshogun.elemental_burst", "V / Shift+ПКМ", "V / Shift+RMB",
                                    "КД: 16с | Стойка: 8с", "CD: 16s | Dur: 8s",
                                    "Рывок вперёд с рассекающим ударом молнии (до 7.8 бл.): ломает щиты, наносит 12.5 урона (+15% за стак Чакры до 21.875), лечит +4.0 HP, даёт Скорость II и Силу I на 8с. Атаки в стойке наносят ×1.5 физ. урона и вызывают мини-молнии (+5.8 урона, КД 0.8с на цель, пробой щита).",
                                    "Dashes and unleashes Musou no Hitotachi (7.8 blocks): breaks shields, deals 12.5 lightning dmg (+15% per Resolve up to 21.875), heals +4.0 HP, grants Speed II & Strength I (8s). Stance strikes deal 1.5x phys and call mini-lightning (+5.8 dmg, 0.8s ICD)."
                            ),
                            new AbilityEntry(
                                    "Небесная кара (При 5/5 стаках)", "Heavenly Descent (5/5 Sky Stacks)",
                                    "key.raidenshogun.heavenly_descent", "J", "J",
                                    "Требует 5/5 стаков Q", "Requires 5/5 Sky Stacks",
                                    "При накоплении 5/5 стаков Небесной кары взмывает в небо с полным иммунитетом к падению. Повторное нажатие [J] или ПКМ по прицелу обрушивает Райдэн с высоты: 17.0 урона молнией в радиусе 6.0 бл., пробитие щитов и массовый стан на 1.75с (35 тиков)!",
                                    "At 5/5 Sky Stacks, soars skyward with fall immunity. Press [J] or RMB to dive onto the aimed spot for 17.0 lightning dmg across 6.0 blocks, breaking shields and stunning all foes for 1.75s (35 ticks)!"
                            )
                    )
            ),

            // 7. REMIELLE DAN
            new CharacterEntry(
                    "remielle",
                    "Рамиэла Дан", "Remielle Dan",
                    "Рамиэла Дан — Крылья Люмена", "Remielle Dan — Wings of Lumen",
                    "Ассасин с парными клинками • X-удар, лунное скольжение и ресет", "Dual-Blade Assassin • X-Slash, Lunar Glide & Dive Reset",
                    0xFFEA6BE0, true,
                    "remielle:remielle_boss", "charactercodex:textures/entity/remielle_boss.png",
                    "remielle:remielle_helmet", "remielle:remielle_chestplate",
                    "remielle:remielle_leggings", "remielle:remielle_boots",
                    "remielle:moonlight_whisper", "remielle:void_radiance",
                    "Лунное облачение Рамиэлы (Класс: Ассасин • 18 брони)", "Moonlight Attire Set (Assassin • 18 Armor)",
                    List.of(
                            "Части: Заколка Рамиэлы Дан, Крылатый корсет, Лунная юбка, Алые сапоги.",
                            "Защита: 3 + 7 + 5 + 3 = 18 | Твёрдость: 2.0 | Сопр. отбрасыванию: 0.2 за часть.",
                            "Снижение урона: -5% за часть (-20% при полном комплекте 4/4) + постоянная Скорость I.",
                            "Ремонт: Ядро Люмена. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Remielle Hairpin, Winged Corset, Moon Skirt & Crimson Boots.",
                            "Defense: 3 + 7 + 5 + 3 = 18 | Toughness: 2.0 | Knockback Resist: 0.2 per piece.",
                            "Damage Reduction: -5% per piece (-20% at full 4/4 set) + permanent Speed I.",
                            "Repair: Lumen Core. Enchanting: Mending book only."
                    ),
                    "Шёпот луны и Сияние пустоты (Парные клинки)", "Moonlight Whisper & Void Radiance",
                    List.of(
                            "Урон: 7.0 каждый клинок | Скорость: 2.0 | Прочность: 2500.",
                            "Epic Fight стиль: Парные мечи (twin_void_blades) с маджентово-голубым шлейфом и акробатическими комбо.",
                            "Парный хват (в обеих руках): через 0.15с (3 тика) левая рука с обходом i-frames наносит Х-удар на 2.5 физ. + 1.5 маг. урона (= 4.0; итого 11.0)! Каждые 3 метки Люмена — Преломление пустоты (+3.0 маг. урона и +1 Сияние)."
                    ),
                    List.of(
                            "Damage: 7.0 per blade | Speed: 2.0 | Durability: 2500.",
                            "Epic Fight Style: Dual Swords (twin_void_blades) with magenta & cyan trails.",
                            "Dual-wield bonus: chains a left-hand X-slash (2.5 phys + 1.5 magic = 4.0 dmg, 11.0 total, i-frame bypass) 0.15s after main hits! Every 3rd Lumen mark triggers Refraction (+3.0 magic dmg & +1 Radiance)."
                    ),
                    "Лунное скольжение (При 3 метках Люмена, 4/4)", "Lunar Glide (On 3 Lumen Detonation, 4/4)",
                    "Окно: 4с | КД баффа: 4.5с", "Air Dash: 4s | Glide CD: 4.5s",
                    "Каждый взрыв 3 меток Люмена («Преломление пустоты») в полном сете 4/4 (КД 4.5с на бафф и сброс) даёт Скорость II (2.5с), щит Поглощения +2.0 HP (3с) и сбрасывает право на 1 воздушный рывок / двойной прыжок (окно 4с: Пробел или [E] на КД в воздухе).",
                    "Every 3-Lumen detonation with 4/4 armor (4.5s ICD on buffs & reset) grants Speed II (2.5s), +2.0 HP Absorption (3s), and resets 1 mid-air dash / double jump (4s window via Space or on-CD [E]).",
                    List.of(
                            new AbilityEntry(
                                    "E — Танец Полумесяца", "E — Crescent Step",
                                    "key.remielle.crescent_step", "U / ПКМ", "U / RMB",
                                    "КД: 10с", "CD: 10s",
                                    "Рывок вперёд с полумесячным рассечением (4.5 бл.): наносит 7.5 физ. + 3.0 маг. урона, замедляет врагов (Замедление II на 2с), накапливает/взрывает метки Люмена, лечит +2.0 HP и даёт +1 Сияние.",
                                    "Crescent lunge forward (4.5 blocks): deals 7.5 phys + 3.0 magic dmg, inflicts Slowness II (2s), builds/detonates Lumen marks, heals +2.0 HP and grants +1 Radiance."
                            ),
                            new AbilityEntry(
                                    "Q — Блеск Луны", "Q — Luminize Burst",
                                    "key.remielle.luminize_burst", "I / Shift+ПКМ", "I / Shift+RMB",
                                    "КД: 20с | Крылья: 7с", "CD: 20s | Wings: 7s",
                                    "Можно нажать в стане (снимает станы и дебаффы)! Расходует Сияние и обрушивает 6 столпов света в радиусе 6.5 бл. (8.5–14.5 маг. урона), лечит +3.0 HP и на 7с даёт крылья (Скорость II + лунные столпы +2.0 урона при ударах).",
                                    "Usable while stunned (cleanses stuns & debuffs)! Consumes Radiance for 6 Lumen pillars (8.5-14.5 magic dmg across 6.5m), heals +3.0 HP, and grants 7s Winged Grace (Speed II + +2.0 magic pillar hits)."
                            ),
                            new AbilityEntry(
                                    "Полёт на крыльях → Атака при входе", "Winged Flight -> Entry Impact",
                                    "key.remielle.winged_flight", "O", "O",
                                    "Требует 3/3 Сияния", "Requires 3/3 Radiance",
                                    "При 3/3 Сиянии взмывает на крыльях (до 3.5с с анти-падением). Повторное [O] или ПКМ — пикирование до 26 бл.: удар в радиусе 4.0 бл. наносит 12.0 физ. + 6.0 маг. (= 18.0), ломает щиты и оглушает на 1.25с. Попадание по цели с метками Люмена мгновенно взрывает их и сбрасывает КД E!",
                                    "At 3/3 Radiance, launches skyward (3.5s). Press [O] or RMB to dive up to 26m: impact deals 12.0 phys + 6.0 magic (18.0) across 4.0m, breaks shields and stuns 1.25s. Striking a Lumen-marked foe detonates marks & resets [E] CD!"
                            )
                    )
            ),

            // 8. RONOVA
            new CharacterEntry(
                    "ronova",
                    "Ронова", "Ronova",
                    "Ронова — Повелительница Смерти", "Ronova — Ruler of Death",
                    "Стеклянный скиллшот-маг • Кайтинг и точное комбо", "Glass Skillshot Mage • Kiting & Combo Precision",
                    0xFFD62839, true,
                    "ronova:ronova_boss", "charactercodex:textures/entity/ronova_boss.png",
                    "ronova:ronova_helmet", "ronova:ronova_chestplate",
                    "ronova:ronova_leggings", "ronova:ronova_boots",
                    null, null,
                    "Облачение Власти Роновы (Класс: Стеклянный маг • 15 брони)", "Ruler of Death Set (Glass Mage • 15 Armor)",
                    List.of(
                            "Части: Вуаль Повелительницы Смерти, Траурное Облачение, Полы Трикветра Туонетар, Сапоги Потустороннего Порога.",
                            "Защита: 3 + 5 + 4 + 3 = 15 | Твёрдость: 0.5 | Сопр. отбрасыванию: 0.2 за часть.",
                            "Снижение урона: -3.75% за часть (-15% при 4/4). При 4/4 раскрывает 3D-крылья Алого Ореола за спиной!",
                            "Особое правило: все заклинания работают ТОЛЬКО при 4/4. Ближний бой отключён; штраф -30% урона прямых скиллшотов ближе 6 бл.",
                            "Убийство цели в сете 4/4 лечит +6.0 HP и сокращает все перезарядки на 5 секунд.",
                            "Ремонт: Пепел Туонетар. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Veil of Death, Mourning Vestment, Triquetra Skirt & Beyond Threshold Boots.",
                            "Defense: 3 + 5 + 4 + 3 = 15 | Toughness: 0.5 | Knockback Resist: 0.2 per piece.",
                            "Damage Reduction: -3.75% per piece (-15% at full 4/4 set). Full 4/4 displays 3D Crimson Halo Wings!",
                            "Mage Rule: Spells require full 4/4 armor. Melee disabled; direct skillshots deal -30% dmg closer than 6m.",
                            "Kills with 4/4 set heal +6.0 HP and refund 5s on all active cooldowns.",
                            "Repair: Tuonetar Ash. Enchanting: Mending book only."
                    ),
                    "Без оружия (Чистый Скиллшот-Маг)", "No Weapon (Pure Skillshot Mage)",
                    List.of(
                            "Ронова не использует оружие ближнего боя — ЛКМ с любым предметом в руке заблокирован.",
                            "Пустая рука (ЛКМ) выпускает «Искру Ока»; дирижирующие анимации каста Epic Fight без ударов вплотную.",
                            "Epic Fight вес брони: ультралёгкая (Weight ~0.8) для максимальной мобильности и кайтинга."
                    ),
                    List.of(
                            "Ronova never swings melee weapons — LMB melee is blocked while wearing her 4/4 set.",
                            "Empty-hand LMB fires Eye Spark skillshots with custom Epic Fight casting motions.",
                            "Epic Fight Weight: ultralight caster armor (~0.8) for peak kiting."
                    ),
                    "Око Горизонта & Око Отрицания (4/4)", "Eye of the Horizon & Eye of Denial (4/4)",
                    "Отрицание: КД 50с (при <=40% HP)", "Denial: 50s CD (at <=40% HP)",
                    "• Око Горизонта: модификаторы дистанции (-30% при <6 бл., +20% при >=8 бл., +30% при >=14 бл.) действуют ТОЛЬКО на прямые скиллшоты (Искра / Луч / Перекрёст). Порог казни по цели <=40% HP: +3.5 маг. (КД 3.5с).\n• Око Отрицания: при падении HP <=40% (КД 50с) даёт щит +4.0 HP (4с), Скорость II (2.5с) и снимает Замедление/Иссушение/Слабость (без отбрасывания).",
                    "• Eye of the Horizon: distance modifiers (-30% <6m, +20% >=8m, +30% >=14m) apply ONLY to direct skillshots (Spark / Gaze / Crossfire). Execution proc <=40% HP: +3.5 magic (3.5s CD).\n• Eye of Denial: at <=40% HP (50s CD), grants +4.0 Absorption (4s), Speed II (2.5s) and cleanses Slow/Wither/Weakness (no knockback).",
                    List.of(
                            new AbilityEntry(
                                    "Базовая атака — Искра Ока", "Basic Cast — Eye Spark",
                                    "key.ronova.eye_spark", "ЛКМ (пустая рука)", "LMB (Empty Hand)",
                                    "КД: 0.85с (0.55с в Ульте)", "CD: 0.85s (0.55s in Ult)",
                                    "Выпускает быстрый точный снаряд Ока без автонаводки: 3.0 маг. урона (+0.8 по замедленным/под Эрозией, ×дистанция) и 1 метка Приговора. 3 метки в стойке Небесного Ока вызывают Резонанс Смерти: +5.5 маг. (без скейла дистанции), стан 0.55с (11 тиков) и -2с КД Навыков 1 и 2!",
                                    "Fires a non-homing Crimson Eye bolt dealing 3.0 magic dmg (+0.8 vs slowed/Eroded, *range) and 1 Sentence Mark. Detonating 3 marks during Sky Eye Stance triggers +5.5 magic (flat), 0.55s stun (11 ticks), and -2s Skill 1 & 2 CDs!"
                            ),
                            new AbilityEntry(
                                    "Навык 1 — Пристальный Взор", "Skill 1 — Focused Crimson Gaze",
                                    "key.ronova.crimson_gaze", "[", "[ (Left Bracket)",
                                    "КД: 8с", "CD: 8s",
                                    "Выпускает узкий снайперский луч (0.60 бл.) на 24 блока: 7.0 маг. урона (×дистанция), 2 метки Приговора, Эрозию (-45% лечения врага на 5с) и стойку «Небесного Ока» на 7с.",
                                    "Fires a 24-block narrow sniper beam (0.60m wide): 7.0 magic dmg (*range), 2 Sentence Marks, Erosion (-45% healing for 5s), and 7s Sky Eye Stance."
                            ),
                            new AbilityEntry(
                                    "Навык 2 — Перекрёстный Взор / Сдвиг", "Skill 2 — Crossfire / Blink Trap",
                                    "key.ronova.watchers_rift", "P / Shift+P", "P / Shift+P",
                                    "КД: 7с / 12с", "CD: 7s / 12s",
                                    "Обычное [P] (КД 7с): 2 боковых Ока сходятся крестом в 12 бл. (3.0 урона одиночным Оком без Замедления; попадание обоими в перекрестье даёт +3.0 = 9.0 урона ×дистанция + Замедление III на 1.5с).\nShift+[P] (КД 12с): рывок на 9 бл. (0.35с уклонение) с Багровой Ловушкой, взводящейся через 0.5с.",
                                    "Normal [P] (7s CD): 2 flanking Eyes converge in X 12m ahead (3.0 single, no Slow; dual convergence bonus +3.0 = 9.0 *range + Slow III 1.5s).\nShift+[P] (12s CD): 9m blink (0.35s evade) leaving a Crimson Trap that arms after 0.5s."
                            ),
                            new AbilityEntry(
                                    "Ульта — Небесный Суд", "Ult — Celestial Judgment",
                                    "key.ronova.death_edict", "]", "] (Right Bracket)",
                                    "КД: 20с", "CD: 20s",
                                    "Призывает Небесное Око (до 22 бл.). Через 0.95с телеграфа обрушивает суд: эпицентр (<=2.6 бл.) получает 7.0 + 3.0×Метки (до 16.0 плоского маг. урона) и стан 1.6с; край (до 5.5 бл.) получает 5.5 урона и Замедление II. Даёт 6с «Власти Тени» (КД ЛКМ 0.55с + Скорость I).",
                                    "Summons a giant Sky Eye up to 22m away (0.95s telegraph): epicenter (<=2.6m) takes 7.0 + 3.0*Marks (up to 16.0 flat magic dmg) + 1.6s stun; outer ring takes 5.5 dmg + Slow II. Grants 6s rapid LMB (0.55s CD) + Speed I."
                            )
                    )
            )
    );

    private CodexData() {}
}
