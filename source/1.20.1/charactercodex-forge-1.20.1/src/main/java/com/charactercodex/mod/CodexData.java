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
                    "Дуэлянт с косой • Вампиризм и воскрешение", "Scythe Duelist • Lifesteal & Revive",
                    0xFFE63946, false,
                    "arlecchino:arlecchino_boss", "charactercodex:textures/entity/arlecchino_boss.png",
                    "arlecchino:arlecchino_helmet", "arlecchino:arlecchino_chestplate",
                    "arlecchino:arlecchino_leggings", "arlecchino:arlecchino_boots",
                    "arlecchino:crimson_moon_scythe", null,
                    "Комплект Алой луны (34 брони)", "Crimson Moon Set (34 Armor)",
                    List.of(
                            "Части: Диадема Алой луны, Камзол Дома Очага, Поножи и Сапоги Алой луны.",
                            "Защита: 6 + 10 + 12 + 6 = 34 | Твёрдость: 6.0 | Сопр. отбрасыванию: 0.2 за часть.",
                            "Снижение урона: -10% за каждую надетую часть (-40% при полном комплекте 4/4).",
                            "Сопротивление огню и лаве (-75% урона) при удержании Косы Алой луны.",
                            "Ремонт: Пепел Алой луны в наковальне. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Crimson Moon Diadem, House of the Hearth Coat, Leggings & Boots.",
                            "Defense: 6 + 10 + 12 + 6 = 34 | Toughness: 6.0 | Knockback Resist: 0.2 per piece.",
                            "Damage Reduction: -10% per equipped piece (-40% at full 4/4 set).",
                            "75% Fire & Lava resistance while holding Crimson Moon's Semblance.",
                            "Repair: Crimson Moon Ash on anvil. Enchanting: Mending book only."
                    ),
                    "Очертания алой луны (Коса Арлекино)", "Crimson Moon's Semblance (Scythe)",
                    List.of(
                            "Урон: 13.5 | Скорость: 1.55 | Прочность: 2500.",
                            "Epic Fight стиль: Двуручное копьё (Spear) с алым шлейфом (одноручный хват со щитом).",
                            "Удар по цели с меткой Долга жизни: +5.0 магического урона, Иссушение и +1.0 щита Поглощения (до 4.0).",
                            "В стойке Маски Красной смерти: вампиризм +0.5 HP и огненный замах по области (5.5 урона в радиусе 3.6 бл.)."
                    ),
                    List.of(
                            "Damage: 13.5 | Speed: 1.55 | Durability: 2500.",
                            "Epic Fight Style: Two-handed Spear moveset with crimson trail (1H fallback with shield).",
                            "Hitting a Blood-Debt target deals +5.0 magic damage, Wither II, and +1.0 Absorption (max 4.0).",
                            "During Masque of the Red Death: +0.5 HP lifesteal and 3.6-block fiery cleave (5.5 dmg)."
                    ),
                    "Долг жизни (Воскрешение 4/4)", "Bond of Life (4/4 Revive)",
                    "КД: 300с (5 мин)", "CD: 300s (5 min)",
                    "При получении смертельного удара с полным сетом 4/4 воскрешает с 4 HP (2 сердца), полностью очищает негативные эффекты и оглушения, даёт Регенерацию I (2с), взрывной волной отбрасывает врагов в радиусе и оглушает их на 2с.",
                    "On fatal damage with full 4/4 armor: revives with 4 HP (2 hearts), cleanses debuffs and stuns, grants Regeneration I (2s), and knocks back nearby enemies with a 2s stun.",
                    List.of(
                            new AbilityEntry(
                                    "E — Всё прах", "E — All Is Ash",
                                    "key.arlecchino.all_is_ash", "G / ПКМ", "G / RMB",
                                    "КД: 11с", "CD: 11s",
                                    "Рывок вперёд с широким алым взмахом до 5.5 бл.: наносит 8.5 огненного урона, поджигает (5с), накладывает Иссушение (6с) и 3 метки Долга жизни на 12с. Включает стойку «Маска Красной смерти» на 9с, лечит 4 HP (2 сердца) и даёт Огнестойкость (14с).",
                                    "Forward dash with wide crimson cleave (5.5 blocks): deals 8.5 fire dmg, burns (5s), inflicts Wither (6s), applies 3 Blood-Debt marks (12s), heals 4 HP, grants Fire Resistance (14s), and activates Masque of the Red Death (9s)."
                            ),
                            new AbilityEntry(
                                    "Q — Восход алой луны", "Q — Balemoon Rising",
                                    "key.arlecchino.balemoon_rising", "B / Shift+ПКМ", "B / Shift+RMB",
                                    "КД: 20с", "CD: 20s",
                                    "Раскрывает багровые крылья в радиусе 6.8 бл., нанося 10.0 магического урона с поджогом (6с), Иссушением II (5с), Слабостью II (5с) и отбрасыванием. Можно нажать даже в стане — мгновенно снимает оглушения и дебаффы, лечит 4 HP, даёт Сопротивление (3с) и Маску на 10с.",
                                    "Unleashes crimson wings across 6.8 blocks dealing 10.0 magic dmg, burn (6s), Wither II (5s), Weakness II (5s) and knockback. Usable while stunned — cleanses all stuns/debuffs, heals 4 HP, grants Resistance (3s), and 10s Masque."
                            ),
                            new AbilityEntry(
                                    "Бросок косы", "Thrown Scythe Boomerang",
                                    "key.arlecchino.throw_scythe", "H", "H",
                                    "КД: 30с", "CD: 30s",
                                    "Бросает 3D-косу вперёд: при попадании взрывается в радиусе 4.5 бл. (10.0 огненного урона, огонь 5с, Иссушение II 5с), оглушает цель на 2с и возвращается владельцу как бумеранг.",
                                    "Hurls the 3D scythe forward: explodes on impact across 4.5 blocks (10.0 fire dmg, burn 5s, Wither II 5s), stuns the struck enemy for 2s, and boomerangs back."
                            )
                    )
            ),

            // 2. DOOM SLAYER
            new CharacterEntry(
                    "doomslayer",
                    "Палач Рока", "Doom Slayer",
                    "Палач Рока — Повелитель Горнила", "Doom Slayer — Crucible",
                    "Тяжёлый штурмовик • Стойкость к станам и натиск", "Heavy Brawler • Stun Resistance & Rush",
                    0xFFFF5A26, false,
                    "doomslayer:doom_boss", "charactercodex:textures/entity/doom_boss.png",
                    "doomslayer:doom_helmet", "doomslayer:doom_chestplate",
                    "doomslayer:doom_leggings", "doomslayer:doom_boots",
                    "doomslayer:crucible", null,
                    "Броня Претора (34 брони)", "Praetor Suit (34 Armor)",
                    List.of(
                            "Части: Шлем, Нагрудник, Поножи и Сапоги Претора.",
                            "Защита: 6 + 10 + 12 + 6 = 34 | Твёрдость: 6.0 | Сопр. отбрасыванию: 0.2 за часть.",
                            "Снижение урона: -10% за часть (-40% при полном комплекте 4/4).",
                            "Постоянно при 4/4: Сила I, -50% длительность всех входящих станов и +50% урона по обычным враждебным мобам (кроме боссов).",
                            "Ремонт: Аргентовая частица в наковальне. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Praetor Helmet, Chestplate, Leggings & Boots.",
                            "Defense: 6 + 10 + 12 + 6 = 34 | Toughness: 6.0 | Knockback Resist: 0.2 per piece.",
                            "Damage Reduction: -10% per piece (-40% at full 4/4 set).",
                            "Permanent 4/4 effects: Strength I, -50% incoming stun duration, +50% damage vs non-boss hostile mobs.",
                            "Repair: Argent Core on anvil. Enchanting: Mending book only."
                    ),
                    "Клинок Горнила (Crucible)", "The Crucible Blade",
                    List.of(
                            "Урон: 16.0 | Скорость: 1.8 | Прочность: 3000.",
                            "Epic Fight стиль: Двуручный меч (Greatsword) с тяжёлой анимацией и багрово-огненным следом."
                    ),
                    List.of(
                            "Damage: 16.0 | Speed: 1.8 | Durability: 3000.",
                            "Epic Fight Style: Two-handed Greatsword moveset with hellfire slash trail."
                    ),
                    "Адская ярость (Комбо-усиление 4/4)", "Hellish Fury (4/4 Combo)",
                    "КД: 60с", "CD: 60s",
                    "Попадание любыми 2 разными способностями (Кара / Крюк / Прорыв) открывает окно на 10с. Нажатие клавиши Ярости активирует 15с баффа: Скорость II, +50% урона с руки, огненный АоЕ-сплеш по врагам в 3.75 бл. при сильных ударах и хил +2.5 HP (раз в 1с).",
                    "Landing hits with 2 different Crucible abilities opens a 10s trigger window. Activating Hellish Fury grants 15s of Speed II, +50% melee damage, 3.75-block AoE cleave on strong hits, and +2.5 HP heal (1s ICD).",
                    List.of(
                            new AbilityEntry(
                                    "Кара преисподней", "Hellfire Slam",
                                    "key.doomslayer.hellfire_slam", "Z / ПКМ", "Z / RMB",
                                    "КД: 8.5с", "CD: 8.5s",
                                    "Мощный прыжок вверх (~4 блока) с иммунитетом к урону от падения и огненным взрывом при приземлении: наносит 14.0 урона в радиусе ~4.3 бл., поджигает на 5с и оглушает врагов на 2.0с.",
                                    "Leaps ~4 blocks upward with fall immunity and slams down for 14.0 damage across ~4.3 blocks, burning targets (5s) and stunning them for 2.0s."
                            ),
                            new AbilityEntry(
                                    "Мясной крюк", "Meat Hook",
                                    "key.doomslayer.meat_hook", "H / Shift+ПКМ", "H / Shift+RMB",
                                    "КД: 6с", "CD: 6s",
                                    "Выстреливает цепью до 10 блоков. При попадании притягивает Палача к цели, ломает щит, наносит 10.0 урона, поджигает (2с), оглушает на 1.75с и накладывает Замедление III (2с) + Слабость I (2.5с).",
                                    "Fires a 10-block chain that pulls Doom Slayer to the struck target, disables shields, deals 10.0 damage, ignites (2s), stuns for 1.75s, and inflicts Slowness III (2s) + Weakness I (2.5s)."
                            ),
                            new AbilityEntry(
                                    "Прорыв рока", "Slayer Charge",
                                    "key.doomslayer.slayer_charge", "X (Зажать)", "X (Hold)",
                                    "КД: 16с", "CD: 16s",
                                    "При удержании клавиши зависает в воздухе для прицеливания с полным иммунитетом к станам и негативным эффектам (до 6с). При отпускании совершает таранный полёт до 30 блоков: столкновение наносит 28.0 урона, оглушает на 3.0с и лечит Палача на 6 HP (3 сердца).",
                                    "Hold to hover and aim with full stun/debuff immunity (up to 6s). Release to dash up to 30 blocks; crashing into enemies deals 28.0 dmg, stuns for 3.0s, and heals 6 HP (3 hearts)."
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
                    "Комплект Острова Масок (34 брони)", "Isle of Masks Set (34 Armor)",
                    List.of(
                            "Части: Маска Джаггернаута, Нагрудник Острова Масок, Поножи Юрнеро, Сапоги Мастера Клинка.",
                            "Защита: 6 + 10 + 12 + 6 = 34 | Твёрдость: 6.0 | Сопр. отбрасыванию: 0.2 за часть.",
                            "Снижение урона: -10% за часть (-40% при полном комплекте 4/4) + постоянная Скорость I.",
                            "Ремонт: Осколок маски Острова. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Juggernaut Mask, Isle Chestplate, Yurnero Leggings & Blademaster Boots.",
                            "Defense: 6 + 10 + 12 + 6 = 34 | Toughness: 6.0 | Knockback Resist: 0.2 per piece.",
                            "Damage Reduction: -10% per piece (-40% at full 4/4 set) + permanent Speed I.",
                            "Repair: Essence of the Mask. Enchanting: Mending book only."
                    ),
                    "Клинок Куур-Ишиминари", "Edge of the Isle (Kuun-Ishiminari)",
                    List.of(
                            "Урон: 8.0 | Скорость: 1.8 | Прочность: 2500.",
                            "Epic Fight стиль: Двуручный лонгсорд (Longsword Liechtenauer) с золотистым взмахом (1H при щите).",
                            "Встроенная пассивка «Танец клинка»: каждый 3-й сильный удар наносит +4.5 крит-урона и лечит +1.5 HP."
                    ),
                    List.of(
                            "Damage: 8.0 | Speed: 1.8 | Durability: 2500.",
                            "Epic Fight Style: Two-handed Longsword (Liechtenauer) with golden trail (1H with shield).",
                            "Weapon Passive — Blade Dance: every 3rd strong strike crits for +4.5 dmg and heals +1.5 HP."
                    ),
                    "Стойкость Мастера (Ниже 50% HP, 4/4)", "Isle Resolve (<50% HP, 4/4)",
                    "КД: 45с", "CD: 45s",
                    "Когда здоровье падает до ≤50% с полным комплектом брони: мгновенно снимает оглушения и дебаффы, даёт щит Поглощения (+4 HP на 5с), Регенерацию II (4с), Силу I и Скорость II (5с), отталкивает врагов в радиусе 4 бл. и оглушает их на 1.0с.",
                    "Below 50% HP with full armor: cleanses stuns and debuffs, grants +4 HP Absorption (5s), Regeneration II (4s), Strength I & Speed II (5s), pushes enemies within 4 blocks and stuns them for 1.0s.",
                    List.of(
                            new AbilityEntry(
                                    "Вихрь клинков (Blade Fury)", "Blade Fury",
                                    "key.juggernaut.blade_fury", "Y / ПКМ", "Y / RMB",
                                    "КД: 12с | Длит.: 4с", "CD: 12s | Dur: 4s",
                                    "Мгновенно снимает все дебаффы и оглушения, даёт иммунитет к станам, -85% входящего магического урона и Скорость I на 4с. Каждые 0.4с круговым взмахом наносит 1.6 маг. урона в радиусе 3.6 бл. (до 16.0 суммарно).",
                                    "Cleanses stuns/debuffs, grants stun immunity, 85% magic damage reduction, and Speed I for 4s while pulsing 1.6 magic dmg every 0.4s across 3.6 blocks (up to 16.0 total)."
                            ),
                            new AbilityEntry(
                                    "Целебный тотем (Healing Ward)", "Healing Ward",
                                    "key.juggernaut.healing_ward", "K / Shift+ПКМ", "K / Shift+RMB",
                                    "КД: 22с | Длит.: 6с", "CD: 22s | Dur: 6s",
                                    "Призывает парящий тотем на 6 секунд, который непрерывно лечит владельца и союзников поблизости. Враги могут сломать тотем одним ударом (1 HP).",
                                    "Summons a hovering totem for 6s that heals nearby allies. Destroyed by enemies in a single hit."
                            ),
                            new AbilityEntry(
                                    "Всеобщий разрез (Omnislash)", "Omnislash",
                                    "key.juggernaut.omnislash", "N", "N",
                                    "КД: 24с", "CD: 24s",
                                    "Находит цель до 14 бл., очищает оглушения, даёт полную неуязвимость на 1.1с и совершает 5 молниеносных прыжков-разрезов (по 3.2 урона каждый = 16.0 урона; первый удар ломает щит). Может перескакивать между врагами рядом!",
                                    "Locks onto an enemy within 14 blocks, cleanses stuns, becomes invulnerable for 1.1s, and performs 5 blitz slashes (3.2 dmg each = 16.0 total; first slash breaks shields) bouncing between nearby foes."
                            )
                    )
            ),

            // 4. HOSHIMI MIYABI
            new CharacterEntry(
                    "miyabi",
                    "Хосими Мияби", "Hoshimi Miyabi",
                    "Хосими Мияби — Охотник Каверн", "Hoshimi Miyabi — Void Hunter",
                    "Скоростная катана • Заряды Инея и Иайдо-парирование", "Frostburn Katana • Fallen Frost & Iaido Parry",
                    0xFF4CE0FF, true,
                    "miyabi:miyabi_boss", "charactercodex:textures/entity/miyabi_boss.png",
                    "miyabi:miyabi_helmet", "miyabi:miyabi_chestplate",
                    "miyabi:miyabi_leggings", "miyabi:miyabi_boots",
                    "miyabi:tailless", null,
                    "Комплект Секции 6 (34 брони)", "Section 6 Void Hunter Set (34 Armor)",
                    List.of(
                            "Части: Уши и заколка (3D-ушки), Мундир главы Секции 6, Юбка клана Хосими, Сапоги Инейного Шага.",
                            "Защита: 6 + 10 + 12 + 6 = 34 | Твёрдость: 6.0 | Сопр. отбрасыванию: 0.2 за часть.",
                            "Снижение урона: -8% за часть (-32% при полном сете 4/4), +10% скорости (Скорость I) и полный иммунитет к замерзанию в рыхлом снегу.",
                            "Ремонт: Кристалл Морозного Пламени. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Fox Ears & Hairpin (3D ears), Section 6 Coat, Hoshimi Skirt & Froststride Boots.",
                            "Defense: 6 + 10 + 12 + 6 = 34 | Toughness: 6.0 | Knockback Resist: 0.2 per piece.",
                            "Damage Reduction: -8% per piece (-32% at full 4/4 set), permanent Speed I (+10%), and freeze immunity.",
                            "Repair: Frostburn Crystal. Enchanting: Mending book only."
                    ),
                    "Бесхвостая (3D-катана Таиллесс)", "Tailless (3D GLB Katana)",
                    List.of(
                            "Урон: 11.5 | Скорость: 1.8 | Прочность: 2500 | 3D-модель из ZZZ с духом-глазом.",
                            "Epic Fight стиль: Катана Баттодзюцу (Uchigatana + Battojutsu) с морозно-голубым следом.",
                            "Каждый сильный удар даёт +1 Опавший Иней (до 6) и накладывает метку «Ледяной Ожог» (Icefire) на 10с."
                    ),
                    List.of(
                            "Damage: 11.5 | Speed: 1.8 | Durability: 2500 | Authentic 3D GLB model.",
                            "Epic Fight Style: Uchigatana Battojutsu moveset with frost-cyan slash trail.",
                            "Each strong strike builds +1 Fallen Frost (max 6) and applies Icefire mark (10s)."
                    ),
                    "Прорыв Морозного Пламени + Парирование Иайдо", "Frostburn Break & Iaido Deflect (4/4)",
                    "Прорыв: КД 6с | Иайдо: 4-й удар", "Break: 6s CD | Deflect: 4th strike",
                    "Каждый 4-й удар в серии взрывает Ледяной Ожог «Прорывом Морозного Пламени» (+4.0 маг. урона, Замедление II на 2.5с, +2 Опавшего Инея, КД 6с на цель) и при полном сете 4/4 на 0.7с включает стойку «Парирование Иайдо»: следующий полученный удар снижается на 50%, а атакующий получает 3.0 морозного ответного урона.",
                    "Every 4th combo hit triggers Frostburn Break on Icefire-marked foes (+4.0 magic dmg, Slowness II 2.5s, +2 Fallen Frost, 6s per-target CD) and with 4/4 armor activates 0.7s Iaido Deflect: halves the next hit taken and counters the attacker for 3.0 frost dmg.",
                    List.of(
                            new AbilityEntry(
                                    "Навык E — Хисэцу (Ледяной выпад)", "Skill E — Hisetsu",
                                    "key.miyabi.hisetsu", "L / ПКМ", "L / RMB",
                                    "КД: 8с", "CD: 8s",
                                    "Мгновенный рывок сквозь врагов на 6.5 блоков с двойным морозным взмахом: наносит 6.5 магического урона всем на пути, мгновенно детонирует Ледяной Ожог, даёт +2 заряда Инея и Скорость I на 3с.",
                                    "Dashes 6.5 blocks forward slashing through foes for 6.5 magic damage, immediately detonates Icefire marks, grants +2 Fallen Frost and Speed I (3s)."
                            ),
                            new AbilityEntry(
                                    "Особое — Стойка Симоцуки", "Special — Shimotsuki Stance",
                                    "key.miyabi.shimotsuki", "; (точка с запятой)", "; (Semicolon)",
                                    "КД: 4с | Цена: 3 или 6 Инея", "CD: 4s | Cost: 3 or 6 Frost",
                                    "Убирает Бесхвостую в ножны (0.35с подготовка + 0.3с полного уклонения от атак) и обрушивает серию широких иайдо-ударов перед собой: за 3 Инея — 3 удара по 3.0 маг. урона (дальн. 6.2 бл.); за 6 Инея — 6 сокрушительных ударов (2.5 × 5 + 5.0 финишер = 17.5 маг. урона, дальн. 8.0 бл., стан 1.2с и детонация Прорыва).",
                                    "Sheathes Tailless (0.35s windup + 0.3s evade) then unleashes 3 slashes (3.0 dmg each, 6.2m range for 3 stacks) or 6 empowered slashes (2.5 x5 + 5.0 finisher = 17.5 dmg, 8.0m range, 1.2s stun + Frostburn Break for 6 stacks)."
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

            // 5. RAIDEN SHOGUN
            new CharacterEntry(
                    "raidenshogun",
                    "Райдэн Сёгун", "Raiden Shogun",
                    "Сёгун Райдэн — Защитник Вечности", "Raiden Shogun — Ruler of Eternity",
                    "Скоростная Электро-дуэль • Молнии и уклонение", "High-Tempo Electro Duelist • Lightning & Dodge",
                    0xFFB66BFF, false,
                    "raidenshogun:raiden_boss", "charactercodex:textures/entity/raiden_boss.png",
                    "raidenshogun:raiden_helmet", "raidenshogun:raiden_chestplate",
                    "raidenshogun:raiden_leggings", "raidenshogun:raiden_boots",
                    "raidenshogun:musou_isshin", null,
                    "Одеяние Вечности Инадзумы (34 брони)", "Inazuma Eternity Set (34 Armor)",
                    List.of(
                            "Части: Заколка Электро Архонта, Кимоно Сёгуната, Шёлковый подол Инадзумы, Гэта Сёгун Райдэн.",
                            "Защита: 6 + 10 + 12 + 6 = 34 | Твёрдость: 6.0 | Сопр. отбрасыванию: 0.2 за часть.",
                            "Снижение урона: -10% за часть (-40% при полном комплекте 4/4) + постоянная Скорость I и Спешка I.",
                            "Ремонт: Электро-сердце Вечности. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Electro Archon Hairpin, Shogunate Kimono, Silk Tassets & Geta.",
                            "Defense: 6 + 10 + 12 + 6 = 34 | Toughness: 6.0 | Knockback Resist: 0.2 per piece.",
                            "Damage Reduction: -10% per piece (-40% at full 4/4 set) + permanent Speed I & Haste I.",
                            "Repair: Electro Core of Eternity. Enchanting: Mending book only."
                    ),
                    "Мусо Иссин (Клинок Вечности)", "Musou Isshin",
                    List.of(
                            "Урон: 9.0 | Скорость: 2.0 (очень быстрый клинок) | Прочность: 2500.",
                            "Epic Fight стиль: Тати (Tachi — Rushing Tempo) с фиолетовым Электро-следом.",
                            "Во время действия Глаза и Ульты пробивает щиты, вызывает цепные разряды и ускоряет стаки."
                    ),
                    List.of(
                            "Damage: 9.0 | Speed: 2.0 (fast duel blade) | Durability: 2500.",
                            "Epic Fight Style: Tachi (Rushing Tempo) with electro-violet slash trail.",
                            "During E & Q stances, triggers coordinated Electro strikes, mini-lightning, and shield break."
                    ),
                    "Грозовой шквал (Контратака 4/4)", "Storm of Eternity (4/4 Counter)",
                    "КД: 45с | Шквал: 10с", "CD: 45s | Shroud: 10s",
                    "При получении удара с полным комплектом 4/4 (КД 45с) бьёт цепной молнией до 5 врагов (по 12.0 урона), очищает станы/дебаффы, даёт щит +4 HP, +2 стака Небесной кары и включает «Грозовой шквал» на 10с: Скорость III, Спешка II, 22% шанс полного уклонения от атак и ускорение отката E/Q в 2 раза!",
                    "On taking combat damage with 4/4 armor (45s CD): strikes up to 5 foes with 12.0 chain lightning, cleanses stuns/debuffs, grants +4 HP shield, +2 Sky Stacks, and 10s Storm Shroud (Speed III, Haste II, 22% phase-dodge chance, 2x E/Q cooldown recovery).",
                    List.of(
                            new AbilityEntry(
                                    "E — Глаз грозового суждения", "E — Transcendence: Baleful Omen",
                                    "key.raidenshogun.elemental_skill", "R / ПКМ", "R / RMB",
                                    "КД: 8с | Стойка: 15с", "CD: 8s | Dur: 15s",
                                    "Наносит 5.5 маг. урона вокруг (4.2 бл.) и на 15с пробуждает Глаз: каждая сильная атака клинком бьёт Электро-разрезом по области 3.3 бл. (+4.5 маг. урона) и копит заряды Чакры (до 5).",
                                    "Deals 5.5 magic dmg nearby (4.2 blocks) and activates Baleful Eye for 15s: strong blade hits cleave for +4.5 magic dmg (3.3 blocks) and build Resolve stacks (up to 5)."
                            ),
                            new AbilityEntry(
                                    "Q — Мусо Синсэцу", "Q — Secret Art: Musou Shinsetsu",
                                    "key.raidenshogun.elemental_burst", "V / Shift+ПКМ", "V / Shift+RMB",
                                    "КД: 16с | Стойка: 8с", "CD: 16s | Dur: 8s",
                                    "Рывок вперёд с рассекающим ударом молнии (до 7.8 бл.): ломает щиты, наносит 18.0 урона (+15% за каждый стак Чакры до ×1.75), лечит 4 HP, даёт Скорость II, Силу I и Сопротивление на 8с. Все атаки на время стойки бьют мини-молниями (+10.0 урона, ломают щит) и копят стаки Небесной кары.",
                                    "Dashes and unleashes Musou no Hitotachi (7.8 blocks): breaks shields, deals 18.0 lightning dmg (+15% per Resolve stack), heals 4 HP, grants Speed II/Strength I/Resistance for 8s. Strikes summon 10.0-dmg lightning bolts."
                            ),
                            new AbilityEntry(
                                    "Небесная кара (При 5/5 стаках)", "Heavenly Descent (5/5 Sky Stacks)",
                                    "key.raidenshogun.heavenly_descent", "J", "J",
                                    "Требует 5/5 стаков Q", "Requires 5/5 Sky Stacks",
                                    "При накоплении 5/5 стаков Небесной кары взмывает в небо с полным иммунитетом к падению. Повторное нажатие [J] или ПКМ по прицелу обрушивает Райдэн с высоты: 25.0 урона молнией в радиусе 8 бл., пробитие щитов и массовый стан на 3.0с!",
                                    "At 5/5 Sky Stacks, soars skyward with fall immunity. Press [J] or RMB to dive onto the aimed spot for 25.0 lightning dmg across 8 blocks, breaking shields and stunning all foes for 3.0s!"
                            )
                    )
            ),

            // 6. REMIELLE DAN
            new CharacterEntry(
                    "remielle",
                    "Рамиэла Дан", "Remielle Dan",
                    "Рамиэла Дан — Крылья Люмена", "Remielle Dan — Wings of Lumen",
                    "Парные клинки ZZZ • Лунные пикирования и X-удары", "Dual-Wielder • Aerial Dive & X-Slashes",
                    0xFFEA6BE0, true,
                    "remielle:remielle_boss", "charactercodex:textures/entity/remielle_boss.png",
                    "remielle:remielle_helmet", "remielle:remielle_chestplate",
                    "remielle:remielle_leggings", "remielle:remielle_boots",
                    "remielle:moonlight_whisper", "remielle:void_radiance",
                    "Лунное облачение Рамиэлы (34 брони)", "Moonlight Attire Set (34 Armor)",
                    List.of(
                            "Части: Заколка Рамиэлы Дан, Крылатый корсет, Лунная юбка, Алые сапоги.",
                            "Защита: 6 + 10 + 12 + 6 = 34 | Твёрдость: 6.0 | Сопр. отбрасыванию: 0.2 за часть.",
                            "Снижение урона: -10% за часть (-40% при полном комплекте 4/4) + постоянная Скорость I.",
                            "Ремонт: Ядро Люмена. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Remielle Hairpin, Winged Corset, Moon Skirt & Crimson Boots.",
                            "Defense: 6 + 10 + 12 + 6 = 34 | Toughness: 6.0 | Knockback Resist: 0.2 per piece.",
                            "Damage Reduction: -10% per piece (-40% at full 4/4 set) + permanent Speed I.",
                            "Repair: Lumen Core. Enchanting: Mending book only."
                    ),
                    "Шёпот луны и Сияние пустоты (Парные клинки)", "Moonlight Whisper & Void Radiance",
                    List.of(
                            "Урон: 7.0 каждый клинок | Скорость: 2.0 | Прочность: 2500.",
                            "Epic Fight стиль: Парные мечи (Dual Sword — Dancing Edge / Sweeping Edge) с маджентово-голубым шлейфом.",
                            "Парный хват (в обеих руках): через 0.15с после атаки левой рукой автоматически наносится Х-удар на +5.5 урона! Каждые 3 удара срабатывает «Преломление пустоты» (+3.0 маг. урона и +1 Сияние)."
                    ),
                    List.of(
                            "Damage: 7.0 per blade | Speed: 2.0 | Durability: 2500.",
                            "Epic Fight Style: Dual Swords (Dancing Edge) with magenta & cyan trails.",
                            "Dual-wield bonus: automatically chains a left-hand X-slash (+5.5 dmg) 0.15s after main hits! Every 3rd Lumen mark triggers Refraction (+3.0 magic dmg & +1 Radiance)."
                    ),
                    "Отражение Блеска (Ниже 50% HP, 4/4)", "Lumen Contingency (<50% HP, 4/4)",
                    "КД: 45с", "CD: 45s",
                    "При падении здоровья ≤50% с полным комплектом 4/4: очищает станы и дебаффы, даёт щит +4 HP (5с), Скорость II (5с), +1 заряд Сияния, оглушает врагов в 4.2 бл. на 1.0с и обрушивает с неба 3 луча Люмена (по 4.5 маг. урона).",
                    "At <=50% HP with full 4/4 armor: cleanses stuns/debuffs, grants +4 HP shield (5s), Speed II (5s), +1 Radiance stack, stuns nearby foes (4.2 blocks) for 1.0s, and drops 3 sky Lumen pillars (4.5 magic dmg each).",
                    List.of(
                            new AbilityEntry(
                                    "E — Танец Полумесяца", "E — Crescent Step",
                                    "key.remielle.crescent_step", "U / ПКМ", "U / RMB",
                                    "КД: 10с", "CD: 10s",
                                    "Рывок вперёд с полумесячным рассечением (4.5 бл.): наносит 7.5 физ. + 3.0 маг. урона, замедляет врагов (Замедление II на 2с), накапливает или взрывает метки Люмена, лечит +2 HP и даёт +1 заряд Сияния.",
                                    "Crescent lunge forward (4.5 blocks): deals 7.5 phys + 3.0 magic dmg, inflicts Slowness II (2s), builds/detonates Lumen marks, heals +2 HP and grants +1 Radiance."
                            ),
                            new AbilityEntry(
                                    "Q — Блеск Луны", "Q — Luminize Burst",
                                    "key.remielle.luminize_burst", "I / Shift+ПКМ", "I / Shift+RMB",
                                    "КД: 20с | Крылья: 7с", "CD: 20s | Wings: 7s",
                                    "Расходует накопленные заряды Сияния и обрушивает 6 столпов света в радиусе 6.5 бл.: наносит от 8.5 до 14.5 маг. урона (от 0 до 3 зарядов), при ≥2 зарядах замедляет (Замедление II), лечит +3 HP и на 7с даёт Скорость II + лунные столпы (+2.0 урона) при атаках.",
                                    "Consumes Radiance stacks to erupt 6 Lumen pillars (6.5 blocks): deals 8.5–14.5 magic dmg, slows at >=2 stacks, heals +3 HP, and grants 7s Winged Grace (Speed II + +2.0 magic pillar follow-ups)."
                            ),
                            new AbilityEntry(
                                    "Полёт на крыльях → Атака при входе", "Winged Flight -> Entry Impact",
                                    "key.remielle.winged_flight", "O", "O",
                                    "Требует 3/3 Сияния", "Requires 3/3 Radiance",
                                    "При 3/3 Сиянии подбрасывает Рамиэлу в парящий полёт на крыльях (до 3.5с с Плавным падением и иммунитетом к падению). Повторное нажатие [O] или ПКМ запускает пикирование на расстояние до 26 бл.: удар о землю наносит 18.0 физ. + 6.0 маг. урона (24.0!) в радиусе 6 бл., ломает щиты и оглушает врагов на 2.0с.",
                                    "At 3/3 Radiance, launches skyward with Slow Falling & fall immunity (3.5s). Press [O] or RMB to dive up to 26 blocks: ground impact deals 18.0 phys + 6.0 magic dmg (24.0!) across 6 blocks, breaks shields and stuns for 2.0s."
                            )
                    )
            ),

            // 7. RONOVA
            new CharacterEntry(
                    "ronova",
                    "Ронова", "Ronova",
                    "Ронова — Повелительница Смерти", "Ronova — Ruler of Death",
                    "Чистый скиллшот-маг • Ноль ближнего боя", "Pure Skillshot Mage • Zero Melee Attacks",
                    0xFFD62839, true,
                    "ronova:ronova_boss", "charactercodex:textures/entity/ronova_boss.png",
                    "ronova:ronova_helmet", "ronova:ronova_chestplate",
                    "ronova:ronova_leggings", "ronova:ronova_boots",
                    null, null,
                    "Облачение Власти Роновы (34 брони, 4/4 обязателен для магии)", "Ruler of Death Set (34 Armor, 4/4 Required)",
                    List.of(
                            "Части: Вуаль Повелительницы Смерти, Траурное Облачение, Полы Трикветра Туонетар, Сапоги Потустороннего Порога.",
                            "Защита: 6 + 10 + 12 + 6 = 34 | Твёрдость: 6.0 | Сопр. отбрасыванию: 0.2 за часть.",
                            "Снижение урона: -10% за часть (-40% при полном комплекте 4/4). При 4/4 раскрывает за спиной 3D-крылья Алого Ореола!",
                            "Особое правило: все заклинания работают ТОЛЬКО при полном сете 4/4. Удары в ближнем бою полностью отключены.",
                            "Убийство цели в сете 4/4 лечит +6 HP и сокращает все перезарядки заклинаний на 5 секунд.",
                            "Ремонт: Пепел Туонетар. Зачарование: только Починка (Mending)."
                    ),
                    List.of(
                            "Pieces: Veil of Death, Mourning Vestment, Triquetra Skirt & Beyond Threshold Boots.",
                            "Defense: 6 + 10 + 12 + 6 = 34 | Toughness: 6.0 | Knockback Resist: 0.2 per piece.",
                            "Damage Reduction: -10% per piece (-40% at full 4/4 set). Full 4/4 renders 3D Crimson Halo Wings on your back!",
                            "Mage Rule: All spells require full 4/4 armor. Direct melee attacks are completely disabled.",
                            "Killing an enemy with 4/4 set heals +6 HP and refunds 5s on all active spell cooldowns.",
                            "Repair: Tuonetar Ash. Enchanting: Mending book only."
                    ),
                    "Без оружия (Чистый Скиллшот-Маг)", "No Weapon (Pure Skillshot Mage)",
                    List.of(
                            "Ронова принципиально не использует оружие ближнего боя — ЛКМ с любым предметом в руке заблокирован.",
                            "Пустая рука в главной ячейке (или переназначенная клавиша) открывает стрельбу сферами «Искра Ока».",
                            "Epic Fight вес брони: ультралёгкая (Weight 0.5–0.8) для максимальной мобильности и кайтинга."
                    ),
                    List.of(
                            "Ronova never swings melee weapons — melee attacks are blocked while wearing her 4/4 set.",
                            "Attacking with an empty main hand (or bound key) fires aimed Crimson Eye skillshots.",
                            "Epic Fight Weight: ultralight caster armor (0.5-0.8) for peak dodging & kiting."
                    ),
                    "Око Горизонта + Око Отрицания (4/4)", "Eye of the Horizon & Eye of Denial (4/4)",
                    "Отрицание: КД 30с (при ≤40% HP)", "Denial: 30s CD (at <=40% HP)",
                    "• Око Горизонта: дальние точные попадания наносят +20% урона с ≥8 бл. и +30% с ≥14 бл., а добивание раненых целей (≤40% HP) наносит +4.5 маг. урона (КД 3.5с на цель).\n• Око Отрицания: при падении здоровья ≤40% даёт щит +8 HP (6с), Скорость II (3.5с), снимает Иссушение/Замедление/Слабость и отталкивает врагов в радиусе 5.2 бл.",
                    "• Eye of the Horizon: ranged hits deal +20% dmg at >=8m and +30% dmg at >=14m, while damaging foes <=40% HP triggers +4.5 magic execution dmg (3.5s CD).\n• Eye of Denial: at <=40% HP (30s CD), grants +8 Absorption (6s), Speed II (3.5s), cleanses Slow/Wither/Weakness, and blasts foes back 5.2 blocks.",
                    List.of(
                            new AbilityEntry(
                                    "Базовая атака — Искра Ока", "Basic Cast — Eye Spark",
                                    "key.ronova.eye_spark", "ЛКМ (пустая рука)", "LMB (Empty Hand)",
                                    "КД: 0.70с (0.45с в Ульте)", "CD: 0.70s (0.45s in Ult)",
                                    "Выпускает быстрый точный снаряд Ока без автонаводки: 4.5 маг. урона (+бонус дистанции) и +1 метка Приговора (до 3). Накопление 3 меток в стойке «Небесного Ока» вызывает Резонанс Смерти: +6.5 маг. урона, оглушение 0.9с и сокращение перезарядок Навыков 1 и 2 на 2 секунды!",
                                    "Fires a fast, non-homing Crimson Eye bolt dealing 4.5 magic dmg (+distance bonus) and applying 1 Sentence Mark (max 3). Detonating 3 marks during Sky Eye Stance triggers +6.5 dmg, 0.9s stun, and -2s Skill CDs!"
                            ),
                            new AbilityEntry(
                                    "Навык 1 — Пристальный Взор", "Skill 1 — Focused Crimson Gaze",
                                    "key.ronova.crimson_gaze", "[", "[ (Left Bracket)",
                                    "КД: 8с", "CD: 8s",
                                    "Открывает Разлом перед собой и выпускает узкий снайперский луч (0.75 бл.) на 24 блока: 8.5 маг. урона (+бонус дистанции), накладывает 2 метки Приговора, Эрозию (-45% лечения врага на 5с) и даёт стойку «Небесного Ока» на 7с.",
                                    "Opens an Eye Rift and fires a 24-block sniper beam (0.75m wide): 8.5 magic dmg (+distance bonus), 2 Sentence Marks, Erosion (-45% healing for 5s), and 7s Sky Eye Stance."
                            ),
                            new AbilityEntry(
                                    "Навык 2 — Перекрёстный Взор / Сдвиг с Ловушкой", "Skill 2 — Crossfire / Blink Trap",
                                    "key.ronova.watchers_rift", "P", "P",
                                    "КД: 7с", "CD: 7s",
                                    "Обычное нажатие [P]: создаёт 2 боковых Ока, сходящихся крестом в точке на 12 бл. впереди (по 4.5 урона, 9.0 в перекрестье + метки).\nShift + [P]: пространственный рывок на 9 бл. с фазовой неуязвимостью 0.35с, оставляющий позади Багровую Ловушку на 3с (взрыв при приближении врага: 5.5 маг. урона + Замедление III на 2с).",
                                    "Normal [P]: fires 2 flanking Eyes converging in an X 12 blocks ahead (4.5 each -> 9.0 sweetspot).\nShift + [P]: 9-block spatial blink (0.35s evade) leaving a Crimson Eye Trap (3s) that explodes on pursuers for 5.5 magic dmg + Slowness III (2s)."
                            ),
                            new AbilityEntry(
                                    "Ульта — Небесный Суд", "Ult — Celestial Judgment",
                                    "key.ronova.death_edict", "]", "] (Right Bracket)",
                                    "КД: 20с", "CD: 20s",
                                    "Открывает гигантское Небесное Око в точке прицела (до 22 бл.). Через 0.55с обрушивает суд: эпицентр (≤2.6 бл.) получает 14.0 + 2.5×Метки (до 21.5!) маг. урона и стан 1.6с; край (до 5.5 бл.) получает 8.0 урона и Замедление II. Даёт 6с «Власти Тени» (Скорость I и ускорение Искры Ока до 0.45с).",
                                    "Summons a giant Sky Eye overhead up to 22 blocks away (0.55s warning): epicenter (<=2.6m) takes 14.0 + 2.5*Marks (up to 21.5!) magic dmg + 1.6s stun; outer ring (5.5m) takes 8.0 dmg + Slowness II. Grants 6s rapid-fire LMB (0.45s CD) + Speed I."
                            )
                    )
            )
    );

    private CodexData() {}
}
