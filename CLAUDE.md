# Dragon Realm (mod `mimod`, Fabric 1.21.1, yarn)

## Con el usuario
- Responde en español y muy breve (1-3 líneas al final). Detalles solo si el usuario los pide.
- Todo texto del juego en español: solo se edita `assets/mimod/lang/es_es.json`.
- Antes de cambiar archivos, di qué vas a modificar. Edita lo mínimo, no repitas código.
- Al terminar, explica que se compila con `./gradlew build` y que el jar queda en
  `build/libs/dragon-realm-mod-0.1.0.jar` (se copia también a `dist/` y se sube con `git add -f`).
- **Mantén este archivo al día**: cuando descubras dónde se cambia algo (clase, método, generador, trampa),
  anótalo en una línea en «Mapa del código» o «Trampas», para no tener que volver a buscarlo.
- **Con cada cosa nueva, actualiza las misiones** (`quest/Quests.java`: matar, conseguir, viajar o explorar) y el README.

## Pruebas
- `./gradlew build` corre los GameTests (`src/gametest/java/com/mimod/test/ModGameTests.java`).
  Cada función nueva lleva su GameTest.
  `assetsAndTranslationsAreComplete` revisa modelos, texturas, traducciones, recetas y botines.
- **No tomes capturas del juego ni abras el cliente** (decisión del usuario), aunque cambien pantallas,
  modelos o texturas. Verifica solo con los GameTests y `./gradlew build`.
  (`tools/shots.sh` existe, pero no se usa salvo que el usuario lo pida.)
- Excepción autorizada: `tools/smoke.sh` (~1,5 min, sin capturas) abre el cliente en una pantalla virtual y comprueba que no se cierra:
  pantallas, criaturas, bloques, objetos, armaduras y dimensiones (`ClientSmokeTest`, tarea `runClientSmoke`). Pásala cuando toques
  `client/`, mixins de cliente, rigs o registros. Pantalla nueva = una línea en `ClientSmokeTest.screens`. No la lances a la vez que `build`.

## Recursos
- **Bloques** (todas las texturas menos cofres, cuevas y viñedo): `tools/gen_blocks.py` (con nombres solo esas: `python3 gen_blocks.py jade tomato`). `ART` = nombre → función; tablas por familia: `CORES` (tronos y núcleos: material, marco, hueco, `EMBLEMS`; modelo con pináculos `boss_core`), `DUSK`/`FACES` (altares y trofeos),
  `MACHINES`+`FRONTS` (cuerpo, frente apagado/encendido, tapa, lado), `GEMS`+`VEINS` (menas), `PLANTS`+`FRUIT` (cultivos, 4 etapas de un dibujo), `HERBS`, `WOODS` (corteza, tablas, copa, ventana de la puerta), `portal(...)`, `COUNTER` (muebles). Materiales: `bricks`, `scales`, `plates`, `tiles`, `facets`, `boards`.
  Textura animada = su `.png.mcmeta` (sin él sale quieta y estirada; lo revisa `blockTexturesAreDistinctAndAnimated`, que tampoco admite dos iguales).
- **Objetos** a 16×16 (comida, artefactos, libros, fragmentos, gemas, llaves, peces, mejoras): `tools/gen_items.py` (con nombres solo esos: `python3 gen_items.py ruby trout`). `item(nombre, dibujo, colores)`: una letra por material y `sprite` pone luz y contorno (mayúscula = plano y brillante, cifras = facetas, `*` = destello);
  `sym`/`odd` = espejo, `over`/`stack` = superponer/apilar. Tablas: `EMBLEM` (iconos de 7×7), `BOSSES` (fragmentos), `SCHOOLS`/`TIERS` (libros), `ring`/`amulet`/`belt`, `TOTEMS`, `METALS`, `APPLES`, `FISH`, `dish`, `KEYS`, `upgrade`. `gen_textures.py` las lanza todas y guarda las ayudas de criaturas. No admite dos iguales (`itemTexturesAreDistinct`).
- Otras texturas: armaduras: `tools/gen_armor.py`; modelos de criaturas: `tools/gen_rigs.py` (con nombres solo rehace esas: `python3 gen_rigs.py bandit hydra`). Todos los generadores usan `tools/res.py`
  (`w`, `tag_add`, `lang`, `loot`, `shaped`, `shapeless`, `cook`, `png`; para dibujar a mano `draw` = una letra por píxel con la paleta de `tones`, `orb` = bola con luz, `rock` = piedra que encaja, `save`): no tocan lo que no cambia, así que volver a lanzarlos no ensucia el repo.
  `python3 tools/res.py` comprime sin pérdida todas las texturas (`pip install pyoxipng`); hazlo si añades imágenes a mano.
- **Sin archivo**: los modelos de objeto/bloque y blockstates sencillos los deduce `DefaultModels` (textura con el mismo nombre → `generated`/`handheld`,
  huevo, `cube_all`, planta, cultivo `_stageN`, tronco, piezas de madera = las del abeto, bloque con `facing`). Escribe JSON solo si el modelo es distinto.
- El jar lleva un solo idioma: `processResources` renombra `es_es.json` a `en_us.json` (base de todos los idiomas) y quita sangrías; los tests leen `en_us.json`.
- Para comprobar nombres de la API de Minecraft usa `javap` sobre el jar `minecraft-merged` en
  `~/.gradle/caches/fabric-loom/minecraftMaven/`.

- Armas, herramientas, mazos, báculos, cañas, imanes y núcleos: `tools/weapons.py` (`THEMES` = un material por línea; `BLADES` = forma de la hoja; `Art.put(condición(p,q), tono, rampa)`
  dibuja en diagonal: `p` de pomo a punta, `q` a lo ancho). Lanzas y guadañas a 64×64 y con el modelo en mano `models/item/long_weapon.json` (lo asigna `DefaultModels.item`); el resto a 32×32.
  Solo armas: `PYTHONHASHSEED=0 python3 weapons.py` desde `tools/`.

## Rutina de cada cambio
1. Compilar: `./gradlew build -q > /tmp/b.log 2>&1`, luego
   `grep -E "required tests failed|All [0-9]+ required" build/run/gameTest/logs/latest.log` y `grep " failed at"` en ese log.
   Ignora los avisos `Tried to load a block entity ... failed at` (no son tests). Si falla al resolver dependencias
   (429 de Maven), reintenta con `--max-workers=2`.
2. Commit pequeño por fase: `cp build/libs/dragon-realm-mod-0.1.0.jar dist/ && git add -A && git add -f dist/dragon-realm-mod-0.1.0.jar`,
   luego `git commit` y `git push origin Claude`.
3. Si no hay arte, usa texturas/modelos de marcador y dile al usuario cuáles faltan. Si algo choca con un sistema existente, pregunta.

## Mapa del código (`src/main/java/com/mimod/`)
- **Bases comunes** (úsalas antes de escribir otra): `Register` (item/block/entity…), `Channel` (mensajes de red `toClient`/`toServer`), `DragonRealmMod.id`, `ContainerMenu`,
  `block/*` (`EntityBlock` abre la ventana y suelta el contenido solo; `Contents` si no es `Inventory`; `ShapedBlock`, `FacingBlock`), `machine/FuelMachineBlock`+`FuelMachineEntity`,
  `item/Gear` (material, armadura y herramientas de cualquier material), `UseItem`/`BottledItem`/`SummonItem` (objetos de clic derecho, comida que devuelve frasco, huevo que invoca),
  `SpecialGear`, `CreativeTab` (7 pestañas; el objeto cae solo en la suya), `entity`: `Boss`, `Brawler`, `SorcererBossEntity`, `WraithEntity`;
  `world/Waves` (`place`, `call` refuerzo con el objetivo del jefe, `lightning`, `teleport`), `config/ConfigFile`.
- **Interfaz**: `client/Ui` (paleta y piezas; ninguna pantalla define colores), `MenuScreen` (ventana sin ranuras) o `StationScreen` (con ranuras), `Rows`/`Scroll`/`ItemGrid`, `PersonScreen` (diálogo),
  `ChestScreen` (cofres y mochilas), medidas en `UiLayout`. Ventana nueva = línea en `Tab` (tecla en `Keys`) + línea en `ClientSmokeTest.screens`; el smoke pasa `LayoutAudit` (nada se sale ni se pisa).
  Descripciones de objetos: `client/ItemTips` (la clave `<objeto>.desc` sale sola; `.piece` en armaduras).
- `entity/ModEntities.register(nombre, builder, atributos, huevo1, huevo2)` registra la entidad, sus atributos y su huevo. Cada entidad necesita:
  rig + textura (`tools/gen_rigs.py`), botín `data/mimod/loot_table/entities/<id>.json`, lang `entity.mimod.<id>` e `item.mimod.<id>_spawn_egg`
  ("Huevo de …") y su línea en `client/Renderers` (`rig(tipo)`/`rigs(lista)`).
- Fauna con manías (mapache, pangolín, topo): `entity/QuirkyFauna` (subclases de `WildAnimal` vía `Wildlife.animal(nombre, fábrica, …)`; rigs `raccoon`/`pangolin`/`mole`).
- Fauna: `entity/Wildlife` (WildAnimal: hambre, manadas, silla para avestruz/alce, capibara mascota). Monturas/mascotas
  domables: `entity/Mounts` + `MountEntity` (niveles: `addMountXp`, `applyLevel`, guardado en NBT `MountXp`). Monstruos del mundo normal y bandidos: `entity/OverworldMonsters`.
  Variantes de creeper: `entity/CreeperVariants` (`aftermath` = efecto al explotar; rigs `creepers` en `rigs_beasts.py`).
  Criaturas por dimensión (3 × 8): `entity/DimensionMobs` (tabla `Spec`: cuerpo, poder, efecto, biomas; `BY_DIMENSION`; ataque propio por cuerpo `signature`; mini-jefes `MINI_BOSSES`; fantasma del cementerio `GHOST` con `add(null, …)` = sin dimensión ni bioma, `haunt`; rigs en `rigs_beasts.py`).
  Jefes nuevos de dimensión (3 fases, `phase`/`ability(world, i, objetivo)`): `adventure/RealmBosses`; tronos `Dungeons.REALM_THRONES` (`realmThrone`), arenas `realm_arena(..., mode float/cave/water)` en `gen_structures.py`, rigs en `rigs_people.py`.
  Fragmentos de jefe y armadura definitiva: `item/BossFragments` (`BOSSES` = los 24 ids en orden de receta, `drop(world, jefe, asesino, tirada)` en `AFTER_DEATH`, dueño en CUSTOM_DATA `Owner` + `ItemEntity.setOwner`, `wearsFullSet`).
  Jefe final: `adventure/FinalBoss` (`Devourer`: `phase` 0..4, `startPhase` invoca `summonCount` = 4+2·fase jefes de `summonPool` debilitados, `shielded` mientras vivan `minions`; 15 ataques en el enum `Attack` (3 por fase, `unlocked`, `begin` = aviso + carga `WINDUP`, `perform`); títulos/diálogos `final.mimod.*`; el sello exige `BossFragments.wearsFullSet`); rig `realm_devourer()` (titán con eclipse detrás: portal `portal` de 12 trozos, sol `sun`, cráneo `trophy`, espada de 6 fragmentos `shard_<reino>`; materiales propios `molten`/`night`; cajas repetidas comparten textura con `share`).
  Jefe con poses por fases: `adventure/ForgeLord` (`Pose` con duración, `start`/`tickPose`/`choose`, `healthPhase`; el rig anima la pose vía `entity/RigPoser` + `RigModel.pose`; invocación con `FORGE_EMBER` sobre alto horno). Jefes del cielo: `adventure/SkyBosses`. Torres de jefe: `world/BiomeTowers`. Jefes: `BossBarSupport` (barra, fase 2, `weaken`,
  `summon`; su `tick` también asusta y rompe bloques) y `BossAbilities` (onda, bolas de fuego). Criaturas grandes:
  `entity/BigCreatures` (`breathe` cono, `scare`, `smash`, partes con `tickParts`/`PartSpec`); cola con retraso: `client/ChainBuffer`.
  Mazos: `item/HammerItem` (`radius`/`depth`, `area(centro, cara, r, fondo)`; un material nuevo = `hammer(...)` en `HAMMERS` + fila en `bigHammers()` + material en `THEMES` de `tools/weapons.py`), grandes en `ModItems.BIG_HAMMERS` (`HAMMER_KINDS`, núcleos `HAMMER_CORES`); durabilidad en la descripción: `item/Durability` (modo en `ClientConfig.durability`, tecla Ñ).
  Habilidades de mascota (embestida/rugido/aliento por nivel): `entity/PetAbilities` (`known`, `choose`, `tick` desde `mobTick` de `MountEntity`/`DragonPetEntity`, `announceNew` al subir de nivel).
  Huevo que hace nacer una mascota domada: `entity/SummonItem` (cría de leviatán: `MountEntity.blessOwner`). Equipo de un material nuevo: `Gear.material`/`armor`/`tools` + `ModToolMaterials` + `OreWeapons.MATERIALS` + `THEMES` de `tools/weapons.py` (ver leviatán).
  Dragones elementales (fuego/hielo/rayo): `entity/ElementalDragons` (registro, `Element`, huevo-bloque `EggBlock`/`EggEntity` con `hatchesAt`) + `ElementalDragonEntity` (extiende la cría; `stage`, `rideLevel`, `breath`); rig `dragon(element)` en `gen_rigs.py` (anims `dragon_wing`/`dragon_tip`/`neck` en `RigModel`); bonus de set en `SET_BONUS` (ArmorSets los añade).
  Cría de dragón (`DragonPetEntity`): hambre, guarida (lingote de oro), tesoro, sueño y aliento en `mobTick`. Castillo gigante y su lista de «todos los monstruos»: `world/GrandCastle`.
- Estructura nueva: función en `gen_structures.py` + llamarla y `register(...)` en `__main__` + `loot(...)`; a mano: núcleo/trono en
  `Dungeons` (y en `CORE_ENTITY`), etiqueta `tags/worldgen/structure/explorable.json` (test cuenta 63), lang `structure.mimod.<id>`
  y misión EXPLORE (test `newChaptersHaveQuests` cuenta 64). Sin monstruos dentro: `register(..., safe=True)` (`spawn_overrides` vacío). Bloque-núcleo: línea en `CORES` (y su dibujo en `EMBLEMS`) de `gen_blocks.py`.
- Aldeanos vanilla con aspecto de persona: rig `village_person` (`VILLAGE_PEOPLE` en `gen_rigs.py`, una textura por oficio/tono/sexo) y `villagePerson` en `client/Renderers`.
  Piezas nuevas en aldeas vanilla: `world/VillagePieces` (añade a `minecraft:village/<bioma>/houses` vía `mixin/StructurePoolAccessor`; plantillas `village_piece` en `gen_structures.py`, entrada = jigsaw `building_entrance` en z=0).
- Armaduras con volumen: `client/ArmorModel` (dibuja `rigs/armor_<set>.json` sobre las partes del modelo humano; `show` = partes por hueco, `animate` = `cape`/`tendril`/`roll`/`pulse`) desde `mixin/ArmorAppearanceMixin` (`WrapOperation` sobre `renderArmorParts` y `renderGlint`; los adornos de herrería los sigue pintando vanilla).
  Modelos, texturas e iconos: `tools/gen_armor.py` (una función por set en `SUITS`, `suit(...)`, cáscara con filas de letras, `horn`/`spire` (cristal afilado)/`disc`/`fan` (aleta con membrana)/`plate`/`pauldron`/`cuff`/`tasset`; acabados `scale`/`sculk`/`facet`/`ripple`/`bone`; iconos `picture()` = el modelo a 32×32; solo unos: `python3 gen_armor.py jade opal`). Set nuevo = su función ahí (el test `armorHasItsOwnModel` cuenta 15). No hay `textures/models/armor/`.
- Apariencia de armadura: `item/Appearance` (componente `mimod:appearance` = id del aspecto, `visible`, `set`, `use`, `MIRROR`); `mixin/ArmorAppearanceMixin` redirige `getEquippedStack` en `ArmorFeatureRenderer.renderArmor`; descripción en `client/ItemTips`.
- Torre infinita: `world/EndlessTower` (`RUNS` por jugador, `buildFloor`/`spawnFloor`/`nextFloor`, `mobCount`/`mobLevel`/`isBossFloor`, sala `SIZE`×`WALL` donde caben todos, jefes de `BossFragments.BOSSES`, récord en el adjunto `BEST`, `/torre`, objeto `SIGIL`; usa la dimensión y `RETURN` de `RandomDungeons`).
- Mazmorras al azar: `world/RandomDungeons` (dimensión vacía `mimod:dungeon`; `plan` = rejilla 4×4 y árbol al azar, `build`, `enter`/`leave` con el adjunto `RETURN`, reja `LOCK` + `BOSS_KEY`, `onBossDeath` pone `EXIT`).
- Pesca: `farm/Fishing` (peces por `Water` = dimensión/bioma, `LEGENDARY`, función de botín `LocalFish` añadida a `gameplay/fishing/fish`;
  nivel de caña = componente `mimod:rod_tier` en la caña vanilla, recetas `smithing_transform`, modelo en `assets/minecraft/models/item/fishing_rod.json`; espera vía `mixin/FishingBobberAccessor`).
- Noches con evento en estructuras (cementerio, faro): `world/StructureNights` (luna llena = `start(..., fullMoon)` saca al rey liche `adventure/LichKing`, set de hueso `BONE_ARMOR`, bonus en `ArmorSets.BONUSES`). Reliquias (artefacto + efecto): `artifact/RelicItem`, lista `ModItems.RELICS`, en botines a mano.
- Eventos por dimensión: `world/DimensionEvents` (`Event` con dimensión y `Kind` HORDE/HAZARD/BLESSING/BOSS, `tickPlayer`, `spawnHorde`, `groundNear`, premio `reward` = `Adventures.treasureLoot`, `/eventodim`). Eventos que pueden empezar según la etapa: `choices`. Gusano colosal (sub-jefe; `spawnWorm(…, tier)` lo debilita antes de la etapa 3): `adventure/GreatWorm` (`burrow`/`emerge`/`spit`; rig `great_worm()` en `gen_rigs.py`).
- Mundo: `world/WorldEvents` (eventos al azar, `/evento`, `around()`; `roll(random, tier)` y `mobEventFactor` = más eventos con monstruos según `MobProgression.tier`, también `DimensionEvents.odds`), `world/Waves.spawn` (oleadas), `world/Caravans`,
  `world/Weather` (ventisca/sequía; `affect` = efectos y protecciones), `world/VillageSiege`.
- Comida y cultivos: `farm/Farming` (`meal(...)` crea platos; hortaliza nueva = entrada en `Crop` + `WILD` + copiar los JSON de `tomato` + tags crops/maintains_farmland/villager_plantable_seeds + su dibujo en `PLANTS`/`FRUIT` de `gen_blocks.py`). Plantas medicinales: `herb(...)` + `strongHerb(...)` (JSON copiados de `chamomile`, desc en `block.mimod.<id>.desc`); remedios: `BottledItem(settings, vida, efectos)`. Objetos visibles en un bloque: `BasketEntity` (`toUpdatePacket`, `markDirty`→`updateListeners`) + `client/BasketRenderer`. Gemas/menas del mundo normal: `item/OverworldGems`. Bolsa de minerales y sus niveles: `item/OreBagItem` + `ModItems.ORE_BAGS` (mejora = recetas `smithing_transform`, que conservan los componentes).
- Misiones: `quest/Quests` (tipos KILL, OBTAIN, VISIT dimensión o bioma, EXPLORE estructura; el test
  `newChaptersHaveQuests` cuenta las EXPLORE), `quest/Story` (historia encadenada por dimensión, botón «Historia»
  del menú del aldeano en `village/VillagerLife` + `client/VillagerMenuScreen`), `quest/QuestManager` (progreso y premios). Premios de la historia: el último `step` de cada `arc` da un artefacto.
- Artefactos: `ModItems` con `new ArtifactItem(ArtifactSlot.X, vida, …)` + dibujo en `gen_items.py`.
  Nivel/rareza de artefactos: `ArtifactItem` (componentes `LEVEL`/`XP`, `addXp`, `xpForNext`, `power` = 1 + 0,15·rareza + 0,1·nivel, frasco de experiencia en `onClicked`); experiencia al matar `Artifacts.onKill`/`killXp`; baratijas escalan con `Trinkets.strengths` (`Attr.scales`); reliquias `RelicItem.bonusAmplifier`; rareza en botín: `CraftRarity.rollLoot`.
- Dificultad del mundo por días: `world/MobProgression.tier(world)` (0..5); nivel de cada monstruo `rollLevel`/`setLevel`/`level` (modificador `mob_level` en la vida máxima, así llega al cliente; lo muestra `HealthBars.level`); efectos al azar `EFFECTS` (5 %, luna de sangre 15 % y nivel máximo). Los GameTests ponen `MobProgression.automatic = false`.
- Rareza de objetos: `item/CraftRarity` (`set`, `assignOnCraft` desde `mixin/ItemMixin`, `upgrade`; atributos al azar `rollAffixes` con listas `WEAPON`/`ARMOR`/`TOOL`/`RANGED`, id `mimod:affix_*`; botín = función `mimod:random_rarity` añadida a todas las tablas con `LootTableEvents.MODIFY`; color del nombre `mixin/ItemStackNameMixin`; vida de armas/herramientas desde el inventario: `carriedHealth`/`applyCarriedHealth`, modificador `mimod:carried_health` cada segundo, tope en la opción `CARRIED_HEARTS`).
  Añadir un atributo a un objeto: parte siempre de `Gear.attributes(stack)` (propios + añadidos). Las armaduras no guardan los suyos en `ATTRIBUTE_MODIFIERS`: escribir ahí sin eso las deja a 0 de armadura. `Gear.repairAttributes` arregla cada segundo lo que llevas (piezas viejas y paso por la herrería).
- Guía del aventurero: `quest/Guide` (`CHAPTERS` id/icono/teclas → textos `guide.mimod.<id>` y `.text`, un `%s` por tecla; `FirstStep` = condición en el servidor; `give` al entrar) + `client/GuideScreen` (nombre de capítulo ≤ `NAME_WIDTH`). Sistema nuevo = capítulo o frase aquí.
- Casa propia: `world/PlayerHome` (`HomeEntity` dueño y `level`, `Comfort` = lista de comodidades con su condición, `scan`, `claim`, `protects` (usado en `GuardianTorch.blocks`, `BigCreatures.smash` y `mixin/HomeExplosionMixin`), `comfort`/`rest`/`goHome`, adjunto `HOME`, `/casa`).
- Estaciones: `world/Seasons` (`at(hora, días)`, `current(world)`, `skipTo`, `tint`, `settles`/`melts`, `stunted`/`growsExtra`, `autumnCrop`; opción `SEASON_DAYS`) + mixins `SeasonBiomeMixin` (nieve y color de hierba/hojas), `SeasonCropMixin`, `SeasonSnowMixin`; el cliente recolorea al cambiar (`clientTick` en `DragonRealmClient`).
- Árbol de habilidades: `rpg/SkillTree` (`NODES` id/rama/padre/coste/rangos/atributo, adjunto `RANKS`, puntos = niveles de `Skills` − gastados, `learn`/`reset`, `apply` lo llama `Skills.apply`, canales `Channel`, `/arbol`) + `client/SkillTreeScreen` (botón en `ClassScreen`). Requisitos de armadura: `rpg/ArmorRequirements` (`requirement` por material = protección del peto + dureza + empuje, nivel de COMBAT, `penalize` cada segundo; se apaga con la opción `ARMOR_REQUIREMENTS`; descripción en `client/ItemTips`).
- Progresión RPG: `rpg/Skills`, `rpg/Reputation` (niveles `Standing`, `canTrade` lo usa `VillagerLife` TRADE, `angerGolems`, `forgive`). Rarezas de cofres y botines: `tools/gen_structures.py` (`loot(...)`).
- Objetos: `item/ModItems` (registro), `ArmorSets`, `GemTools`, `OreWeapons`, `SwordAbilities`, `ModPotions`, tótems en `item/totem/Totems`.
  Artefactos (ranuras extra): `artifact/Artifacts`. Mochilas: `backpack/Backpacks` (mejoras `BackpackUpgrades`: componente `mimod:backpack_upgrades`, `BackpackItem.onClicked`/`inventoryTick`). Bloques sueltos: `ModBlocks`.
- Procesado de minerales (estilo Mekanism): `machine/Processing` (`Process` con recetas en código `add(...)`, polvos/grumos/esquirlas por `Metal`, bloque y entidad sobre `FuelMachineBlock`/`FuelMachineEntity`, `MachineEntity` ranuras FUEL/INPUT/GAS/UPGRADE/OUTPUT, gas = cápsula/vial, `SPEED_UPGRADE`) + `client/ProcessingScreen`.
- Máquinas y almacenamiento: `machine/Machines` (horno fábrica, `FactoryTier`; un nivel nuevo = enum + `Machines.factory` +
  `MACHINES`/`FRONTS` en `gen_blocks.py` + copiar JSON de `elite_factory_furnace` + tag `mineable/pickaxe`), `storage/Storage` (red y terminal inalámbrica; tubos `StorageCableBlock` = `ConnectingBlock`, `StorageNetwork.scan` los atraviesa; importador/exportador `StoragePortBlock` (+`PortEntity`, `transfer`, `isTarget` saca de la red el cofre al que miran); orden y `@mod` en `client/StorageScreen.visible`; modelo multipart `storage_cable_core`/`_side`),
  encantador rúnico y gemas: `gem/Gems`. Muebles/decoraciones: `decor/Decorations` (modelos con texturas vanilla). Piedras de viaje: `waystone/Waystones`.
- Cajones: `storage/Drawers` (`DrawerEntity` = `BulkStorage` que usa `StorageNetwork`; compactado `chain`, `Upgrade`, `Key`, `ControllerBlock`) + `client/DrawerRenderer`; JSON/recetas `tools/gen_storage.py`.
- Comerciantes goblin: `entity/Goblins` (`GoblinTrader` extiende el comerciante errante; ofertas `CAVE_DEALS`/`NETHER_DEALS`, `kindFor` por dimensión, `spot`, `visit`, aparece cada minuto con 1/25); rig `goblin_trader()` en `rigs_people.py`.
- Estructuras estilo Explorify: funciones `inn`…`end_shipwreck` y lista `EXPLORIFY` en `gen_structures.py`; poste indicador `world/Guideposts` (`nearest` con la etiqueta `explorable`, `direction`, `describe`).
- Opciones: servidor `config/ServerConfig` (`Option` con mín/máx/paso, `set` guarda y se envía a los clientes, `change` solo operadores); pantalla `client/ModOptionsScreen` (tecla X); cliente `client/ClientConfig`.
- Baratijas: `artifact/Trinkets` (`SPECS` id/ranura/`Power`, `apply` cada 10 ticks = atributos `ATTRIBUTES` + efectos, `onHit`/`onHurt`, `returnHome`); dibujos en `gen_items.py`; mímico `artifact/Mimic` (rig `mimic()` en `rigs_fauna.py`, `disguised`).
- Nether estilo Formations: `FORMATIONS_NETHER` en `gen_structures.py` (altura fija 33); procesador `world/BiomePalette` (`mimod:biome_palette` en `weathering.json`: `wood` por bioma, `swapWood`, `recolorBed`).
- Ecología: `farm/Ecology` (coco `CoconutBlock`, `ShellBlock`, `ThinIceBlock.crack`, jarabe `tap` sobre `Farming.MAPLE_LOG`, cangrejo `COCONUT_CRAB`, higo chumbo en el botín del cactus, generación `palm_tree`/`seashells`/`thin_ice`); JSON/texturas `tools/gen_ecology.py`; rig `coconut_crab()` en `rigs_fauna.py`. El arce ya existía en `farm/Farming`.
- Mazmorras/minas vanilla mejoradas: `world/BetterDungeons` (rasgo `mimod:crypt` sustituye a `minecraft:monster_room` vía `data/minecraft/worldgen/configured_feature/monster_room.json`; `canPlace`, `build(Variant)`; `mineshaft_extras` = `decorateMine`, `beamCenter`).
- Formas SDF: `world/Shapes` (`Sdf` con `union`/`subtract`, `sphere`, `cone`, `fill`; rasgos `boulder` en biomas `mimod:*` y `stalactite` en cuevas). Botón de opciones en la pausa: `ScreenEvents.AFTER_INIT` en `DragonRealmClient`.
- Tratos con bandidos: `rpg/BanditDeals` (`canDeal` = reputación DISLIKED/HATED, `dealOf` por UUID, `outcome(tirada)`, `resolve`, `interact`); ganchos `canTarget`/`interactMob` en `OverworldMonsters.Monster`; textos `bandit.mimod.*`.
- Guardias de aldea: `village/VillageGuards` (`GuardEntity`, `post` = puesto con `setPositionTarget`, `hates` = reputación HATED, `reinforce` cada 30 s si `isNearOccupiedPointOfInterest`; usa el rig `hired_guard`; opción `GUARDS`).
- Tablón de recompensas: `quest/Bounties` (`today(día)` = 1 contrato de jefe `BOSS_POOL` (premio = fragmento, `QuestManager` lo liga con `BossFragments.bound`) + 2 cacerías + 2 entregas de `HUNT_POOL`/`DELIVERY_POOL`, adjunto `ACCEPTED`, `tracked` entra en `QuestManager.tracked`, `deliver`, `use`; bloque `BountyBoardBlock` con el modelo del tablón de cazadores).
- Cocina: `farm/Cooking` (`CUTS` de la tabla, `POT_RECIPES` + `match` multiconjunto, `PotEntity.add`/`serve`/`heated`, `SERVINGS`); JSON/texturas `tools/gen_cooking.py` .
- Comodidades: `info/InventorySort` (`sort(inv, desde, hasta)`, `sortFor` cofre/shulker/mochila; sentarse `seat` + `Decorations.sit`); botón ⇅ en `ScreenEvents.AFTER_INIT` de `DragonRealmClient` (usa `HandledScreenAccessor`).
- Botín por jugador: `world/PersonalLoot` (adjunto `DATA` en el cofre: tabla, semilla y lista por UUID; `personal`). Tumba: `world/Graves` (`bury` desde `mixin/PlayerDropMixin`, `spot`, `restore`). Variedad de comida: `farm/Diet` (adjunto `RECENT`, `factor`, `eaten` desde `mixin/PlayerEatMixin`) ; bolsas `farm/FoodBagItem` (`SMALL` 3 tipos/`LARGE` 6, `insert`, `next`, `eatFrom` pone `Diet.bagKinds` → sin castigo o `bagFactor`) + `client/FoodHud` (descripción y vista previa en la barra de hambre).
- Antorcha guardiana: `world/GuardianTorch` (`TorchEntity` se apunta en `ACTIVE` con `setWorld`/`markRemoved`; `blocks` desde `mixin/NaturalSpawnMixin` en `MobEntity.canSpawn` con NATURAL).
- Luz en la mano: `world/HandLights` (bloque `minecraft:light` a la altura de los ojos, `level` por objeto, `update` cada 2 ticks, `PLACED` por jugador; opción `HAND_LIGHT`).
- Frasco/vasija/banderines: `decor/Supplies` (`JarEntity.insert`/`take` + `client/JarRenderer`; botín de la vasija `gameplay/urn_contents`, toque de seda la deja entera; vasijas en `BetterDungeons`).
- Cosecha con clic, hojas rápidas y orbes juntos: `world/QualityOfLife` (`harvest`, `leavesAround` + cola `DECAY`/`tickDecay`, `gatherOrbs`).
- Encantamientos Leñador/Minero de vetas: `world/Excavation` (`onBreak`, `connected` BFS, `breakAll` con guardia `busy`); JSON `data/mimod/enchantment/timber|vein_miner.json` + tags de encantamiento.
- Brújula del explorador: `Dungeons.ExplorerCompass` (`targets` por dimensión, `cycle` agachado, `locate`, objetivo en CUSTOM_DATA `Target`/`Found`, rumbo en `inventoryTick`).
- Cofres grandes (cobre 9×4 … netherita 15×6; texturas `tools/gen_chests.py`): `storage/BigChests` (`BigChestBlock.cols/rows`, `BigChestEntity`, `BigChestHandler` con `ExtendedScreenHandlerType` dato cols*100+rows, kits `UpgradeKit.upgrade` en el sitio; madera = propiedad `WOOD` (`ChestWood`, `repaint` con tablones en `onUseWithItem`, `copy_state` en el botín, predicado `mimod:wood` en el objeto); modelo de 2 capas tablón vanilla + `*_chest_overlay_*` recortado) + `client/ChestScreen`. Madera nueva para cofres = entrada en `ChestWood` + `WOODS` de `gen_chests.py`.
- Maderas nuevas (secuoya, sauce, baobab, jacarandá; de otras dimensiones draconia/susurro/coralina con `Sapling` = suelos extra y hojas con luz; colocación `placed(..., mode)` surface/floor/layers/end): `world/Woods` (enum `Wood` registra 11 bloques cada una, `init` = descortezar/fuego/compost/árboles por bioma) + `tools/gen_woods.py` (JSON de escaleras/puertas/trampillas/vallas, texturas, etiquetas, recetas, botines y `configured_feature`).
- Cuevas raras (`magnetic_caves`, `toxic_caves`, `primal_caves`): `world/StrangeCaves` (`addTo` = puntos de ruido desde `VanillaBiomeParametersMixin`, rasgo `cave_patch`/`patch`, guantelete `pulse`, frasco `cloud`); JSON/texturas `tools/gen_caves.py` (tabla `CAVES`); criaturas en `DimensionMobs` (`add(null, …)`, rigs en `rigs_beasts.py`), raptor en `Mounts` (rig `raptor()`).
- Viñedos y bebidas: `farm/Winery` (`TrellisBlock` `advance`/`climb`/`pick` según `Seasons`; `Brew` = bebida, ingrediente y efecto; `BarrelEntity` `add`/`aged`/`pour`, `DAYS` por añada, componente `mimod:vintage`; copas seguidas `drink`/`LIMIT`); JSON/texturas `tools/gen_winery.py`. Bebida nueva = entrada en `Brew` + `DRINKS` + su envase en `VESSELS`.
- Barcos y aeronaves: `entity/Vessels` (`Kind` = vuela, bodega cols×filas, plazas, velocidad, giro, caja y asiento; `Vessel.drive` = física con W/S/A/D, `depth` flotación, `burn` combustible, `herd` animales con rienda, bodega con `BigChestHandler`; no son `MobEntity`) + `client/VesselRenderer` (gira piezas `prop…`/`rotor…`); rigs `vessels()` en `gen_rigs.py`, iconos/recetas/textos `tools/gen_vessels.py`.
- Saco de dormir/hamaca: `decor/SleepingBags` (`SleepingBagBlock` extiende `BedBlock` sin entidad de bloque; `keepSpawn` restaura el punto de reaparición tras `onUse`).
- Dimensión nueva (ver Abismo Marino `sea_abyss`): clave en `DragonRealmMod`, `ModBlocks.*_PORTAL`, `PortalLink` en `ModPortals` (+`ALL`), corte en
  `DragonRealmClient`, `Adventures.treasureLoot`, JSON de dimensión/tipo/ruido/biomas, tag de marco, logro y su lista en el test, `Story` (test cuenta 9 arcos).
  Criaturas acuáticas: respirar bajo el agua = tag `minecraft:can_breathe_under_water`; `FollowOwnerGoal` no admite `SwimNavigation`.
- Leviatán (serpiente de 50 bloques): `entity/LeviathanEntity` (`Pose` con `ticks`/`strike`, `choose`, `tickPose`, un método por ataque: `bite`/`grab`/`jet`/`breach`/`lash`/`whirlpool`/`roar`/`wreck`; `stalk` acecho, `appear` evento `LEVIATHAN_HUNT` de `DimensionEvents`, `waters` = sitio con agua más cercano, `swim` gira y avanza hacia donde mira).
  Cuerpo que sigue a la cabeza: `entity/SerpentBody` (nudos en servidor y cliente; interfaz `Owner`) + anim `trail` en `RigModel` (`spine`, fase = número de tramo; tramos = piezas sueltas `segN`, `LEVIATHAN_SEGMENT` px = `SEGMENT` bloques) + partes con posición propia `BigCreatures.tickParts(..., at)`. Poses que abren la boca: `gape` en `RigModel.pose`.
- Bosque del Ocaso (`dusk/`): `DuskForest` (adjunto `PROGRESS`, `Boss` en orden, `blocking`/`enforce` = zonas cerradas por bioma), `DuskBosses` (jefes; `beam` rayo instantáneo; base `DuskBoss` acredita con `credit`; hidra `RigPartHider` oculta `neck_N`), `DuskGear` (altares `ALTARS` con `summon`, trofeos `TROPHIES`, objetos con cargas `ChargedItem`, llave del laberinto), `DuskLabyrinth` (laberinto en la dimensión de `RandomDungeons`), `DuskFauna` (usa `Wildlife.animal`), `DuskFarm` (arbustos, tendedero + `client/DryingRackRenderer`, frasco). JSON/lang: `tools/gen_dusk.py` (orden de rasgos global `ORDER`); rigs en `rigs_people.py`/`rigs_fauna.py`.
- Partículas propias: `world/ModParticles` (registro; `shockwave(world, sitio, radio, color)` = onda en el suelo para golpes de área), movimiento en `client/ParticleStyles` (una fila `Style` por partícula), dibujos en `tools/gen_particles.py` (`FRAMES`; `vista salida.png` = hoja).
  Nueva = línea en los tres. Úsalas en vez de las vanilla en jefes, hechizos y criaturas; la de ambiente de cada bioma va en su JSON (`effects.particle`).
- Sonidos propios: `world/ModSounds` (`effect(...)` = constantes; `VOICES` = criatura → familia, tono, volumen; `roar(entidad, volumen)`, `breath(entidad, aliento, volumen)`); la voz la ponen `mixin/CreatureVoiceMixin` (herida, muerte, tono, volumen) y `AmbientVoiceMixin`, así que no escribas `getAmbientSound`/`getHurtSound`.
  Criatura nueva = su línea en `voice(...)` (o en `VANILLA_VOICES` del test si es persona). Audio en `tools/gen_sounds.py` (voces `VOICES`, `EFFECTS` nombre → función, volumen y subtítulo, bucles `AMBIENCE`, lejanos `distant`; solo unos: `python3 gen_sounds.py dragon cast_fire`, pero al añadir o quitar lánzalo entero: solo así escribe `sounds.json` y los subtítulos) con las piezas de `tools/synth.py` (`beast` = garganta + boca, `struck` = campana/cristal/piedra/metal, `whale`, `horn`, `reverb`…).
  Sin oído: `python3 gen_sounds.py medir` (duración y volumen) y `vista salida.png` (espectrogramas). Necesita `ffmpeg`. Ambiente por bioma: `ambient_sound`/`additions_sound` en su JSON (ocaso: `gen_dusk.py`).
- Cielos: `client/DimensionSky` (dibuja: degradado, estrellas, astros, bandas, fugaces) con los datos de `client/SkyDefinition` = `skies/<dimensión>.json`; se cambian en `SKIES` de `tools/gen_skies.py` (`body`/`band`/`sky`, parejas [día, noche]; `python3 gen_skies.py vista salida.png` = vista previa fiel sin abrir el juego).
  El horizonte es siempre el color de la niebla. Dimensión nueva sin techo = entrada en `SKIES` y en `SkyDefinition.DIMENSIONS` (test `openDimensionsHaveTheirOwnSky`).
- Dimensiones: portales en `portal/ModPortals`, estado del reino `realm/RealmDirector`; Nether: `nether/NetherMobs` (+ animales de granja hostiles `nether/NetherBeasts`: toro, oveja, gallina, conejo, cabra, extienden `Brawler`; rigs `nether_beasts()` en `rigs_fauna.py`);
  gólems de mena: `ore/OreGolems`; criaturas de aventura: `adventure/AdventureMobs`.
- Mundo extra: `world/Dungeons` (oleadas `CoreEntity.startWave/scaled`, correa `leash`/`LEASH` (doble si mide más de 4 de ancho), premio `finish`), `world/Underground`, `world/CrystalForest`, dificultad por avance `world/MobProgression`.
- Magia (B cambia, H grimorio = `client/GrimoireScreen`): `magic/Magic` (adjuntos `MANA`/`KNOWN`/`EQUIPPED`/`SELECTED`, `maxMana`, `Spell` = clase (30 a mano con `case` en `perform` + plantillas `Spell.TEMPLATES` × escuela con `generated`/`hit`/`buff`, lang generado), reglas del grimorio `problem`/`equip`, `StaffItem`/`SpellBookItem`, muros y lobos temporales; libros en `gen_items.py`; libros en botines a mano); HUD en `ClassScreen.renderMana`.
- Clases (tecla Y, habilidades Z/G/V): `rpg/Classes` (adjunto `CLASS`, pasivas `passives`, habilidades en `use`, esperas `READY_AT`, paquetes Choose/Use/Sync) + `client/ClassScreen` (pantalla y HUD).
- RPG extra: `rpg/Bestiary`, `rpg/Champions` (mobs élite), `rpg/HealthBars`, `rpg/Titles`, `rpg/WeaponUpgrade` (forja: armas = daño, herramientas = `PLAYER_MINING_EFFICIENCY` `MINING_PER_LEVEL`, texto de lo que da `bonus`); su ventana `rpg/ForgeScreenHandler` (`Action` = botón, `ready`, `Outcome` = sonido y mensaje, `take`/`home` = pieza de la mano) + `client/ForgeScreen`.
- Gremios: `guild/Guilds` (tareas por gremio, rangos `RANKS`, ventajas `applyPerks`, tablones `BoardBlock`); las tareas entran en
  `QuestManager.tracked` y al completarse llaman a `Guilds.onComplete`. Tablones en la plaza de `medieval_village()`.
- Panel de lo que miras: datos `info/LookInfo` (servidor/test) + `client/LookHud`; visor de recetas: `info/RecipeLookup` + `client/RecipeViewerScreen` (R/U en inventarios vía `HandledScreenAccessor.mimod$getFocusedSlot`); opciones del cliente: `client/ClientConfig`. Lista de objetos junto a los inventarios: `client/ItemPanel` (eventos de pantalla de Fabric, sitio en `UiLayout`).
- Mapa: datos `client/MapData` (colores por chunk; `sample` = tinte de bioma, relieve y profundidad del agua con `MapShading`; capa de cuevas `dim#cave` vía `layer`/`underground`), pantalla `client/WorldMapScreen` (M), minimapa `client/MiniMapHud` (N, `HudRenderCallback`; posición en `UiLayout`; `toEdge` = marca lejana en el borde). Puntos guardados `client/MapPoints` (`puntos.json` por mundo); la lista y las marcas del mapa son `Place` (tú, última muerte = `getLastDeathPos` de vanilla, puntos, piedras); flecha `Ui.marker`, rombo `Ui.pin`.
- Vida del aldeano (estilo MCA, ya hecha): `village/VillagerLife` (`Life` con nombre/personalidad/relaciones/cónyuge, `Action` TALK…DIVORCE en `act`, `SPOUSE`, regalo diario `spouseGift`/`giveSpouseGift`).
- Aldeanos: oficios en `village/ModVillagers`, `village/Townsfolk`. Jornaleros: `Townsfolk.HirelingEntity` (aspecto: `townsfolk()` en `gen_rigs.py`, variantes `skinN`/`fN` de mujer con material `CLEAR` para ocultar; el cliente elige con `townsfolkSkin`) (`act` FOLLOW/WORK_HERE/EXTEND/FIRE, panel `menu`/`openMenu` + `client/HirelingScreen`). Pantallas cliente en `client/*Screen`; ganchos en `mixin/` (yunque sin límite: `AnvilNoLimitMixin` + `AnvilScreenNoLimitMixin`).

## Generadores (`tools/`)
- Modelos en 5 archivos: `rigkit.py` (cajas, materiales, `build`, acabado doble resolución y `reduce` = 128 colores), `rigs_beasts.py` (familias `brute`, `ghost`, `stalker`, `crawler`, `crab`, `golem`, `creeper`, fuegos),
  `rigs_fauna.py` (animales, Nether, `spider`, mímico), `rigs_people.py` (`person`, `mage`, `knight`, gigantes sobre `brute` y jefes) y `gen_rigs.py` (dragones `DRAGONS`, aldeanos, vehículos, jefe final y la lista de trabajos `main`).
  Criatura nueva = reutiliza un cuerpo de familia con sus materiales y añádela a la lista de su archivo (`FAUNA`, `PEOPLE`) o a `main`. Todas llevan doble resolución (`creatureTexturesAreHighResolution`).
- `part(nombre, pivote, cajas, hijos, anim, fase, rot)`; nombres únicos entre hermanos (`mirror` cambia `_r`→`_l` y `_fr`→`_fl`; lo revisa el test de recursos); pivotes de hijos relativos al padre; tamaños enteros.
  Bípedo: cabeza -8..0, cuerpo 0..12, piernas desde 12, suelo y=24. Ayudas: `mirror`, `mirror_box`/`pair` (comparten textura), `four` + `paw`/`hoof` (patas), `shards` (pinchos), `ears`.
  Materiales: `solid`, `fur`, `fleece`, `feathers`, `hide` (lomo/costado/vientre/rayas; en las patas sin vientre), `scales`, `belly`, `cloth`, `torn` (bajo deshilachado), `plates`, `membrane` (aleta con nervios y borde mordido), `riveted` (metal), `rocky` (con vetas), `ore`, `crystal`, `bark`, `leafy`, `planking`, `wicker`, `canvas`, `rope`, `gradient`, `stripes`, `spotted`, `glow` (3 tonos). `held_items=True` muestra el objeto en la mano.
  Animaciones en `RigModel`: `head`, `leg`, `arm_*`, `wing`, `dragon_wing`/`dragon_tip`, `neck`, `tail`, `cape`, `tendril`, `bob`, `spin`, `jaw` (baja), `lid` (tapa que se abre hacia arriba al atacar), `crawl`, `hop`, `breathe`.
- Técnicas de estructuras (aprendidas de Explorify; licencia ARR, no copiar sus archivos): piezas jigsaw con varias variantes
  por pool (`size` > 1, `use_expansion_hack`), `processor_list` con reglas `random_block_match` (envejecer: musgo, grietas,
  caminos) o `minecraft:mossify_10_percent`, y en `structure_set` `frequency` + `exclusion_zone` (p. ej. lejos de `minecraft:villages`).
  Ya aplicado en `register()`: `variants=N` (plantillas `name`, `name_2`…; ver `variant_name`, `repaint`), procesador
  `mimod:weathering` (`write_weathering`) en todas, `frequency` y `exclusion_zone` de aldeas en las de superficie (`avoid_villages`).
- Técnicas de Ice and Fire CE (+ libs Uranus y Jupiter, LGPL-3.0; aprender, no copiar):
  dragones con crecimiento por edad (`AGE_TICKS` en DataTracker → etapas de tamaño), hambre, sueño, guarida (`HomePosition`)
  y tesoro; hitbox por partes (`MultipartPartEntity`: cabeza, cuello, alas, cola como entidades hijas que reenvían el daño);
  aliento como proyectiles "charge" + rayo de partículas; `DestructionManager` (los grandes rompen bloques al chocar);
  aldeanos y animales huyen de criaturas peligrosas (`IVillagerFear`, `IAnimalFear` + goal de huida);
  `ChainBuffer` para cola/cuello que se balancean con retardo; estatuas de piedra (gorgona) como entidad.
  Uranus: animaciones por clave (`Animation` id+duración, `AnimationHandler` sincroniza por paquete, `ModelAnimator`).
  Jupiter: configuración que se sincroniza servidor→cliente con pantalla propia.
- Repos de skills revisados (no hace falta volver): `Jahrome907/minecraft-agent-skills` (MIT) y `chouzz/minecraft-mod-dev` (sin licencia) apuntan a 1.21.11/26.x y NeoForge: no aportan aquí.
  De `yimeng-YM/minecraft-build-design` (MIT) sirven las reglas para estructuras: base oscura, paredes claras y marco medio; 10-30 % de bloque hermano para romper la textura (nunca en esquinas ni aleros);
  cada pared con algo salido o hundido 1; postes cada 3-5 bloques; aleros de 1-2; luz cada 8-10 bloques y áticos iluminados; todo alcanzable a pie desde la entrada.
- **Piezas de construcción** para estructuras en `tools/buildkit.py` (úsalas antes de poner bloques a mano): tejados `gable`/`hip`/`cone`, `disc`, `relief` (zócalo y pilastras 1 por fuera del muro),
  `battlement`, `window`, `cornice`, `columns`, `tent`, `tree`, `garden`, `lamp`/`light`/`hang`/`bracket`, `border(x0,z0,x1,z1)` (anillo con su lado), `stair`/`slab`/`fence`; en `gen_structures.py`:
  `building` (casa de entramado), `chapel`, `stall`, `round_tower`, `flood` (llenar de agua) y `Template.grow(margen, alto)` para vestir por fuera algo ya hecho.
  Las jigsaw **no recalculan vecinos**: `finish(t)` (lo llama `save`) une vallas, muros, cristales y escaleras. Los tests `structuresAreWellBuilt` (uniones, apoyos, bloques inexistentes; detalle en el log) y
  `bossesFitInTheirRooms` (≥ 60 celdas para el jefe) usan `StructureAudit`; estructura con núcleo nueva = su jefe en ese test. Paredes de `mimod:void_*` no tienen escaleras: `shape` usa piedra negra.
- `gen_structures.py`: no toca los botines de cofre que ya existen (varios se retocaron a mano); para rehacer uno, borra antes su JSON.
  Mundo normal (2): `lighthouse`, `abandoned_mine` (variantes por `MINE_PALETTES`, 2 pisos), `witch_tower`, `mountain_monastery`, `pirate_ship`, `gladiator_arena` (núcleo `Dungeons.ARENA_CORE`, oleadas `ARENA_WAVES`), `cursed_cemetery`; Abismo Marino: `abyss_temple`, `abyss_shipwreck` (`sink()` hunde una plantilla), `coral_ruins` (`Dungeons.ABYSS_THRONE`, `totalWaves` cuenta el jefe).
  Estructuras de dragones: `dragon_roost(element)`, `dragon_hoard_cave(variant)`, `dragon_hunter_camp()` (aldeano con `Offers` fijas en NBT).

## Rendimiento
- Medido con 20 jugadores y 300 criaturas (muestreo del hilo del servidor en un test temporal): lo caro era contar el inventario por misión
  (`QuestManager.checkPlayer`, ahora una vez y repartido por jugador) y buscar camino en `BigCreatures.scare` (tope `MAX_PATHS`).
  Trabajo por jugador: repártelo con `(ticks + player.getId()) % N`; nada de `Inventory.count` ni `getStructureContaining` dentro de un bucle.

## Trampas de los GameTests
- El mundo de prueba es plano, sin suelo (pon bloques tú) y en pacífico (los hostiles desaparecen al tick siguiente).
- La vida máxima de cualquier criatura está limitada a 1024 (usa Resistencia para hacerla más dura).
- Los atributos del equipo no se aplican con `tick()`: usa un modificador temporal.
- Para filtrar biomas usa `BiomeTags.IS_OVERWORLD` y la temperatura (`< 0.15F` frío), no `ConventionalBiomeTags`.
- Las entidades que vagan se caen de una plataforma sin paredes: pon cristal alrededor. Los voladores que eligen
  destinos al azar no deben bajar sobre el vacío (ver `AbyssalDragonEntity.groundY`).
- `FlightMoveControl` es lento (0,02 en el aire) y con inercia orbita su destino: el dragón abisal usa `SteeringMoveControl` (mezcla la velocidad hacia el destino y frena al llegar). Los proyectiles ignoran las partes de su dueño (`OwnPartsProjectileMixin`).
- Botines: los libros encantados al azar se ponen como `minecraft:book` + `enchant_randomly` (sobre `enchanted_book` sale vacío).
- Para hacer crecer árboles en un test, vacía antes el aire de alrededor (`setBlockState(AIR, 2|16)`): el área de prueba trae bloques que bloquean el primer árbol.
- Recién aparecidas, las criaturas no pueden buscar camino (no están en el suelo): espera unos ticks (`runAtTick`).
- `corruptedGolemGlowsAndWaveMobsStayNearTheCore` y `hungryPredatorsHuntAndHerbivoresEat` fallan a veces (inestables): recompila una vez antes de buscar el fallo.
- `initGoals` corre dentro del constructor padre: guarda los datos por tipo en mapas estáticos (`getType()` sí funciona ahí).
- Junto al área de prueba hay chunks sin cargar que frenan a las criaturas como un muro: las entidades se congelan al entrar en un chunk que no se actualiza: el dragón abisal elige destinos con `ServerWorld.shouldTickEntity` (`ticks`) y suelta el destino si se atasca (`SteeringMoveControl.stuck`).
- Los GameTests no ejecutan el cliente: un fallo en `DragonRealmClient.onInitializeClient` solo se ve al abrir el juego. Dos entidades con el mismo rig (p. ej. `hired_guard`) comparten capa; `Renderers.rig` la registra una sola vez.
- En procesadores de estructura (`world` = `ChunkRegion`) no uses `world.getBiome`: una pieza grande cae en chunks sin generar y el juego se cierra; usa `BiomePalette.biomeAt` (solo chunks a distancia ≤ 1 del centro; `isChunkLoaded` no basta).
