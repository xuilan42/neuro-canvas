# NeuroCanvas Client — план функций и анти-детекта

Документ на стадии проектирования, кода пока нет. Описывает каталог модулей (41 шт.)
и подход к тому, как модули не должны выглядеть «как чит» для серверных проверок и
записей (replay / anticheat logs).

Цели: всё живёт в существующей структуре `Category -> Module -> Setting` из
`src/26.2/java/com/example/neurocanvas/port/core/`, по умолчанию выключено, тумблеры
в GUI. Сервер «Сервер Ларпера» в работу не входит и не тестируется.

---

## 1. Каталог функций

### Combat (1–10)

1. **KillAura** — авто-атака ближайшего таргета. Настройки: radius (3.0–6.0), CPS
   (min/max), target mode (nearest / lowest HP / looking / angle), swing
   (legit/switch), only players, ignore invisible, rotate speed, visible-only check,
   ротация (см. раздел 3.1).
2. **AimAssist** — плавное доведение камеры без авто-удара. FOV, strength (%),
   smoothness, vertical/horizontal множители, target priority, hitbox/глаз,
   mouse-only режим.
3. **AutoClicker** — клик по удержанию ЛКМ/ПКМ. CPS min/max, независимые кнопки,
   jitter, break-blocks, только когда цель видна.
4. **Criticals** — крит без прыжка. mode (packet / jump / legit), packet rate,
   debug toggle.
5. **Velocity** — редирект/уменьшение отбрасывания. horizontal (%), vertical (%),
   reduction mode (percent / reverse / cancel), only-players, хитбокс-проверка, debug.
6. **Reach** — увеличение дистанции атаки. reach_distance (3.0–6.0), entity-фильтр,
   only-in-FOV, шейп активации (linear/ease), связка с kill-aura.
7. **CrystalAura** — авто-постановка/взрыв кристаллов энда. place/break toggles,
   радиус (4–6), CPS, only-players, self-damage limit (%), face-placement check.
8. **AnchorAura** — respawn anchor. charge-delay, explode-delay, только в Overworld,
   target-mode, impact warning.
9. **Surround / SelfTrap** — обкладка себя/таргета обсидианом. mode
   (surround / anti-surround), block-delay, place-rotations, triggered mode,
   block-filter.
10. **AntiTotem / AutoTotem** — авто-тотем в оффхенд. heal-mode (on-damage / always),
    threshold health, search-in-inventory, delay, sneak-хоткеи.

### Combat, дополнение (11–18)

11. **AntiKnockback / AntiHunger** — блокировка отбрасывания и голода. как в Velocity
    + food points, только в движении, packet-mode.
12. **AutoSword / AutoArmor** — авто выбор лучшего меча/брони. приоритет энчантов,
    keep-уровни, auto-equip из инвентаря, только при ударе/nearby-target.
13. **Slowdown / Pace** — замедление CPS до попадания в окно. CPS-ceiling,
    burst-window, только при ударе, dump-on-kill.
14. **BlockESP / OreESP** — подсветка руды/блоков. block-filter, 3D box, tracer
    к ней, render-distance, chunk-scan rate, только новые скопления.

### Movement (19–28)

19. **Fly** — полёт. mode (vanilla / packet / glide), speed, vertical speed,
    anti-kick, toggle-key, only-in-air, bypass-совместимость.
20. **Speed** — ускорение передвижения. mode (strafe / sprint / legit),
    multiplier (1.2–3.0), timer multiplier, only-on-ground, bypass level.
21. **Sprint / AutoSprint** — постоянный спринт. всегда-on, только вперёд, в воде,
    toggle.
22. **Step / NoSlow** — подъём на блоки выше 0.5 и отсутствие замедления при еде,
    щите, воде. step-height (1.0–2.0), slow-mode (packet/cancel/none) отдельно для
    воды, food, shield.
23. **Timer** — скорость тиков клиента. multiplier (0.5–5.0), проверка против
    серверного TPS, отдельно бой/движение, деактивация при открытом инвентаре.
24. **Scaffold / Tower** — авто-установка блоков под себя/вперёд. rotation
    (silent/visible), swing, block-filter, edge-only, tower mode, gravity-check.
25. **ElytraExploit / ElytraFly** — выжимка из элитры. mode (boost/glide/packet),
    max-speed, pitch-lock, auto-firework, только когда надето, TPS-safe.
26. **AirJump / NoFall** — прыжки в воздухе и отмена fall damage. jump-tick,
    only-while-falling, damage-negate mode (packet/legit).
27. **Spider / Clamber** — лазание по стенам/блокам. climb-speed, mode
    (vanilla/packet), only-on-ground-check, toggle.
28. **EntitySpeed / BoatFly / MinecartSpeed** — ускорение транспорта. multiplier,
    vertical-кламп, только водитель, water/land mode.
29. **VClip / Blink** — телепорт-вспышка и буферизация пакетов. distance,
    blink-duration, cancel-on-damage, sync-on-toggle.

### Render (30–38)

30. **ESP** — подсветка сущностей. box (fill/outline), tracer (head/feet/raw),
    render distance, entity filter (players/mobs/items), цвет по типу, health-bar,
    name, distance-text, friend support.
31. **Tracers** — линии к сущностям. origin (eyes/feet), target-color, width,
    только видимая часть экрана, enemy/team/non-player фильтры.
32. **NameTags** — имена/HP/дистанция над головой. font-size, показывать HP,
    armor, ping, distance, background, colors by relation, max distance.
33. **HUD-инфо-оверлей** — расширение существующей статус-карточки. компоненты
    (coords/biome/fps/speed/items/armor/target-info), layout drag/drop (уже есть
    `HudLayout`), прозрачность, масштаб, только в выживании.
34. **ArrayList** — список включённых модулей. position (4 угла), sort
    (alphabetical/length), bg, rainbow/animation, показ keybinds, только enabled.
35. **Chams / Glow** — подсветка моделей игроков. color, mode (glow/flat/textured),
    distance, only-visible-check, enemy/team фильтры, через стены.
36. **FreeCam** — свободная камера от тела. speed, fov-boost, изолированный render,
    seconds, только при смерти/чужой камере.
37. **XRay** — сквозной просмотр блоков. block-filter, opacity, обновление chunks,
    toggle-key с мгновенным возвратом ванили.
38. **ItemESP / ProjectileESP** — подсветка предметов и стрел/жемчужин. type-filter,
    tracer, distance, только движущиеся, hide-visible.

### Misc (39–41, плюс изначальные)

39. **FullBright** — максимальная яркость. mode (gamma / shader), level (1.0–15),
    toggle-key, ambient override, nightvision fallback.
40. **AutoTool** — выбор лучшего инструмента под блок. mode (instant / smart),
    durability limit, exclude-enchant фильтр, не ломать пока нет голода, toggle-key.
41. **ChestStealer / InventoryManager** — быстрый сбор из сундуков и сортировка
    инвентаря. delay per-slot, filter list, hold-key (shift), sort mode
    (stack/type/priority), loot-only, auto-close.
42. **AntiAFK** — имитация активности. tick-интервал, режим
    (rotate/swing/walk-block), рандом, временный timeout, debug-log.
43. **AutoEat / AutoPot** — авто-еда и авто-зелья. health-threshold,
    hunger-threshold, potion-фильтр, слот, тайминг, только когда safe (не в бою).
44. **PacketLogger / DevTools** — отладка трафика. output-file, enable/disable on
    packet type, pretty-format, фильтр по классу.
45. **ShulkerTooltip** — содержимое шалкера в тултипе. только когда держишь, формат
    list/formatted, max-строк, скрывать при NPC.
46. **AntiBot** — фильтр целей: не даёт KillAura/AimAssist/любому `TargetSelector`
    брать сущности-ловушки, которые сервер подкидывает, когда подозревает киллауру
    (боты-подсадки за спиной, инвиз/мирные сущности). Настройки: `enabled`,
    `threshold` (0–100), `signalWeights[]` (вес каждого сигнала), `removeFromTargets`
    (исключать из TargetSelector, а не телепортировать), `notify` (HUD «bot
    detected: <name>»), `debugLog` (причины в PacketLogger), `friends` (StringList),
    `seenTimeout` (тиков), `minLifetimeTicks`, `ignoreAlreadyAimed`,
    `suspicionCheckDelay` (1–3 тика до ротации/удара).
    Сигналы: `spawnDistance > renderDistance` / вне FOV; нет `deltaPos` за тики
    (стоит); телепортация; нет ванильных `player_tracking`/`player_info`-апдейтов;
    паттерн имени (NPC-префикс, пустое); `deltaPos ≈ 0` N тиков; не смотрит на тебя;
    нет экипировки/HP как у игрока; `appearedDuringCombat`; `isInvisible` с
    хитбоксом; `noCollision`/неверный `onGround`; не ест/не крадётся по-ванильному;
    `lifetime < minLifetimeTicks`; `speed` выше ванильного. Доверие снимает
    подозрение: `friends`, `seenBefore` (уже видел в обычной игре до `seenTimeout`).
    Никогда не атаковать `score >= threshold`; ботов не показывать в ESP/трассерах;
    `TargetSelector` предпочитает `seenBefore`/friends перед `nearest`.
47. **NeuroAura** — «обучающаяся» боевая аура: сначала записывает, как ты дерёшься
    (фазы кликов/задержки, ритм доводки камеры, приоритет целей, частоту прыжков и
    отходов), строит статистическую модель твоего стиля и затем в бою
    проигрывает её вариациями — новый бой выглядит как тот же человек, а не как
    ровный авто-кликер. Настройки: `learning` (on/off — запись образцов),
    `sampleCount` / `learningTime` (минимум тиков для включения),
    `modelType` (histogram / Markov / sparkline), `confidence` (0–100 — ниже
    порога модуль только наблюдает, не вмешивается), `variation` (σ-коэффициент
    разброса от образца), `cpsCurve` (повтор кривой CPS из записи, а не среднего),
    `rhythmPhase` (синхронизация по фазе кликов), `rotationProfile` (скорость/
    smoothness/jitter берутся из записи, а не из пресета `RotationController`),
    `targetPref` (какие по типу/дистанции цели ты выбирал), `jumpPattern`
    (частота кролит-прыжков), `zoning` (дистанция, которую ты обычно держишь),
    `blend` (0–1 — сколько «своих» данных подмешивается), `stressAdapt` (у
    низкого HP модуль не меняет стиль, а замедляется как ты), `debugPlot`
    (график записанных vs воспроизведённых интервалов в PacketLogger).
    Принципиально: это надстройка над KillAura/AimAssist/Criticals — не отдельная
    атака, а источник параметров и таймингов; без накопленных данных
    `confidence < порога` модуль выключен и бой идёт ванильно. Хранить профиль в
    `ConfigManager` (JSON) привязанным к нику/серверу, не смешивать сервера.
    Риск: P + S — если «обучение» переедет на чужой стиль, это заметно; поэтому
    `confidence` порог, `variation` ≥ 0.2 и валидация интервалов (stddev ≠ 0).

(Итого по текущей нумерации: 47 строк, из них 43 уникальные фичи — часть строк
объединяет родственные под-режимы; при реализации один `Module` может нести
несколько режимов.)

---

## 2. Общая архитектура под это

| Слой | Что |
|---|---|
| `Module` | id, name, category, enabled, keybind, список `Setting` |
| `Category` | Combat / Movement / Render / Misc (расширение существующего enum) |
| `Setting` | `BoolSetting`, `IntSetting`, `DoubleSetting` (min/max/step), `EnumSetting`, `KeybindSetting`, `StringListSetting` |
| `EventBus` | события `ClientTick`, `RenderWorld`, `RenderHud`, `PacketSend/Receive`, `KeyInput`; модули подписываются при включении |
| `KeybindManager` | toggle-key на модуль + prefix для открытия GUI |
| `ConfigManager` | JSON-персист (`enabled` + все settings) по имени модуля, автосейв при изменении |

Порядок реализации:

1. **Core**: `EventBus`, `KeybindManager`, `ConfigManager`, новые типы `Setting`.
2. **Wave 1 (без пакетов, низкий риск)**: FullBright, ESP, Tracers, NameTags,
   HUD-инфо, ArrayList, AutoSprint.
3. **Wave 2 (клиентские/движенческие)**: AutoClicker, AimAssist, Crit, Velocity,
   Reach, Fly, Speed, Timer, Step/NoSlow, AntiAFK, AutoEat.
4. **Wave 3 (тяжёлые)**: KillAura, CrystalAura, AnchorAura, Surround, Scaffold,
   Elytra, Blink/VClip, Chams/FreeCam/XRay, ChestStealer.

---

## 3. Анти-детект: как функции не должны палиться

Главная мысль: «не детектится» — это не одна галочка, а набор свойств, которые
делают поведение похожим на ванильного игрока при анализе пакетов, реплеев и
статистики. Для каждой функции нужен профиль поведения: **что она отправляет
(пакеты), как часто, как быстро и с какой ротацией/таймингом**. Дальше — общие
механизмы, которые эти профили включают.

### 3.1 Ротация (rotation) — настраиваемая, ключевая часть

Нужен единый `RotationController`, которым пользуются KillAura, AimAssist,
Scaffold, CrystalAura, Surround и т.д. Настройки (на модуль, с пресетами):

- **Режим**: `off` (ванильная мышь), `silent` (пакеты `player_rotation` идут
  серверу, на экране камера не дёргается), `visible` (реально двигает камеру клиента).
- **Скорость доведения**: `maxYawSpeed` / `maxPitchSpeed` ( градусы/тик, напр.
  25–60°/tick), `smoothness` (0–1, кривая ease-out), `acceleration` (start/stop
  ramp), а не мгновенный снап.
- **Ограничения**: `fovLimit` (°), `maxPitch` (±89.9°), запрет дёргать камеру,
  если игрок сам двигает мышь (`humanOverrideWindow` мс после ввода).
- **Микродрожание**: `jitterYaw`/`jitterPitch` (±0.02–0.3°) и `jitterFreq`, чтобы
  линия прицела не была идеально прямой.
- **Реакция на цель**: включать доведение только когда цель в зоне/на спавне;
  `firstHitDelay` мс с момента появления цели; `lossOfTargetDecay` (не более N
  тиков без цели до возврата к ванильному углу).
- **Пресеты**: `legit` (медленно, малый FOV, большой humanOverride), `balanced`,
  `blatant` (быстро, FOV широкий). Прессты переключают сразу набор полей.
- **Записываемые сигнатуры**: в логе/конфиге можно посмотреть текущие yaw/pitch-дельты
  за тик — это помогает сверять, что дельты в пределах человеческого диапазона.

Почему это важно: анти-читы ищут именно (а) мгновенные скачки угла (>30–60°/tick),
(б) «идеальный» прицел с нулевой дисперсией, (в) постоянный угол, привязанный к
цели, (г) ротацию, которая не коррелирует с движением мыши. Настраиваемая ротация
с ограничениями скорости, humanOverride и jitter убирает все четыре пункта.

### 3.2 Тайминги и человекоподобие

- **CPS/time-based модули** (AutoClicker, KillAura, CrystalAura): распределение
  интервалов не равномерное, а с случайным jitter (например, нормальное/Gaussian
  вокруг CPP; CPS min/max + burst-окно). Никаких «ровно 10 CPS».
- **Первая реакция** на новую цель: задержка `reactionDelay` 80–250 мс (в диапазоне
  человеческого времени реакции и ping-корректированная).
- **Переключение целей**: cooldown между таргетами; плавное доведение, а не
  перескок; не атаковать цель, которая ещё не попалась в FOV.
- **Периодические «простоя»**: модули сами иногда пропускают тик (chance ~5–15%),
  чтобы не быть абсолютно регулярными.
- **Пакеты**: не слать лишние `player_rotation` каждый тик — слать только когда
  угол действительно меняется; не дублировать ванильный `player_input`/`player_pos`.
  Сохранять порядок и частоту относительно ванильных пакетов (20 tps).

### 3.3 Валидация против сервера (sanctioned-пакеты)

- **Reach**: перед атакой проверять, что дистанция ≤ `reach_distance` и что цель
  в пределах хитбокса + look-направления; никаких «атак сквозь стену» без
  `visible-only`. Слать один и тот же пакет `player_attack`, не дублировать.
- **Fly/Speed/Step**: проверять позицию по `player_pos` и не слать > X блоков/тик;
  «анти-кик» на гравитацию: если сервер вернул `player_position` на землю — не
  спамить `player_abilities`; ванильная гравитация должна оставаться включённой,
  если сервер включает его обратно.
- **Velocity/AntiKnockback**: изменять только `player_velocity` в пределах
  разумного (не 100% отмена с первого раза), учитывать `only-players` — не трогать
  взрывы/урон от мобов, если не нужно.
- **Timer**: multiplier ≤ 1.5–2.0 по дефолту и автоматическое отключение при
  появлении признаков лага (длинные `player_time` интервалы) — это бьёт по TPS и
  легко видно в логах.
- **Inventory/ChestStealer**: задержка между кликами по слотам (≥ 80 мс) и
  порядок слотов как у человека (сверху вниз, не по хешу), иначе это мгновенный
  `click_window`-дамп.

### 3.4 Что совсем не делать (даже в «экспериментальном» режиме)

- Нет бесконечной скорости/телепорта без проверки и без лимита.
- Нет отключения ванильных проверок, если сервер их требует (position/abilities).
- Нет атак целей, невидимых в FOV, без опции `visible-only`.
- Нет «снап-комнаты» (все модули срабатывают одновременно одним кадром) —
  рандомизировать фазы.
- В `ConfigManager` записывать, какие модули активны, но не обфусцировать имена
  пакетов/поля, чтобы это читалось как обычный клиентский мод.

### 3.5 Как это проверить

1. **Пакетный дамп**: PacketLogger/DevTools (модуль 39) в отдельном логе — выписать
   `s2c`/`c2s` за сессию и глазами сверить: частота и дельты углов не
   «робатные» (нет одинаковых значений подряд, нет 0-дисперсии).
2. **Снятие координат**: включить Fly/Speed на локальном мире и записать дельты
   позиции за тик; максимум должен быть ниже порога анти-чита.
3. **Replay-проверка**: если игра/сервер умеет реплей — просмотреть, как двигается
   камера (не должно быть видно «прилипания» к таргету).
4. **По умолчанию всё «legit-пресет»**: дефолты в `Setting` — человеческие, а не
   «максимальные»; blatant-профиль только явным выбором.
5. **Unit-тесты на RotationController**: проверить, что `deltaYaw` ≤ maxSpeed и
   `deltaPitch` ≤ maxSpeed, что humanOverride работает, и что ванильный угол
   возвращается через `lossOfTargetDecay`.

---

## 4. Профили анти-детекта по каждой функции


Ниже — что каждый модуль шлёт/меняет на проводе (или в клиентском состоянии) и
какие настройки делают это поведение человеческим. Типы рисков:

- **P** — пакетный (видно серверу/анти-читу в трафике/реплее).
- **C** — клиентский (только у тебя на экране; серверу почти не видно, но рендер и
  FPS — тоже сигнатура «читы» в некоторых средах).
- **S** — серверная логика / статистика (время реакции, порядок клика, K/D, TPS).

Общий принцип для всех P-модулей: включать «человеческую» задержку, лимит
изменения в тик и простоя; дефолт — legit-пресет; активные модули не должны
срабатывать одним кадром (рандомизировать фазы).

### 4.1 Combat

- **1. KillAura** — P + S. Главные риски: угол-привязка к цели, макс. CPS, атака
  сквозь стены. Настройки анти-детекта:
  `rotation` из `RotationController` (silent + maxYawSpeed/smoothness/jitter +
  humanOverride), `reactionDelay` 80–250 мс (с поправкой на ping),
  `visibleOnly` по умолчанию true, `cps = Gaussian(7–11)` с burst-окном, а не
  ровный 10, `targetSwitchCooldown` (не ретаргетить чаще чем раз в 200–400 мс),
  `missChance` 5–10% (пропуск тика), `reach` внутри `reach_distance` и только
  в пределах хитбокса + FOV. Rotation записывать в сигнатуры лога для сверки.
- **2. AimAssist** — P (только если silent). Как 3.1: `strength` (%) и `smoothness`
  в legit-пресете по умолчанию умеренные (25–40% / 0.6–0.8), `maxYawSpeed` ≤ 45°/tick,
  `humanOverride` ≥ 250 мс, `fovLimit` 60–120°. Не включать доведение, если цель
  ещё не в FOV или ушла. Отключать `pitch`-доведение при почти вертикальном взгляде.
  Валидация: `deltaYaw`/`deltaPitch` за тик — в человеческом диапазоне (тест в 3.5).
- **3. AutoClicker** — P + S. Ровный CPS — сигнатура. CPS min/max + Gaussian jitter
  (например, 8–12 CPS, σ≈1.5), `burstWindow` с паузами, `startDelay` ~100–200 мс
  после нажатия кнопки, `holdLimit` (не кликать дольше N секунд без отпускания).
  Не кликать, если впереди блок/сущность, если `breakBlocks` не нужен;
  `onlyWhenVisible`.
- **4. Criticals** — P. packet-режим слать `player_position` с «невидимым» подъёмом
  + сбросом на 0.0001 — сервер может заметить двойную позицию; чаще использовать
  `jump`-режим (ванильный прыжок) как дефолт. `packetRate` ограничен (не каждый
  удар), `onlyWhileFalling` и `checkGround` — не отправлять крит, когда под ногами
  блок. Валидация: количество position-пакетов/тик ≤ ванильного.
- **5. Velocity** — P. Не отменять 100% на каждом ударе: `horizontal` по умолчанию
  40–60%, `vertical` 0–30% (или keep), `onlyPlayers`, `applyProbability` 60–80%;
  распределение reduction по времени, а не всегда одно значение. Не менять velocity
  от взрывов/мобов, если модуль не включён на них. Debug — контроль `reduction`.
- **6. Reach** — P. `reach_distance` по умолчанию 3.2–3.6 (ближе к ванильным 3.0),
  `ease`-шейп: активация с ростом по мере приближения; `onlyInFOV` и
  `visibleOnly` — обязательны; не атаковать цель, если расстояние > reach +
  хитбокс. Атака — одним пакетом, без дублей; проверка `attackCooldown`.
- **7. CrystalAura** — P + S. `placeCps`/`breakCps` с Gaussian jitter, `delay`
  между постановкой и взрывом 100–300 мс (человеческий), `selfDamageLimit` ≤ 6–8 HP
  (не 0), `onlyPlayers`, `facePlace` только когда цель в радиусе ≤ 3.5,
  `rotation` через `RotationController` для `interact`/постановки. Не ставить
  кристалл, если по формуле урона себе будет ≤ порога; не спамить `interact`.
- **8. AnchorAura** — P + S. `chargeDelay` 300–600 мс и `explodeDelay` 200–400 мс
  (не мгновенно), только Overworld, `impactWarning` и `selfDamageLimit`,
  `onlyPlayers` — как CrystalAura. Ротация/пакеты `use_item` с задержкой.
- **9. Surround / SelfTrap** — P. `blockDelay` 50–120 мс между установками,
  `placeRotations` через контроллер (silent), `triggered`-режим (только когда по тебе
  бьют/цель рядом), `blockFilter` — только обсидиан/чернильный/андезит, не ставить
  «в никуда» и проверять коллизию; не дублировать `player_block_placement` по
  одному и тому же месту. Ограничение — `maxBlocksPerTick` = 1.
- **10. AntiTotem / AutoTotem** — P + S. `delay` 150–400 мс (не 0), `onDamage` вместо
  `always` по умолчанию, `thresholdHealth` 4–6 HP, поиск в инвентаре — один клик на
  слот с человеческой задержкой; `sneakHotkeys` не спамить; при `always` — следить,
  чтобы не было постоянного пересчитывания хотбара.
- **11. AntiKnockback / AntiHunger** — P. AntiHunger: `foodPoints`-трейд только когда
  действительно идёт спринт/прыжки, `packetMode` с редкими пропусками;
  AntiKnockback — как Velocity (не 100% cancel, `applyProbability`). Не включать
  на взрывы/мобов по умолчанию.
- **12. AutoSword / AutoArmor** — P + S. Только при `nearbyTarget`/`при ударе`, а не
  постоянно; `hotbarSwitchDelay` 150–300 мс, один `held_item_change` на слот;
  `keepLevels` — не «лучший всегда», а разумный приоритет энчантов (например,
  Sharpness > Knockback > Fire Aspect); не переключать при открытом инвентаре, если
  это не нужно.
- **13. Slowdown / Pace** — P + S. `cpsCeiling` ≤ 8–9, `burstWindow` 500–1500 мс,
  `onlyWhileHitting`; остановка при получении урона/смерти (dump-on-kill) —
  естественное завершение боя.
- **14. BlockESP / OreESP** — C. Пакетный риск низкий (рендер); риск высокий
  **человеческий**: видно в реплее как «блоки сквозь стены». `renderDistance` не
  больше ванильного, `3DBox` выключен по умолчанию, `tracer` выключен, `chunkScanRate`
  низкий (не 20 чанков/тик); включать только на запрос (toggle-key) для разведки.

### 4.1b Render и Misc (каталог 30–45)

Каталог в разделе 1 после Combat-расширения ушёл сразу в 19–29 (Movement) и
30–45 (Render/Misc); здесь разбираю Render/Misc одной группой, чтобы не было
дырок в нумерации профилей.

**Render (30–38):**

- **30. ESP** — C. Риск заметности в реплее/шаринге экрана: `renderDistance` не
  больше ванильного; `box`/`tracer` по умолчанию выключены для чужих; не рисовать
  оверлей на `fullscreen` без фокуса; `visibleOnly`-фильтр для «тихих» профилей.
- **31. Tracers** — C. `width` 1–2px, `onlyWhenVisibleOnScreen`, цвета по типу,
  не всё красным.
- **32. NameTags** — C. `maxDistance` ≤ 64, ванильный `fontSize`, `ping` — опция,
  не по умолчанию.
- **33. HUD-инфо** — C. `HudLayout` drag/drop, `onlyInSurvival`, нейтральная
  прозрачность и `scale`; `target-info` только при включённом ESP.
- **34. ArrayList** — C. `sort` alphabetical, `rainbow/animation` off,
  `showKeybinds` off, `enabledOnly`, сворачивание по закрытому GUI.
- **35. Chams / Glow** — C. `mode=glow`, `throughWalls` off в тихом профиле,
  фильтры enemy/team, не применять к своей модели.
- **36. FreeCam** — C. `speed` 0.5–1× креатива, `fovBoost` ≤ 5°, `seconds` ≤ 30–60,
  только по toggle, `isolatedRender` off.
- **37. XRay** — C. `opacity` 0.3–0.5, маленький `blockFilter`, `chunkRefresh` раз
  при включении, toggle-key возврата; не держать включённым между сессиями.
- **38. ItemESP / ProjectileESP** — C. `typeFilter` узкий, `tracer` off, `distance`
  ≤ 32, `hideVisible` true.

**Misc (39–45):**

- **39. FullBright** — C. `mode=gamma`, `level` 1.0–10, `ambientOverride` и
  `nightvisionFallback` только при необходимости, toggle-key.
- **40. AutoTool** — P. `mode=smart` (переключение при атаке блока), `durabilityLimit`,
  `excludeEnchant`, задержка 100–200 мс, не в бою.
- **41. ChestStealer / InventoryManager** — P. `delayPerSlot` 80–150 мс, порядок
  `slot` сверху вниз, `lootOnly`, `autoClose` 50–150 мс после пустоты, hold-key shift.
- **42. AntiAFK** — P + S. `tickInterval` 800–1500 мс, режимы rotate/swing/walk-block
  с рандомом, `timeout` перед авто-стартом, осмысленные паттерны, `debugLog`.
- **43. AutoEat / AutoPot** — P + S. `healthThreshold` 6–8 HP, `hungerThreshold`
  16–18, `safeOnly` по умолчанию true, фиксированный слот, `timing` 150–300 мс.
- **44. PacketLogger / DevTools** — dev, не отправляется; отдельный `outputFile`,
  фильтр по классу, не держать включённым в игре.
- **45. ShulkerTooltip** — C. Только при удержании, `maxLines` ≤ 8, без лишнего NBT
  в рендере, скрывать при NPC/креативе.
- **46. AntiBot** — P + C (фильтр целей, сам пакетов не шлёт). Риск: если фильтр
  ошибается, киллаура бьёт бота-ловушку — это и есть детект. Поэтому:
  `threshold` с запасом (сумма весов — только явные сигналы), `suspicionCheckDelay`
  1–3 тика перед ротацией/ударом по новой цели, `removeFromTargets` (исключать из
  `TargetSelector`), `ignoreAlreadyAimed` (не бросать выбранную цель на полпути),
  `notify`/`debugLog` — видеть решения. Ботов не рисовать в ESP/трассерах (C-утечка
  фильтра). Доверие: `friends`, `seenBefore` до `seenTimeout`. Валидация:
  юнит-тест `AntiBot.score` на моках (бот/игрок/друг) — пропускается только игрок;
  в `PacketLogger` для каждого `player_attack` писать `filtered`/score/сигналы.
- **47. NeuroAura** — надстройка над KillAura/AimAssist/Criticals (P + S). Сама
  не атакует: собирает образцы твоей боевой манеры и подставляет параметры темпа,
  ротации и приоритета целей. Анти-детект: `confidence`-порог — без накопленных
  данных модуль только пишет и не вмешивается; `variation` σ ≥ 0.2 (не идеальный
  повтор); `cpsCurve` из гистограммы, а не среднее; `rhythmPhase` не синхронизирует
  клики «в ноль»; `rotationProfile` берёт jitter/smoothness из записи и имеет
  потолок `maxYawSpeed`; `stressAdapt` — при низком HP не «комбо-режим», а
  обычная твоя манера. Профиль привязан к нику/серверу в `ConfigManager`, не
  смешивать сервера; `debugPlot` в PacketLogger для сверки записанных и
  воспроизведённых интервалов (stddev ≠ 0, нет повторов без разброса).
  Риск: если модель «переучится» на чужой стиль/образец — палится; поэтому
  `blend` и минимум тиков обучения, и проверка на моках: для случайного образца
  воспроизведённые интервалы должны попадать в его распределение, а не в нулевой
  разброс.

### 4.2 Movement

- **19. Fly** — P. Главный риск — дельты `player_pos`/`player_abilities`. Дефолт
  `mode=glide` (использует ванильную физику элитры/прыжков), `speed` ≤ 1.2× ванильной
  гравитации-нейтрального полёта; ванильную гравитацию не выключать принудительно;
  `antiKick` — если сервер дал `player_position` обратно на землю, не спорить с ним
  (сброс position, а не повторный `player_abilities`). `onlyInAir`, проверка на
  коллизию. Валидация: макс. `deltaPos/tick` < порога анти-чита.
- **20. Speed** — P. `mode=legit` по умолчанию (только sprint-jump / strafe-нюансы
  ванильной механики), `multiplier` ≤ 1.4–1.6 (не 3.0), `onlyOnGround`, `timer` не
  включать одновременно. Анти-кик: если твоё `player_pos` отрезается — не
  компенсировать, а откатить. Дефолт: выключено. Валидация: max `deltaPos/tick` по
  скорости ванильного спринта + 1.5×.
- **21. Sprint / AutoSprint** — P. Минимальный риск, но: `sprint` пакет
  (`player_input`) не слать каждый тик повторно — только при изменении; `лежит в
  воде` — не спринтовать (water-флаг выкл по умолчанию); не включать при еде/щите.
- **22. Step / NoSlow** — P. `stepHeight` ≤ 1.0–1.25 (не 2.0); `slowMode=packet`
  (редирект `player_pos` на микрошаг), `cancel` — только для еды/щита, не для воды;
  не применять при `on-ground=false`. Проверять коллизию — не шагать сквозь блок.
- **23. Timer** — P. `multiplier` дефолт ≤ 1.2, максимум в legit-пресете 1.5;
  авто-отключение при признаках лага (интервал `player_time` > 100 мс); отдельные
  множители для боя/движения по умолчанию равны. Не включать при открытом
  инвентаре. Валидация: серверная частота тиков/клиентская — в пределах 20±10%.
- **24. Scaffold / Tower** — P. `rotation` — silent через контроллер с
  `maxYawSpeed`; `swing` — не каждый тик, а по факту установки; `blockFilter`;
  `edgeOnly` + `gravityCheck` — не ставить, если не на краю/висишь; `maxBlocksPerTick=1`;
  не ставить под себя, если это убьёт (не спамить в кожу). Tower — только по
  нажатию, не автоматически в бою.
- **25. ElytraExploit / ElytraFly** — P. `mode=boost` по умолчанию с ограничением
  `maxSpeed` до ванильной + 10–20%; `pitchLock` через `RotationController`;
  `autoFirework` — задержка 500–1000 мс; `tpsSafe` — автопауза при лагах; только
  когда элитра реально надета и в воздухе.
- **26. AirJump / NoFall** — P. `jumpTick` с паузой (не спамить каждый тик);
  `onlyWhileFalling`; `damageNegate` — дефолт `legit` (сброс падения по гравитации),
  `packet` — только по запросу; не отменять урон, если приземление в воду/на сено.
- **27. Spider / Clamber** — P. `climbSpeed` ≤ 0.2–0.3 блока/тик (не телепорт),
  `mode=vanilla`, `onlyOnGroundCheck` — не лезть по воздуху; проверка стены
  (коллизия) перед шагом.
- **28. EntitySpeed / BoatFly / MinecartSpeed** — P. `multiplier` ≤ 1.5–2.0; только
  когда реально едешь (`в водителе`); `verticalClamp` ≤ 0.5; water/land раздельно;
  не включать в лодке без пассажира.
- **29. VClip / Blink** — P. VClip: `distance` ≤ 1–2 блока и только по toggle, не
  авто; проверять, что не застрянешь в блоке. Blink: `blinkDuration` ≤ 1.5–2 с,
  `cancelOnDamage` — true, `syncOnToggle` — true (буфер сбрасывается при выключении).

### 4.5 Сводка по риску

| Риск | Модули | Что даёт «человечность» |
|---|---|---|
| Высокий P/S | KillAura, CrystalAura, AnchorAura, Surround, Scaffold, Fly, Speed, Timer, Reach, Velocity, ChestStealer | ротация + reactionDelay + jitter + лимит дельт/тик + probability/простоя |
| Средний P | AutoClicker, Criticals, AntiTotem, AutoSword, AutoArmor, Step/NoSlow, Elytra, AirJump, Spider, EntitySpeed, VClip/Blink, AutoTool, AutoEat, AntiAFK, AntiHunger, AntiBot, NeuroAura | задержки, порядок пакетов, лимиты, не «всегда/макс»; NeuroAura — confidence-порог, variation ≥ 0.2, стиль из своих записей |
| Низкий P | AutoSprint, NoFall(legit), AntiKnockback (с prob), BlockESP/OreESP (рендер) | не дублировать ванильные пакеты; рендер ограничен ванильным радиусом |
| Только C | ESP, Tracers, NameTags, HUD-инфо, ArrayList, Chams, FreeCam, XRay, ItemESP, FullBright, ShulkerTooltip, PacketLogger/DevTools | скромные дефолты, toggle-key, не оставлять включённым |

**Ключевые общие настройки, которые дают основную «человечность» у большинства
P-модулей:**

- `rotation` — `mode: off / silent / visible`, `maxYawSpeed` / `maxPitchSpeed`
  (°/тик), `smoothness` (0–1), `acceleration` (ramp), `fovLimit`, `maxPitch`,
  `jitterYaw ±0.02–0.3°`, `jitterFreq`, `humanOverrideWindow` (мс после движения
  мыши), `reactionDelay` (80–250 мс), `lossOfTargetDecay` (тиков), пресеты
  `legit / balanced / blatant`.
- `timing` — `cpsMin/cpsMax` с Gaussian jitter, `burstWindow`, `startDelay`,
  `holdLimit`, `missChance` 5–10%, `targetSwitchCooldown`, `applyProbability`.
- `limits` — `maxDeltaPosPerTick`, `maxBlocksPerTick`, `maxCps`, `durabilityLimit`,
  `onlyInFOV`, `visibleOnly`, `onlyInAir`, `onlyOnGround`, `safetyCheck`.
- `packetHygiene` — не дублировать ванильные `player_input`/`player_pos`/`interact`,
  слать только при реальном изменении, порядок относительно ванильных (20 tps),
  не слать `player_abilities` в ответ на серверный откат позиции.

### 4.6 Что добавить в `Setting` под это

- `HumanLikeGroup` — общий набор настроек, который модуль может подключить
  (`reactionDelay`, `jitter`, `missChance`, `probability`, `humanOverrideWindow`),
  чтобы не дублировать поля в каждом модуле.
- `PresetGroup` — `legit / balanced / blatant`, применяет набор значений ко всем
  полям модуля разом (и к `RotationController`).
- `RiskMeter` (опционально) — вычисляемая оценка «заметности» включённых модулей
  по профилю (P/S), показывается в GUI; помогает не включать всё сразу.
- `VisibleInReplay` — флаг для рендер-модулей: в «тихом» профиле скрывать оверлеи
  (они всё равно клиентские, но в шаринге экрана заметны).

---

## 5. Открытые вопросы

- Какой сервер/режим будет основной целью проверки (без «Сервера Ларпера»)?
- Нужна ли отправка `player_rotation`-пакетов отдельно от ванильных rotation (silent
  режим требует своей реализации, а не только клиентской камеры)?
- Кто и как будет прогонять `PacketLogger`-дампы для тюнинга ротации?

Пока без ответов на них можно начинать только с Wave 1 (Render/HUD/FullBright), где
ни одного пакетного риска.

---

## 6. Статус реализации (порт 26.2)

Сделано в первом заходе:

- **Ядро**: `core/EventBus` (подписки с авто-отменой, изоляция исключений),
  `core/RotationController` (пресеты LEGIT/BALANCED/BLATANT, reactionDelay,
  maxYawSpeed/smoothness, jitter, fovLimit, humanOverride, lossOfTargetDecay),
  `core/KeybindManager` (опрос клавиш с edge-детектом), в `Module`/`ModuleManager`
  добавлены подписка на события и шина.
- **Wave 1 модули**: `FullBright` (mixin в `LightmapRenderStateExtractor`,
  `@Redirect` на `Options.gamma()`), `ESP` (боксы, интерполяция позиции),
  `Tracers` (линии от камеры), `AutoSprint` (mixin в `KeyboardInput.tick`),
  `HUD Info` (координаты/направление/FPS/скорость/биом/HP), `ArrayList` (список
  включённых модулей).
- **Проверка**: `./gradlew build` зелёный, 19 юнит-тестов (`RotationController`,
  `EventBus`, `ModuleManager`), ревью `code-critic` пройдено, найденные баги
  исправлены (сброс состояния при смене цели, edge-сигнал `released`, обработка
  битого JSON, интерполяция сущностей, порядок применения настроек до `onEnable`).
- **Требует проверки на клиенте**: запуск игры не выполнялся — mixin'и
  компилируются, но в рантайме не проверены.

Wave 2 (боевые/движенческие читы):

- **Combat**: `KillAura` (range, CPS с гауссовым jitter, выбор цели
  Nearest/LowestHealth/Looking, Players/Mobs, Silent/Visible/Off ротация,
  пресеты Legit/Balanced/Blatant, reaction delay, missChance, ожидание кулдауна,
  silent-пакет `ServerboundMovePlayerPacket.Rot` + подмена угла на удар),
  `AimAssist` (FOV-конус, скорость/плавность/jitter, режим OnAttack/Always),
  `AutoClicker` (CPS по удержанию ЛКМ, атака `crosshairPickEntity`),
  `Criticals` (Jump / Packet, хуки в `MultiPlayerGameMode.attack`),
  `Velocity` (mixin в `ClientPacketListener.handleSetEntityMotion`, горизонт/вертикаль/вероятность),
  `Reach` (mixin в `Player.entityInteractionRange`, общий `reachRange()` для боевых модулей).
- **Movement**: `Fly` (noGravity + скорость из ввода, jump/shift вверх/вниз,
  восстановление noGravity при выключении), `Speed` (множитель базовой
  `MOVEMENT_SPEED` с восстановлением), `AutoSprint` (mixin `KeyboardInput.tick`).
- **Проверка**: `./gradlew build` зелёный, 19 тестов, все mixin-таргеты сверены с
  байткодом 26.2. В игре не запускалось — при первом запуске смотреть лог на
  ошибки применения mixin'ов.

Wave 3 (весь остаток каталога, всего 48 модулей в `registerModules`):

- **Combat**: `AntiBot` (эвристики: инвиз + статика + имя NPC, встроен в
  `TargetUtil.isAttackable`), `AntiKnockback` (Reduce/Cancel/Reverse), `AntiHunger`
  (вырезает sprint из `ServerboundPlayerInputPacket`), `AutoSword` (выбор оружия
  в хотбаре по tier), `AutoArmor` (SWAP брони из хотбара в пустые слоты),
  `AntiTotem` (SWAP тотема в оффхенд, в т.ч. из инвентаря через хотбар),
  `Pace` (отмена атак через mixin при превышении CPS-потолка), `NeuroAura`
  (сбор интервалов атак и скорости поворота камеры, передача в KillAura при
  наборе `Samples`/`Confidence`), `CrystalAura` (постановка/взрыв энд-кристаллов),
  `AnchorAura` (постановка/зарядка glowstone/детонация якорей), `Surround`
  (обкладка ног/головы блоками).
- **Movement**: `Step` (mixin `Entity.maxUpStep`), `NoSlow` (mixin
  `LocalPlayer.isSlowDueToUsingItem`), `Timer` (mixin `DeltaTracker.Timer.advanceGameTime`),
  `Scaffold` (постановка блоков под ноги, Rotate, Tower), `ElytraFly` (Glide/Boost),
  `AirJump`, `NoFall` (Pos-пакет с onGround=true), `Spider`, `EntitySpeed`
  (транспорт + JumpControl = BoatFly), `VClip` (одноразовый клип по включению),
  `Blink` (задержка movement-пакетов через mixin `ClientCommonPacketListenerImpl.send`
  и синк при выключении).
- **Render/Misc**: `OreEsp` (скан руды боксами/трейсерами), `Glow` (пульсирующие
  боксы вместо шейдерных чамсов), `FreeCam` (mixin `Camera.extractRenderState` +
  заморозка ввода в `ClientInput`/`KeyboardInput`), `XRay` (mixin
  `Block.shouldRenderFace` + `invalidateCompiledGeometry` при тоггле), `ItemEsp`
  (предметы/снаряды), `NameTags` (проекция ник/HP/дистанции на HUD по матрицам
  камеры), `AutoTool`, `ChestStealer`, `AntiAFK`, `AutoEat` (еда + зелья),
  `PacketLogger` (send/channelRead0 mixin'ы, кольцевой буфер + файл), `ShulkerTooltip`.
- **Ограничения**: Glow — боксы, не шейдеры; NameTags — HUD-проекция, не
  ванильный рендер табличек; NeuroAura учится только в рамках сессии (без
  JSON-профиля по нику); AnchorAura/Scaffold/Surround упрощены до базовых
  useItemOn-циклов. В игре не проверялось.
