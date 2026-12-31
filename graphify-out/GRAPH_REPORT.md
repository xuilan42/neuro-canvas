# Graph Report - neuro-canvas-mod  (2027-01-01)

## Corpus Check
- 396 files · ~222,629 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 50 file(s) not represented in the graph (top: .fsh 18, .vsh 15, .properties 5)

## Summary
- 4267 nodes · 13412 edges · 162 communities (72 shown, 90 thin omitted)
- Extraction: 96% EXTRACTED · 4% INFERRED · 0% AMBIGUOUS · INFERRED: 559 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `ce654210`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- .step
- PanelGui
- category
- CosmeticEditor
- ClickGui
- Setting
- Interface
- org.joml.Matrix4f
- net.minecraft.world.phys.Vec3
- LyricsClient
- NeuroCanvasClient.java
- org.spongepowered.asm.mixin.Mixin
- org.spongepowered.asm.mixin.injection.Inject
- PingWheel
- NeuroCanvas26Client.java
- net.minecraft.util.math.Vec3d
- ExampleAvatar
- Showcase.java
- GuiSkin
- net.minecraft.client.MinecraftClient
- Market
- .listen
- net.minecraft.util.Identifier
- TextBox
- Cosmetics
- net.minecraft.entity.LivingEntity
- WorldLyrics
- ModuleManagerTest
- list
- ioexception
- Neuro Canvas
- ClickGui
- SimpleOptionMixin.java
- CropInfo.java
- Setting
- Friends
- net.minecraft.entity.Entity
- ArrayListHud.java
- ModuleManager
- .add
- Element
- Predictions.java
- .onInitializeClient
- CosmeticModule
- HeldItemRendererMixin.java
- net.minecraft.client.font.TextRenderer
- ClickGui
- Lines
- net.minecraft.client.network.ClientPlayerEntity
- RenderEnv
- BbInstance
- AccountClient
- java.awt.image.BufferedImage
- RotationController
- Teams
- MarketClient
- main/java/com/example/neurocanvas/mixin/CameraMixin.java
- PanelGui
- .get
- NeuroConfig
- ClientCommonPacketListenerImplMixin.java
- .tick
- WorldTunnel
- .draw
- Avatars
- net.minecraft.client.player.LocalPlayer
- CheatUtil
- NeuroCanvas Client — план функций и анти-детекта
- .renderRow
- HudEditor
- Worn
- FxParticles
- CombatNotifier
- NameTags
- TargetEsp
- IconDecoder.java
- java.net.http.WebSocket
- SliderWidgetMixin.java
- AiPlan
- Predictions
- net.minecraft.client.render.Camera
- Override
- TextField
- Element
- FakePlayer
- BbModel
- Esp
- HudEditor
- Showcase
- steps
- ModrinthClient
- AiConfig
- PremiumTargets
- ItemPickerScreen
- FullBright
- VolumetricFog
- GuiFx
- ItemEntityRendererMixin.java
- GuiHost
- Cooldowns.java
- net.minecraft.client.gui.GuiGraphicsExtractor
- EventBus
- NowPlaying
- VoiceRecorder.java
- CommunityClient
- .lerpPos
- WorldState
- ArmorFeatureRendererMixin.java
- NeuroAura
- FreeCam
- Particles
- WorldBridge.java
- WorldMixin.java
- PlayerEntityModelMixin.java
- cheat/AntiBot.java
- ViewModel
- CombatNotifier
- AnchorAura
- Overlay
- SharedStore
- NeuroAura
- org.junit.jupiter.api.Test
- cheat/Speed.java
- EffectsHud
- PerformanceHud
- Tool
- AutoClicker
- TargetHud
- TitleScreenMixin.java
- AutoClicker
- Fly
- AutoSword
- DrawContextMixin.java
- Fly
- Crosshair
- InfoHud
- Shimmer
- AutoSword
- Lyrics
- ImagePrep
- PromptBuilder
- .findHotbar
- Blink
- Kind
- SprayDraw
- Type
- Third-party licenses
- neurocanvas-nowplaying.user.js

## God Nodes (most connected - your core abstractions)
1. `Setting` - 184 edges
2. `Module` - 178 edges
3. `ClickGui` - 163 edges
4. `Module` - 147 edges
5. `Setting` - 131 edges
6. `RenderEnv` - 100 edges
7. `ClickGui` - 81 edges
8. `GuiSkin` - 75 edges
9. `Category` - 74 edges
10. `CosmeticEditor` - 70 edges

## Surprising Connections (you probably didn't know these)
- `2. Общая архитектура под это` --references--> `EventBus`  [INFERRED]
  docs/PLAN-client-features.md → src/26.2/java/com/example/neurocanvas/port/core/EventBus.java
- `6. Статус реализации (порт 26.2)` --references--> `EventBus`  [INFERRED]
  docs/PLAN-client-features.md → src/26.2/java/com/example/neurocanvas/port/core/EventBus.java
- `2. Общая архитектура под это` --references--> `KeybindManager`  [INFERRED]
  docs/PLAN-client-features.md → src/26.2/java/com/example/neurocanvas/port/core/KeybindManager.java
- `PanelGui` --references--> `TextBox`  [EXTRACTED]
  src/main/java/com/example/neurocanvas/gui/PanelGui.java → src/main/java/com/example/neurocanvas/gui/TextBox.java
- `AimAssist` --references--> `RotationController`  [EXTRACTED]
  src/26.2/java/com/example/neurocanvas/port/modules/combat/AimAssist.java → src/26.2/java/com/example/neurocanvas/port/core/RotationController.java

## Import Cycles
- None detected.

## Communities (162 total, 90 thin omitted)

### Community 2 - "category"
Cohesion: 0.06
Nodes (11): Category, COMBAT, HUD, MISC, MOVEMENT, PLAYER, VISUALS, WORLD (+3 more)

### Community 4 - "ClickGui"
Cohesion: 0.12
Nodes (3): Btn, ImagePalette, Theme

### Community 5 - "Setting"
Cohesion: 0.03
Nodes (40): AccountModule, AttackIndicator, Category, AI, COMBAT, CONFIG, COSMETICS, FRIENDS (+32 more)

### Community 6 - "Interface"
Cohesion: 0.07
Nodes (7): ThemeDef, Themes, SwitchStyle, BRACKET, PILL, ThemeStyle, Interface

### Community 7 - "org.joml.Matrix4f"
Cohesion: 0.06
Nodes (9): Fills, FxBatch, Lines, ModelLook, State, Shaders, EnchantGlint, HitColor (+1 more)

### Community 8 - "net.minecraft.world.phys.Vec3"
Cohesion: 0.04
Nodes (14): RenderWorldEvent, AntiBot, Track, KillAura, Esp, FreeCam, Glow, ItemEsp (+6 more)

### Community 9 - "LyricsClient"
Cohesion: 0.07
Nodes (7): Found, Line, LyricsClient, NowPlaying, Track, PlayerBackends, Result

### Community 10 - "NeuroCanvasClient.java"
Cohesion: 0.04
Nodes (11): NeuroCanvasClient, ClientPlayNetworkHandlerMixin, ClientWorldPropertiesMixin, DimensionEffectsMixin, MouseMixin, AspectRatio, ColorGrading, Comfort (+3 more)

### Community 11 - "org.spongepowered.asm.mixin.Mixin"
Cohesion: 0.05
Nodes (20): BlockMixin, CameraMixin, ClientInputMixin, ClientPacketListenerMixin, DeltaTrackerTimerMixin, EntityMixin, LocalPlayerMixin, MultiPlayerGameModeMixin (+12 more)

### Community 12 - "org.spongepowered.asm.mixin.injection.Inject"
Cohesion: 0.07
Nodes (9): AbstractClientPlayerEntityMixin, ArmorFeatureRendererMixin, CapeFeatureRendererMixin, GameRendererMixin, InGameHudMixin, InGameOverlayRendererMixin, MinecraftClientMixin, PlayerEntityRendererMixin (+1 more)

### Community 13 - "PingWheel"
Cohesion: 0.10
Nodes (5): PingIcons, PingWheelScreen, Active, PingWheel, Target

### Community 14 - "NeuroCanvas26Client.java"
Cohesion: 0.04
Nodes (8): AntiHunger, AutoArmor, AutoTool, NoFall, Scaffold, OreEsp, XRay, ModuleCategoryTest

### Community 15 - "net.minecraft.util.math.Vec3d"
Cohesion: 0.21
Nodes (3): EffectSpec, Sprites, TargetStyles

### Community 18 - "GuiSkin"
Cohesion: 0.08
Nodes (3): Anim, GuiSkin, ToastEntryMixin

### Community 19 - "net.minecraft.client.MinecraftClient"
Cohesion: 0.03
Nodes (3): Billboard, Ui, NoLimited

### Community 20 - "Market"
Cohesion: 0.07
Nodes (11): Hit, MRow, Entry, Market, Preview, Kind, BOOL, BUTTON (+3 more)

### Community 21 - ".listen"
Cohesion: 0.03
Nodes (7): AimAssist, AntiTotem, ChestStealer, Blink, ElytraFly, Spider, SampleModule

### Community 22 - "net.minecraft.util.Identifier"
Cohesion: 0.08
Nodes (11): ChatBackgroundMixin, ChatScreenMixin, CheckboxWidgetMixin, EntryListWidgetMixin, HotbarMixin, HudPanelsMixin, PlayerListHudMixin, SplashOverlayMixin (+3 more)

### Community 24 - "Cosmetics"
Cohesion: 0.08
Nodes (11): Decimator, Key, Mesh, Part, Builder, Floats, ObjLoader, Builder (+3 more)

### Community 25 - "net.minecraft.entity.LivingEntity"
Cohesion: 0.13
Nodes (7): Active, Finish, KillModels, Maker, Bolt, KillEffects, P

### Community 26 - "WorldLyrics"
Cohesion: 0.10
Nodes (4): Cue, Floater, Word, WorldLyrics

### Community 30 - "Neuro Canvas"
Cohesion: 0.05
Nodes (41): 26.2 cheat modules, Avatar (animated Blockbench avatars), Build, Compatibility, Cosmetics: Capes, Wings, Hats, Outfits, Emotes, Graffiti and the Market, Files, Friends (the online tab), Install (+33 more)

### Community 33 - "CropInfo.java"
Cohesion: 0.10
Nodes (5): CheatBlockMixin, OreESP, XRay, CropInfo, Info

### Community 34 - "Setting"
Cohesion: 0.05
Nodes (12): Setting, Type, BOOLEAN, CHOICE, COLOR, NUMBER, Pace, Reach (+4 more)

### Community 36 - "net.minecraft.entity.Entity"
Cohesion: 0.10
Nodes (4): EntityRenderDispatcherMixin, ParticleManagerMixin, WorldRendererMixin, NoRender

### Community 37 - "ArrayListHud.java"
Cohesion: 0.08
Nodes (7): RenderHudEvent, HudRenderUtils, NowPlayingToastRenderer, StatusHudCardRenderer, ArrayListHud, HudInfo, ShulkerTooltip

### Community 39 - ".add"
Cohesion: 0.05
Nodes (8): AntiKnockback, Velocity, AntiAFK, AirJump, AutoSprint, EntitySpeed, Speed, VClip

### Community 40 - "Element"
Cohesion: 0.05
Nodes (14): Anchor, BOTTOM_CENTER, BOTTOM_LEFT, BOTTOM_RIGHT, CENTER, CENTER_LEFT, CENTER_RIGHT, TOP_CENTER (+6 more)

### Community 42 - ".onInitializeClient"
Cohesion: 0.08
Nodes (4): CloudConfigs, Updater, Arrow, AutoRespawn

### Community 43 - "CosmeticModule"
Cohesion: 0.08
Nodes (8): Capes, CosmeticModule, Graffiti, Spray, Hats, Outfits, TempShare, Wings

### Community 44 - "HeldItemRendererMixin.java"
Cohesion: 0.11
Nodes (4): EntityMixin, HeldItemRendererMixin, LivingEntityMixin, SwingAnimation

### Community 45 - "net.minecraft.client.font.TextRenderer"
Cohesion: 0.11
Nodes (6): AiPanel, Btn, Row, View, CHAT, CONNECTION

### Community 49 - "RenderEnv"
Cohesion: 0.13
Nodes (4): EffectDraw, JumpCircles, RenderEnv, Trails

### Community 50 - "BbInstance"
Cohesion: 0.15
Nodes (5): Attach, BbInstance, Quad, Anim, Mannequin

### Community 51 - "AccountClient"
Cohesion: 0.13
Nodes (5): AccountClient, State, LINKING, SIGNED_IN, SIGNED_OUT

### Community 53 - "java.awt.image.BufferedImage"
Cohesion: 0.13
Nodes (4): CosmeticBuilder, Template, Zone, Target

### Community 54 - "RotationController"
Cohesion: 0.12
Nodes (11): Mode, OFF, SILENT, VISIBLE, Preset, BALANCED, BLATANT, LEGIT (+3 more)

### Community 56 - "MarketClient"
Cohesion: 0.19
Nodes (3): AdminStore, Entry, MarketClient

### Community 57 - "main/java/com/example/neurocanvas/mixin/CameraMixin.java"
Cohesion: 0.12
Nodes (3): CameraMixin, ItemRendererMixin, FreeLook

### Community 60 - "NeuroConfig"
Cohesion: 0.12
Nodes (9): Item, ChatMessage, NeuroConfig, Status, APPLIED, DISMISSED, NONE, PENDING (+1 more)

### Community 61 - "ClientCommonPacketListenerImplMixin.java"
Cohesion: 0.08
Nodes (6): ClientCommonPacketListenerImplMixin, ConnectionMixin, PacketLogger, CheatConnectionMixin, CheatNetworkMixin, PacketLogger

### Community 63 - "WorldTunnel"
Cohesion: 0.15
Nodes (3): Info, WorldTunnel, WorldBridge

### Community 65 - "Avatars"
Cohesion: 0.17
Nodes (4): Avatars, Config, Playing, Quad

### Community 66 - "net.minecraft.client.player.LocalPlayer"
Cohesion: 0.10
Nodes (5): AnchorAura, Criticals, CrystalAura, Surround, AutoEat

### Community 68 - "NeuroCanvas Client — план функций и анти-детекта"
Cohesion: 0.08
Nodes (23): 1. Каталог функций, 2. Общая архитектура под это, 3.1 Ротация (rotation) — настраиваемая, ключевая часть, 3.2 Тайминги и человекоподобие, 3.3 Валидация против сервера (sanctioned-пакеты), 3.4 Что совсем не делать (даже в «экспериментальном» режиме), 3.5 Как это проверить, 3. Анти-детект: как функции не должны палиться (+15 more)

### Community 69 - ".renderRow"
Cohesion: 0.14
Nodes (3): Item, Lang, Theme

### Community 71 - "Worn"
Cohesion: 0.09
Nodes (11): Config, Item, Type, CAPE, EMOTE, GRAFFITI, HAT, OUTFIT (+3 more)

### Community 72 - "FxParticles"
Cohesion: 0.08
Nodes (12): FxParticles, P, Shape, CIRCLE, HEART, PIXEL, RING, SQUARE (+4 more)

### Community 73 - "CombatNotifier"
Cohesion: 0.11
Nodes (3): CombatStats, DamageFeed, CombatListener

### Community 78 - "java.net.http.WebSocket"
Cohesion: 0.22
Nodes (3): WebSocket.Listener, WebSocket.Listener, WebSocket.Listener

### Community 81 - "AiPlan"
Cohesion: 0.23
Nodes (5): AiPlan, Line, ModuleChange, SettingChange, PlanParser

### Community 82 - "Predictions"
Cohesion: 0.19
Nodes (4): Plane, Predictions, Shot, Trace

### Community 83 - "net.minecraft.client.render.Camera"
Cohesion: 0.10
Nodes (4): BackgroundRendererMixin, Ambience, CustomFog, CustomSky

### Community 86 - "Element"
Cohesion: 0.13
Nodes (4): Hud, Element, HudLayout, TotemCounter

### Community 88 - "BbModel"
Cohesion: 0.32
Nodes (6): BbModel, Bone, Channels, Cube, Face, Key

### Community 89 - "Esp"
Cohesion: 0.21
Nodes (3): CustomHitbox, Esp, Mark

### Community 92 - "Showcase"
Cohesion: 0.23
Nodes (5): Emoting, Item, Loaded, RemoteSpray, Showcase

### Community 93 - "steps"
Cohesion: 0.12
Nodes (16): runs-on, steps, jobs, build, name, on, pull_request, push (+8 more)

### Community 94 - "ModrinthClient"
Cohesion: 0.20
Nodes (5): Download, Kind, RESOURCEPACK, SHADER, ModrinthClient

### Community 101 - "ItemEntityRendererMixin.java"
Cohesion: 0.19
Nodes (3): ItemEntityMixin, ItemEntityRendererMixin, ItemPhysics

### Community 104 - "Cooldowns.java"
Cohesion: 0.24
Nodes (3): CooldownReader, Cooldowns, Tracked

### Community 106 - "EventBus"
Cohesion: 0.31
Nodes (5): EventBus, Subscription, EventBusTest, Ping, Pong

### Community 107 - "NowPlaying"
Cohesion: 0.30
Nodes (3): NowPlaying, Snapshot, Track

### Community 111 - "WorldState"
Cohesion: 0.24
Nodes (4): Attacked, PendingHit, Ripple, WorldState

### Community 113 - "ArmorFeatureRendererMixin.java"
Cohesion: 0.08
Nodes (6): GhostLayer, State, Look, ModelFx, HeldItemFeatureRendererMixin, LivingEntityRendererMixin

### Community 115 - "FreeCam"
Cohesion: 0.09
Nodes (4): KeyboardInputMixin, KeyBindingMixin, KeyboardInputMixin, FreeCam

### Community 124 - "Overlay"
Cohesion: 0.33
Nodes (6): Overlay, AURORA, GLASS, GRID, NONE, SCANLINES

### Community 125 - "SharedStore"
Cohesion: 0.36
Nodes (3): Item, SharedStore, TypeToken<List<Item>>

### Community 131 - "Tool"
Cohesion: 0.40
Nodes (5): Tool, BRUSH, ERASER, FILL, PICK

### Community 144 - "Lyrics"
Cohesion: 0.53
Nodes (3): Cue, Lyrics, RawCue

### Community 152 - "Kind"
Cohesion: 0.40
Nodes (5): Kind, HEAD, KEY, MODE, ROW

### Community 158 - "Type"
Cohesion: 0.50
Nodes (4): Type, JUMP_RIPPLE, ORBIT_PARTICLES, TARGET_RING

## Knowledge Gaps
- **84 isolated node(s):** `OFF`, `SILENT`, `VISIBLE`, `BALANCED`, `BLATANT` (+79 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 786 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **90 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Setting` connect `Setting` to `cheat/Speed.java`, `EffectsHud`, `category`, `PerformanceHud`, `ClickGui`, `AutoClicker`, `Interface`, `org.joml.Matrix4f`, `TargetHud`, `AutoSword`, `NeuroCanvasClient.java`, `Fly`, `Crosshair`, `InfoHud`, `PingWheel`, `LyricsClient`, `Shimmer`, `Showcase.java`, `.findHotbar`, `Market`, `Blink`, `Cosmetics`, `net.minecraft.entity.LivingEntity`, `WorldLyrics`, `list`, `ioexception`, `SimpleOptionMixin.java`, `CropInfo.java`, `Friends`, `net.minecraft.entity.Entity`, `Predictions.java`, `.onInitializeClient`, `CosmeticModule`, `HeldItemRendererMixin.java`, `ClickGui`, `Lines`, `net.minecraft.client.network.ClientPlayerEntity`, `Teams`, `main/java/com/example/neurocanvas/mixin/CameraMixin.java`, `ClientCommonPacketListenerImplMixin.java`, `WorldTunnel`, `Avatars`, `CheatUtil`, `Worn`, `FxParticles`, `CombatNotifier`, `NameTags`, `TargetEsp`, `AiPlan`, `Predictions`, `net.minecraft.client.render.Camera`, `Element`, `FakePlayer`, `Esp`, `Showcase`, `VolumetricFog`, `ItemEntityRendererMixin.java`, `Cooldowns.java`, `FreeCam`, `Particles`, `WorldMixin.java`, `cheat/AntiBot.java`, `ViewModel`, `CombatNotifier`, `AnchorAura`, `NeuroAura`?**
  _High betweenness centrality (0.078) - this node is a cross-community bridge._
- **What connects `OFF`, `SILENT`, `VISIBLE` to the rest of the system?**
  _84 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PanelGui` be split into smaller, more focused modules?**
  _Cohesion score 0.09543193125282677 - nodes in this community are weakly interconnected._
- **Why does `ClickGui` connect `ClickGui` to `Friends`, `ClickGui`, `Setting`, `.renderHeader`, `NeuroCanvasClient.java`, `.onInitializeClient`, `DrawContextMixin.java`, `net.minecraft.client.font.TextRenderer`, `Market`, `TextBox`, `.renderSidebar`, `list`?**
  _High betweenness centrality (0.073) - this node is a cross-community bridge._
- **Should `category` be split into smaller, more focused modules?**
  _Cohesion score 0.061107938320959454 - nodes in this community are weakly interconnected._
- **Why does `Module` connect `Setting` to `cheat/Speed.java`, `EffectsHud`, `category`, `PerformanceHud`, `AutoClicker`, `TargetHud`, `Interface`, `org.joml.Matrix4f`, `AutoSword`, `NeuroCanvasClient.java`, `DrawContextMixin.java`, `Fly`, `Crosshair`, `InfoHud`, `PingWheel`, `Shimmer`, `Showcase.java`, `.findHotbar`, `Blink`, `Market`, `net.minecraft.util.Identifier`, `net.minecraft.client.MinecraftClient`, `Cosmetics`, `net.minecraft.entity.LivingEntity`, `WorldLyrics`, `list`, `ioexception`, `SimpleOptionMixin.java`, `CropInfo.java`, `Friends`, `net.minecraft.entity.Entity`, `ModuleManager`, `Predictions.java`, `.onInitializeClient`, `CosmeticModule`, `HeldItemRendererMixin.java`, `ClickGui`, `Lines`, `net.minecraft.client.network.ClientPlayerEntity`, `RenderEnv`, `Teams`, `main/java/com/example/neurocanvas/mixin/CameraMixin.java`, `NeuroConfig`, `ClientCommonPacketListenerImplMixin.java`, `WorldTunnel`, `Avatars`, `CheatUtil`, `Worn`, `FxParticles`, `CombatNotifier`, `NameTags`, `TargetEsp`, `AiPlan`, `Predictions`, `net.minecraft.client.render.Camera`, `Element`, `FakePlayer`, `Esp`, `.renderSidebar`, `Showcase`, `VolumetricFog`, `ItemEntityRendererMixin.java`, `Cooldowns.java`, `FreeCam`, `Particles`, `WorldMixin.java`, `cheat/AntiBot.java`, `ViewModel`, `CombatNotifier`, `AnchorAura`, `NeuroAura`?**
  _High betweenness centrality (0.073) - this node is a cross-community bridge._
- **Should `CosmeticEditor` be split into smaller, more focused modules?**
  _Cohesion score 0.13076923076923078 - nodes in this community are weakly interconnected._