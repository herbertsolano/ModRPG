# Dragon Realm (Fabric 1.21.1)

Mod para Minecraft Java 1.21.1 (Fabric) que añade una dimensión con dragones y jefes.
Todo el texto está en español (`lang/es_es.json`). Al compilar se guarda como `en_us`, el idioma de base del juego: se ve en español con cualquier idioma y sin copias repetidas.

## Versiones (verificadas en meta.fabricmc.net)

| Componente  | Versión          |
|-------------|------------------|
| Minecraft   | 1.21.1           |
| Yarn        | 1.21.1+build.3   |
| Loader      | 0.20.1           |
| Fabric API  | 0.116.19+1.21.1  |
| Loom        | 1.17.21          |
| Gradle      | 9.9.3 (wrapper)  |
| Java        | 21               |

## Interfaz

Todas las ventanas comparten el mismo aspecto (pizarra con herrajes de latón) y se manejan igual:
- **Pestañas** a la izquierda: desde cualquier ventana saltas a guía, misiones, clase, árbol, progresión, grimorio, artefactos, diario, mapa, recetas y opciones. La misma tecla que abre una ventana la cierra.
- **Listas** con rueda, barra arrastrable, clic y flechas. Los textos largos se parten en líneas y nunca se salen del marco.
- **Cofres, mochilas, máquinas y almacenamiento** usan la misma ventana, con el botón de ordenar en el mismo sitio.
- **Modo creativo**: 7 pestañas propias (criaturas, armaduras, armas y herramientas, magia, comida, bloques y objetos).

## Contenido

### Dimensiones
| Dimensión | Portal (marco + objeto para encender) | Contenido |
|---|---|---|
| **Dragon Realm** (`mimod:dragon_realm`) | Piedra del End / ladrillos de piedra del End + **ojo de ender** | Islas tipo End, dragones del vacío, Ender Dragon |
| **Tierras del Vacío** (`mimod:void_lands`) | **Obsidiana dracónica** + **fragmento de amatista** | Terreno propio, 3 biomas, fauna, jefes |
| **Abismo de Sculk** (`mimod:sculk_abyss`) | **Obsidiana de sculk** + **fragmento de eco** | Cavernas de pizarra profunda y sculk con techo, 3 biomas, 6 enemigos, chilladores que invocan al Warden |
| **Islas del Cielo** (`mimod:sky_realm`) | **Bloque de cuarzo** (o cuarzo liso) + **pluma** | Islas flotantes con 3 biomas: **Islas flotantes** (hierba y árboles), **Jardines del Cielo** (cerezos, flores, abejas, conejos y ciervos) y **Agujas Heladas** (nieve, pinchos de hielo, osos polares y esqueletos glaciales); **nubes sólidas** (no hay daño por caída sobre ellas), **rocs** (pájaros gigantes) y el **templo del viento** |
| **Abismo Marino** (`mimod:sea_abyss`) | **Ladrillos de prismarina** o **prismarina oscura** + **concha de nautilo** | Océano casi sin tierra (solo asoman las montañas) con 2 biomas: **Profundidades de coral** (agua turquesa) y **Fosa abisal** (oscura, guardianes y el jefe **Leviatán**); **mantas abisales** como montura submarina |

Marco vertical como el del Nether (interior de 2×3 a 21×21). Llegas a una plataforma en (0, 0) con portal de vuelta;
al volver apareces en el portal del overworld por el que entraste. Marcos válidos: `data/mimod/tags/block/*_portal_frame.json`.

### Tierras del Vacío
Bloques propios: obsidiana dracónica (marco del portal), piedra del vacío (+ ladrillos), tierra y pasto del vacío, ceniza dracónica, tronco/tablas/hojas/brote
del vacío, flor del vacío, bloque y racimo de cristal dracónico (vetas brillantes bajo tierra).

| Bioma | Superficie | Vegetación | Fauna |
|---|---|---|---|
| Bosque del Vacío | pasto del vacío | árboles y flores del vacío | Bisonte del Vacío |
| Páramo de Ceniza | ceniza dracónica | rocas, árboles sueltos | Ave de Ceniza |
| Campos de Cristal | tierra del vacío | racimos y rocas de cristal | Liebre de Cristal |

### Enemigos
| Entidad | Vida | Habilidades |
|---|---|---|
| Dragón del Vacío | 40 | Picados y bolas de aliento de dragón. Aparece alrededor de los jugadores en ambas dimensiones. |
| Caballero Dracónico | 250 | Embestida, onda sísmica; al 50 %: furia y llama 2 dragones. |
| Hechicero del Vacío | 200 | Colmillos y vex, bolas de fuego de dragón, teletransporte, levitación. Suelta **fragmentos del vacío** y, con un 15 %, uno de los tótems nuevos al azar. |
| **Titán del Vacío** | 900 | Jefe gigante (único con barra de vida): pisotón sísmico, lluvia de meteoros; al 50 %: resistencia y llama 3 dragones. Vetas y ojos que brillan. |
| Vigía del Vacío | 30 | Armadura vacía con un ojo. Si te ve (16 bloques): fatiga minera 30 s y lentitud I 10 s. Aparece en los 3 biomas. |
| Ballestero del Vacío | 32 | Ballesta (40 % encantada: carga rápida, multidisparo o perforación). Nunca suelta la ballesta. |
| Acechador Cristalino | 26 | Ballesta (25 % encantada) con flechas de veneno. Nunca suelta la ballesta. |
| Dragón Abisal | 80 | Modelo propio (alas articuladas, cola, cuernos). Vuela alto, da vueltas sobre ti lanzando un abanico de llamas y baja en picado a morder. Aparece en los 3 biomas. |

En las Tierras del Vacío los monstruos aparecen con cualquier luz del cielo (solo las antorchas lo impiden).

### Abismo de Sculk (dimensión del Warden)
Cavernas oscuras (sin cielo) con suelo de sculk, venas y catalizadores de sculk, chilladores (pueden invocar al Warden),
geodas de amatista y menas. Biomas: **Cavernas de Sculk**, **Huecos del Eco** (sculk también en el techo) y
**Profundidades Silenciosas** (toba). Los monstruos aparecen con cualquier luz.

| Entidad | Vida | Habilidad | Botín |
|---|---|---|---|
| Acechador de Sculk | 30 | rápido; su golpe da Oscuridad 4 s | sculk, a veces fragmento de eco |
| Bruto de Sculk | 80 | tanque con armadura 8; lanza al objetivo por los aires | sculk, huesos, 25 % fragmento de eco, 10 % catalizador |
| Ácaro de Sculk | 6 | pequeño, va en grupos; da Hambre | vena de sculk |
| Reptador Abisal | 26 | ciempiés que trepa paredes; su mordida da Lentitud II | hilo, ojo de araña |
| Espectro del Eco | 20 | calavera voladora que atraviesa paredes; da Debilidad | membrana de phantom, fragmento de eco |
| Arquero del Eco | 24 | esqueleto con arco; flechas de Oscuridad + Lentitud | huesos, flechas, fragmento de eco |

### Estructuras
En los cofres del mod lo común (comida, antorchas, lingotes…) sale el doble de veces, así que lo valioso (diamantes, tótems, gemas, equipo encantado) aparece la mitad de veces.

| Estructura | Dónde | Contenido |
|---|---|---|
| Ruinas del Vacío | Tierras del Vacío | templo en ruinas, 1 cofre y generador de Vigías; dentro aparecen más Vigías y ballesteros |
| Atalaya del Vacío | Tierras del Vacío | torre de 3 pisos, 2 cofres y generador de Ballesteros; dentro aparecen más ballesteros |
| **Fortaleza del Vacío** | Tierras del Vacío | muralla con 4 torres (generadores de ballesteros), patio y torre del homenaje de 3 pisos: armería, biblioteca con mesa de encantar y sala del trono; 6 cofres y piedra de viaje en lo alto |
| **Ciudadela del Dragón** | Reino del Dragón | isla **flotante** (altura 96) con muralla, 4 santuarios con cofre y templo de 2 pisos (blaze y wyvern); 7 cofres y piedra de viaje en el tejado |
| **Catedral de Sculk** | Abismo de Sculk | nave enterrada con columnas, 4 capillas con cofre, altar con catalizador y 2 cofres, túnel de entrada; generadores de acechadores y arqueros |
| Campamento de viajeros | mundo normal | tienda, cama, fogata, cofre y piedra de viaje |
| Ruina de piedra | mundo normal | muros rotos con musgo, cofre (puede traer un tótem de inmortalidad) y piedra de viaje |
| Cabaña abandonada | bosques y taigas | cabaña de abeto con mesa, horno, estanterías y cofre; zombis y esqueletos alrededor |
| **Mazmorra** | mundo normal | sala de ladrillo con el **núcleo de mazmorra**: al acercarte lanza **6 oleadas** (zombis y esqueletos → arañas y mini monstruos → cíclope, zombis y bruja → vindicadores, esqueletos y mini enderman → cíclope, esqueletos wither, blaze y evocador → **un jefe al azar debilitado**); al vencer la última se vuelve un **cofre** con diamantes, manzanas doradas, cristales, etc. Con la dificultad del mundo (días) cada 2 niveles sale un monstruo más por oleada, y al terminar da +30 de experiencia por nivel y, desde el nivel 2, cristales de refinado extra. Si te alejas, se reinicia. Los monstruos de las oleadas (de todas las estructuras con núcleo, altar o trono) **no se alejan**: si pasan de 14 bloques del núcleo, vuelven a él. Los jefes de mazmorras y altares aparecen donde quepan (si no hay hueco, rompen el techo) y no se asfixian |
| **Torre del mago** | llanuras, bosques, taigas y montañas | torre de 5 pisos con bibliotecas, cofres de **libros encantados raros** (nivel 30-39 y de tesoro) y brujas; arriba, el **altar del mago** invoca al **Archimago** (jefe, 300 de vida) y al vencerlo se vuelve un cofre aún mejor |
| **Barco hundido del vacío** | océanos | casco roto de madera del vacío en el fondo con 3 cofres anegados y ahogados |
| **Templo del viento** | Islas del Cielo (altura 140) | plataforma de nubes con 8 columnas de cuarzo, faro, 3 cofres (plumas de roc, élitros, tótem del viento) y generador de rocs |
| **Ciudad enana** | bajo tierra (altura −24) | gran sala de pizarra con canal de lava, 3 casas con cofre y 3 forjas, cada una con un **herrero enano** |
| **Pozo de los deseos** | llanuras, bosques, taigas, desierto | pozo de piedra con techo y el bloque **pozo de los deseos** en el centro |
| **Geoda de cristal** | bajo tierra (altura −40) | geoda gigante de basalto, calcita y amatista con **cristales luminosos**; en el fondo, el **corazón de cristal** invoca al **gólem de cristal** |
| **Bastión del Rey Piglin** | todo el Nether (altura 40) | torre de piedra negra con oro, 6 cofres, piglins y sabuesos de magma; en la azotea, el **trono** invoca al **Rey Piglin** |
| **Castillo del Emperador** | llanuras, prados y sabanas (muy raro) | castillo gigante de 63×63: barbacana con rastrillo, muralla con paso de ronda, 4 torres redondas con cofres, patio con cuadras, forja, pozo y jardín, y la torre del homenaje con el **Trono del Emperador**. Al acercarte lanza oleadas con **todos los monstruos del juego** (vanilla y del mod, de 10 en 10, de más débil a más fuerte) y al final sale el **Emperador del Castillo**: 1024 de vida (el máximo del juego), 30 de armadura y Resistencia permanente, onda sísmica cada 8 s, llama a monstruos cada 15 s; bajo la mitad de vida invoca un jefe del mod debilitado, gana Fuerza II y Resistencia II y lanza bolas de fuego de dragón. El trono se vuelve un cofre con netherita, estrellas del Nether, élitros, tótems y más |
| **Templo submarino** | océanos profundos | pirámide de prismarina oscura con conducto, 4 cofres (corazón del mar, tridente…) y **guardianes del vacío** (50 de vida, su rayo marchita y oscurece) |

**Brújula del explorador** (brújula, 4 mapas y 4 esmeraldas): clic derecho y apunta a la estructura del mod más cercana
que aún no hayas buscado (cada uso busca una nueva) y dice a cuántos bloques está.

**Eventos al azar** (cada noche en el mundo normal): **luna de sangre** (10 %, los monstruos salen con Fuerza y Velocidad y **aparecen muchos más** cerca de cada jugador, hasta 30 alrededor),
**lluvia de meteoritos** (10 %, caen del cielo envueltos en llamas con estela de humo y, al tocar el suelo, explotan dejando magma y un mineral de premio que no se quema) e **invasión del vacío** (8 %, llegan
ballesteros y vigías del vacío). Duran la noche. Los op pueden forzarlos con `/evento sangre|meteoros|invasion|asedio|eclipse|fin`.

**Eclipse** (2 % por noche, o `/evento eclipse`): aparecen **todos los jefes a la vez** cerca de un jugador, **debilitados**
(mitad de vida y 40 % menos de daño) y brillando.

**Asedio a la aldea** (6 % por noche si estás en una aldea, o `/evento asedio`): llegan **3 oleadas** desde fuera del pueblo
(saqueadores y vindicadores → ballesteros y vigías del vacío → devastador con escolta), con barra de jefe que muestra lo que
queda. Si las vences: **Héroe de la aldea** (20 min, mejores precios) y **16 esmeraldas**. Si todos se alejan o amanece, los
atacantes se retiran.

El Reino del Dragón tiene ahora su propio bioma (Tierras Altas del Dragón, copia de las tierras altas del End), así que
la ciudadela y la draconita ya no aparecen en el End vanilla.

Cofres: armadura de cuero > cota de malla > hierro > oro > diamante > vacío > netherita (cuanto más rara, menos probable;
30 % encantada), además de fragmentos, lingotes, diamantes, etc. Se regeneran con `python3 tools/gen_structures.py`.

Todas están **construidas al detalle**: zócalo oscuro, muros con relieve, tejados con alero, ventanas, luces e interiores a los que se
llega andando; las salas de jefe tienen sitio de sobra para el más grande. Las estructuras **envejecen** al generarse (musgo y grietas al azar), las de superficie **no salen pegadas a las aldeas**
y la mazmorra, la ruina de piedra y el campamento bandido tienen **3 variantes** cada una (otra paleta u otra disposición).

### Minas abandonadas (mundo normal)
Solo aparecen dentro de las minas abandonadas, bajo tierra y a oscuras.

| Entidad | Habilidad | Botín |
|---|---|---|
| Minero Perdido | pico (no lo suelta); su golpe da hambre | carbón, antorchas, hierro en bruto, a veces diamante |
| Tejedora de las Minas | araña pequeña; al morder puede dejarte en una telaraña | hilo, ojos de araña, telaraña |
| Ánima del Pozo | espíritu que atraviesa paredes; su toque ciega | polvo de piedra luminosa, lágrima de ghast |
| Limo de Mineral | se divide como un slime | los pequeños sueltan carbón, cobre, hierro u oro en bruto |

Progresión: Caballero → Hechicero → Titán (Tierras del Vacío) → Ender Dragon (Dragon Realm, da **+1 corazón**, máx. 10) → se repite.

Toda Ender Dragon (también la del End) suelta **1 corazón del dragón** al jugador más cercano.

### Equipo
| | Fabricación | Notas |
|---|---|---|
| Espada, hacha, pico del vacío | fragmentos del vacío + palos | entre diamante y netherita |
| Armadura del vacío | fragmentos del vacío | defensa de diamante, dureza 2.5; **−10 % de daño de enemigos del mod por pieza** |
| Espada del Wither | 2 esencias del Wither + espada de netherita (sin forma) | 7 de daño; aplica Wither II al golpear; el Wither suelta 1-2 esencias |
| Espada del dragón | 2 corazones del dragón + palo (en columna) | 9 de daño; **+30 % contra enemigos de las Tierras del Vacío** |
| Mazos (madera, piedra, hierro, oro, diamante, netherita, vacío, Wither, dragón) | 5 del material + 2 palos (`MMM / MSM / ·S·`); netherita en la mesa de herrería; Wither/dragón: mazo de netherita + 2 esencias/corazones | rompen 3x3 (agachado: 1 bloque) |
| Lingote del Warden | el Warden suelta **exactamente 1** por muerte | |
| Armadura y espada del Warden | pieza de netherita + lingote del Warden + fragmento de eco (mesa de herrería) | defensa de netherita, dureza 4; **−15 % de daño del Warden por pieza** (set: −60 %, también la onda sónica); el casco quita la Oscuridad; **las botas no hacen ruido ni vibraciones**; la espada (10 de daño) hace **+15 % al Warden** |
| Armadura del Wither | pieza de netherita + esencia del Wither + rosa del Wither (mesa de herrería) | defensa de netherita, dureza 3.5; **quien te golpea recibe Marchitamiento 2 s** (II con el set completo) |
| Obsidiana dracónica ×5 | 4 obsidianas en cruz + 1 corazón del dragón en el centro | marco del portal a las Tierras del Vacío |
| Obsidiana de sculk ×8 | 8 obsidianas alrededor de 1 fragmento de eco | marco del portal al Abismo de Sculk |
| Cristal de refinamiento | 4 fragmentos de amatista en cruz + 1 diamante | sube un nivel la rareza del objeto de la otra mano |
| Libro de misiones | libro + papel (también se da al entrar por primera vez) | clic derecho = pantalla de misiones |

### Aspecto de las armaduras
Los 15 sets tienen modelo propio con volumen, no solo color: el **Vacío** es un caballero de visor en T con cristales en la espalda, el **Warden** es su propia piel:
miras desde dentro de sus fauces, con las antenas en alto y el corazón latiendo tras las costillas, la **umbrita** crece en grandes cristales por la cresta, los hombros y la espalda,
la **resonita** es un caballero órgano con tubos de latón, diapasones y altavoces que laten, el **leviatán** lleva hombreras de concha, cuernos de coral, un señuelo que alumbra,
aletas en la espalda y los brazos y una cola en media luna, el **Wither** tres cráneos, el **jade** es un samurái con media luna de oro, el **granate** un hoplita
con penacho y capa, el **ópalo** tiene alas de pluma, los de **escamas de dragón** usan la cabeza del dragón por yelmo y alas plegadas, y la **armadura definitiva**
lleva una corona de fragmentos que gira tras la cabeza. Las gemas y los visores brillan en la oscuridad; los adornos de herrería y el espejo de apariencia siguen funcionando.

### Rareza y habilidades de las espadas
Todo objeto **no apilable** que fabricas (mesa de trabajo o herrería; armas, armaduras, herramientas…) recibe una rareza:
**Común 50 %**, Poco común 28 %, Rara 14 %, Épica 6 %, **Mítica 2 %** (la herrería conserva la rareza del objeto base).

- **Atributos al azar:** las armas, armaduras, herramientas, arcos y escudos ganan tantos atributos extra como su rareza (Poco común 1 … Mítica 4), más fuertes cuanto más rara: daño, velocidad de ataque, vida, armadura, dureza, velocidad, suerte, resistencia al empuje, eficiencia de minado o alcance. Al subir la rareza con el cristal se vuelven a tirar.
- **Botín:** el equipo de cofres, monstruos y pesca también sale con rareza y atributos.
- **Vida desde el inventario:** las armas y herramientas que dan vida (atributo de rareza o zafiro engastado) te la dan también guardadas en el inventario, no solo en la mano, hasta un tope de **10 corazones** (opción «Corazones del inventario», 0–40).
- **Nombre en color:** verde (poco común), celeste (rara), morado (épica) y dorado (mítica).
Se ve en la descripción y se sube con el **cristal de refinamiento**.

Las espadas, hachas, tridentes, arcos y ballestas de rareza baja **no siempre traen habilidad**: Común 25 %, Poco común 45 %, Rara 70 %, Épica y Mítica 100 %.
La descripción avisa «Sin habilidad»; al refinarla con el cristal se vuelve a tirar la probabilidad del nuevo nivel.

**Clic derecho** con cualquier espada o hacha (vanilla o del mod) lanza su habilidad; tridentes, arcos y ballestas
la lanzan con **Mayúsculas + clic derecho**; más rareza = menos espera
(enfriamiento ×1 / ×0.85 / ×0.7 / ×0.55 / ×0.4).

Cada habilidad tiene una **categoría: E, D, C, B, A, S o SS** (de más floja a más fuerte). Al **fabricar** una espada
con habilidad se tira una al azar: **mejor material y más rareza = más probabilidad de categorías altas**
(madera común: casi siempre E–C; espada del mod mítica: A, S y SS son frecuentes). Al **refinarla** con el cristal se
tira otra y solo se cambia si no es de categoría más baja. Las armas de botín o creativo usan la habilidad de su
material (hachas igual que la espada del mismo material; tridente Trueno; arco y ballesta Escarcha; madera/piedra Embestida, hierro Torbellino, oro Frenesí, diamante Corte cruzado, netherita Infierno,
vacío Paso del vacío, Wither Ola marchita, dragón Aliento de dragón, Warden Rugido sónico).

| Cat. | Habilidad | Efecto | Espera (común) |
|---|---|---|---|
| E | Embestida | te lanzas hacia delante | 5 s |
| E | Salto | saltas muy alto y caes despacio | 6 s |
| E | Guardia | Resistencia I 5 s | 15 s |
| D | Torbellino | golpe a todos los enemigos alrededor | 8 s |
| D | Respiro | Regeneración II 5 s | 20 s |
| D | Filo venenoso | Veneno II y daño en 4 bloques | 10 s |
| C | Frenesí | Velocidad II y Prisa II 8 s | 20 s |
| C | Corte cruzado | daño y empuje fuerte delante | 10 s |
| C | Escarcha | congela, Lentitud III y daño en 5 bloques | 11 s |
| B | Infierno | fuego y daño alrededor | 12 s |
| B | Paso del vacío | teletransporte de hasta 8 bloques | 8 s |
| B | Trueno | rayo sobre el enemigo más cercano (12 bloques) | 15 s |
| A | Ola marchita | Marchitamiento II en 6 bloques | 12 s |
| A | Sed de sangre | daño en 5 bloques y te cura la mitad | 15 s |
| A | Gravedad | atrae a los enemigos en 10 bloques y los ralentiza | 13 s |
| S | Aliento de dragón | abanico de 5 bolas de fuego | 15 s |
| S | Meteoro | meteoro donde miras (24 bloques): daño doble y fuego | 18 s |
| S | Tormenta de filos | gran daño en 6 bloques y Fuerza II 10 s | 20 s |
| SS | Rugido sónico | onda de 15 bloques que ignora la armadura | 16 s |
| SS | Juicio | rayos sobre hasta 5 enemigos en 14 bloques | 25 s |
| SS | Tiempo detenido | casi paraliza y debilita a los enemigos en 12 bloques 5 s | 30 s |

### Pociones combinadas
Duran un 50 % más que antes. Con **polvo de piedra luminosa** pasan a **nivel II** (cada efecto sube un nivel; como en
vanilla, la de nivel II dura menos: 2/3 de la normal). Funcionan también como arrojadizas y persistentes.

| Poción | Receta (destilado) | Efectos |
|---|---|---|
| del berserker | fuerza + azúcar | Fuerza, Velocidad (4:30) |
| del guardián | regeneración + lingote de hierro | Resistencia, Regeneración |
| del explorador | visión nocturna + cristales de prismarina | Visión nocturna, Respiración acuática, Velocidad |
| del fénix | resistencia al fuego + lágrima de ghast | Resistencia al fuego, Regeneración II |
| de las sombras | invisibilidad + pata de conejo | Invisibilidad, Velocidad II, Salto |
| del caminante del vacío | caída lenta + fragmento del vacío | Caída lenta, Salto II, Velocidad |
| del minero | visión nocturna + fragmento de amatista | Prisa II, Visión nocturna |
| de furia del dragón | del berserker + vara de blaze | Fuerza II, Resistencia, Resistencia al fuego |
| de la decadencia | debilidad + rosa del Wither | Marchitamiento, Debilidad, Lentitud |

Todas admiten pólvora (arrojadiza), aliento de dragón (persistente) y flechas con efecto.

### Bonus de set completo
Con las **4 piezas** del mismo material del mod (se ve en la descripción de cada pieza):

| Set | Bonus |
|---|---|
| Vacío | Velocidad I y Salto I |
| Warden | Visión nocturna |
| Wither | Fuerza I |
| Umbrita | Prisa minera II |
| Draconita | Resistencia al fuego; con **Mayúsculas al caer, planeas** |
| Resonita | Resistencia I |
| Jade | Regeneración I |
| Ópalo | Respiración acuática y gracia del delfín |
| Granate | Fuerza I |

### Jefes finales
Se invocan usando su **ofrenda** en el suelo; tienen **barra de jefe** y, bajo la mitad de vida, una **segunda fase**.
Sueltan cristales de refinamiento, una gema encajable y un tótem nuevo, además de su botín.

| Jefe | Ofrenda (receta) | Dónde | Vida | Segunda fase | Botín extra |
|---|---|---|---|---|---|
| Rey Cíclope | Corona del cíclope (4 ojos de cíclope, 4 bloques de oro, bloque de diamante) | cualquier dimensión | 600 | llama a 2 cíclopes, Velocidad, pisotón el doble de seguido | ojos de cíclope, bloques de oro |
| Reina Sculk | Corazón de sculk (4 fragmentos de eco, 4 catalizadores, resonita) | Abismo de Sculk | 675 | onda sónica cada 5 s (siempre: Oscuridad al golpear y ácaros cada 8 s) | fragmentos de eco, resonita, catalizador |
| Archimago | altar del mago (en lo alto de la torre del mago) | torre del mago | 450 | llama a 2 vigías del vacío y gana Velocidad II | libros encantados raros |
| **Rey Piglin** | trono (azotea del bastión del Rey Piglin) | Nether | 675 | llama a **2 brutos piglin**, gana Fuerza y lanza **3 bolas de fuego** cada 3 s | netherita, bloques de oro, plantilla de netherita |
| **Gólem de cristal** | corazón de cristal (fondo de la geoda) | mundo normal, bajo tierra | 330 | Resistencia II y **estallido de cristal** cada 5 s (6 de daño y Lentitud a 6 bloques); siempre ralentiza al golpear | cristales luminosos, amatista, diamantes |
| Señor del Vacío | Sello del vacío (4 fragmentos del vacío, 4 umbritas, ojo de Ender) | Tierras del Vacío | 750 | llama a 3 ballesteros y gana Resistencia II (hechizos del hechicero) | fragmentos del vacío, umbrita, estrella del Nether |

### Bosque de cristal (bioma del mundo normal)
Aparece en lugar de la mitad de los bosques de abedules: hierba turquesa, hojas lilas, agua celeste, destellos en el aire
y **cristales de dragón** brotando del suelo. Viven liebres de cristal y **grifos**.

### Monturas domables
Se domestican **dándoles su comida** (1 de cada 3 intentos; corazones al conseguirlo). Ya domadas te siguen, te defienden,
se curan con su comida y se montan con **clic derecho** (agachado: sentarse). No necesitan silla.

| Montura | Dónde | Comida | Cómo es |
|---|---|---|---|
| **Lobo gigante** | taigas y nieve | carne | muy rápido, gran salto (barra de salto como el caballo), poco daño por caída |
| **Escarabajo del vacío** | Tierras del Vacío | flor del vacío o fruta coral | lento, mucha armadura, **trepa paredes**, sin daño por caída |
| **Grifo** | bosque de cristal, prados y colinas | conejo, pollo o bacalao | **vuela** hacia donde miras (como el dragón) |
| **Manta abisal** | Abismo Marino (en el agua) | bacalao, salmón o pez tropical | **nada** hacia donde miras (también arriba y abajo); el jinete respira bajo el agua y tiene visión nocturna y gracia del delfín |

**Niveles**: monturas y mascotas domadas ganan experiencia cabalgando (1 por segundo en movimiento) y al rematar
enemigos (5). Suben hasta el **nivel 5** (30, 120, 270, 480 y 750 de experiencia): cada nivel da +10 % de vida, +4 % de
velocidad y +10 % de daño, y al subir se curan del todo.

**Mascotas que pelean** (no se montan; clic derecho con la mano vacía: sentarse/seguir):

| Mascota | Dónde | Comida | Qué hace |
|---|---|---|---|
| **Zorro de fuego** | sabanas y badlands | bayas dulces o luminosas | ataca a tus enemigos y los **prende fuego**; inmune al fuego |
| **Búho** | bosque oscuro, taigas y bosque de cristal | ojo de araña o conejo | cada 2 s **marca (brillo) a los monstruos** a 16 bloques y te avisa cuántos hay |

### Mascota y montura: dragón domado
El **huevo de dragón abisal** lo suelta siempre el Señor del Vacío y, con un 10 %, el Dragón Abisal (si lo mata un
jugador). Úsalo en el suelo: nace una **cría que es tuya**. Te sigue, defiende y ataca a lo que tú atacas.
- **Sube de nivel (1 a 10)** matando (experiencia = vida del enemigo) o comiendo **carne** (clic derecho; también cura).
  Cada nivel: +8 de vida (28 → 100), +1 de daño (4 → 13) y **crece** hasta el tamaño de un dragón abisal.
- Clic derecho con la mano vacía: sentarse / levantarse.
- **Nivel 10: montura voladora.** Clic derecho (sin agacharte) para subir; vuela hacia donde miras (mira arriba para
  subir y abajo para bajar). Mayúsculas para bajarte. No recibe daño por caída ni por fuego.
- **Hambre y edad**: el hambre baja con el tiempo (la carne la llena); bien comido, **crece solo** con la edad
  (+4 de experiencia por minuto). Con hambre a 0 se debilita.
- **Guarida y tesoro**: clic derecho con un **lingote de oro** marca su guarida. De noche vuelve allí y **duerme**
  (se cura). Con **4 o más bloques de oro** a 3 bloques de la guarida, cerca de ella tiene Regeneración y Fuerza.
- **Aliento de fuego** desde el nivel 5: chorro en cono contra su objetivo cercano (no daña a su dueño ni a sus mascotas).

**Criaturas grandes** (dragón abisal y jefes): el dragón abisal tiene **hitbox por partes** (cabeza ×1,5 de daño,
alas ×0,8, cola ×0,6) y un **chorro de fuego** de cerca (bolas de fuego de lejos). Aldeanos y animales **huyen** de
dragones y jefes, y los jefes enormes **rompen bloques blandos** al chocar (si `mobGriefing` está activo). Las colas se
**arrastran al girar** y las mandíbulas y cabezas se lanzan al morder.

### Progresión abierta (7 líneas)
No hay nivel único, clases ni talentos: siete **líneas** suben por separado según lo que hagas, **sin nivel máximo**
(las ventajas dejan de crecer en el nivel 50). Tecla **L** (configurable) abre la pantalla con cada línea, su nivel y su
barra. Cada nivel pide 40 + 20 × nivel de experiencia. Se conserva al morir.

| Línea | Sube con | Ventaja por nivel |
|---|---|---|
| **Combate** | matar monstruos (la mitad de su vida), misiones de matar | +0,5 % de daño del arma por nivel (hasta +25 %); +½ corazón cada 5 niveles |
| **Magia** | habilidades de espada (+5), encantar en la mesa (+10 por nivel gastado) | −1 % de enfriamiento de habilidades (hasta −40 %) |
| **Comercio** | cada trato con aldeanos (+4) | 1 % de que te devuelvan 1 esmeralda (hasta 30 %) |
| **Agricultura** | cosechar cultivos maduros (+2) | 2 % de cosecha doble (hasta 60 %) |
| **Artesanía** | fabricar o fundir (1 por objeto, hasta 8), misiones de conseguir | +1 % de velocidad al picar |
| **Exploración** | bioma nuevo (+15), estructura nueva (+50), misiones de explorar y viajar | +0,4 % de velocidad; +1 bloque de caída sin daño cada 10 |
| **Relaciones** | cada subida de relación con un aldeano (×2) | +1 a cada subida de relación cada 10 niveles |

### Reputación con las aldeas
Se ve en la pantalla de progresión (I). **Sube**: vencer un asedio (+100), completar misiones (+5), comerciar (+1 por trato) y
matar saqueadores (+3). **Baja**: herir aldeanos (−5), matar aldeanos (−50) o gólems de hierro (−25).

| Nivel | Puntos | Efecto al comerciar |
|---|---|---|
| Odiado | −300 o menos | **no comercian contigo** y los **gólems de hierro te atacan** |
| Mal visto | −299 a −100 | precios **+50 %** |
| Neutral | −99 a 99 | — |
| Amigo | 100 | precios −10 % |
| Aliado | 300 | −20 % y **tratos raros**: cristal de refinamiento (20 esmeraldas) y núcleo de tótem (12) |
| Héroe | 600 | −30 %, además manzana de oro encantada (32 esmeraldas + diamante) y libro de Reparación (24); título **Héroe de las Aldeas** |
| Leyenda | 900 | −35 % y **tótem de la inmortalidad** (40 esmeraldas) |

Cada día la reputación negativa sube **+10** (te van perdonando). La pantalla de progresión muestra cuántos puntos faltan para subir.

### Mejora de armas (+1 a +10)
**Forja de mejora** (cristal de refinamiento, yunque y 5 lingotes de hierro): clic derecho abre su ventana con la pieza de tu mano ya colocada
(al cerrar vuelve a su hueco). Tiene tres mejoras: **nivel**, **rareza** (1 cristal, cambia los atributos extra) y **gemas**. Muestra lo que ganas,
la probabilidad, el coste y qué pasa si falla; los cristales se toman del inventario. Suben de nivel espadas, hachas, dagas, lanzas, guadañas,
tridente, maza, arco, ballesta, herramientas y báculos. Cuesta 1-4 **cristales de refinamiento** (más cuanto más alta)
y cada nivel da **+0,6 de daño** (o **+6 % de daño de flecha** en arcos y ballestas); la descripción muestra «Mejora +N».

| Hacia | +1 | +2 | +3 | +4 | +5 | +6 | +7 | +8 | +9 | +10 |
|---|---|---|---|---|---|---|---|---|---|---|
| Éxito | 100 % | 100 % | 90 % | 80 % | 70 % | 60 % | 50 % | 40 % | 30 % | 20 % |

Si falla desde +3 o más, el arma **baja un nivel** (los cristales se gastan igual). Llegar a +10 da el título **Maestro Herrero**.

### Títulos
Salen **delante del nombre** (sobre la cabeza, en la lista de jugadores y en el chat). Se cambian con el botón
**Cambiar** de la pantalla de progresión (pasa al siguiente que tengas; tras el último, ninguno).
Aventurero (suma de niveles de las líneas 25), Veterano (70), Leyenda (una línea a nivel 50), Cazajefes (los 5 jefes), Azote del Vacío (Señor del Vacío),
Matamagos (archimago), Señor de las Bestias (las 5 monturas y mascotas), Explorador (mazmorra, torre del mago y templo
submarino), Héroe de las Aldeas (reputación de héroe) y Maestro Herrero (arma a +10).

### Diario del explorador
Libro, brújula y pluma. Cada criatura que matas queda anotada (aunque no lleves el diario y aunque mueras): clic derecho
abre una página por criatura con cuántas has matado, su **vida**, el **botín** que le has visto soltar y los **biomas**
donde la encontraste.

### Misiones diarias
Capítulo **Diarias** en el libro de misiones: cada día del mundo salen **3 misiones** nuevas (las mismas para todos),
elegidas de 12 (matar zombis, esqueletos, creepers, arañas, endermans, un cíclope o gusanos de mina; conseguir hierro,
carbón, trigo, oro o diamantes). Dan esmeraldas o un cristal de refinamiento y experiencia de nivel. Al cambiar el día
se borran las del día anterior.

### Aldeanos nuevos
| Aldeano | Mesa de trabajo | Vende |
|---|---|---|
| **Joyero** | Encantador rúnico | compra redstone y lapislázuli; vende rubí (aprendiz), zafiro y topacio, piedra de sangre y gema ígnea, cristales de refinamiento (experto y maestro) |
| **Tallador de tótems** | **Altar de tótems** (4 tablas, 4 lingotes de oro y núcleo de tótem) | compra oro; vende núcleo de tótem, los 4 tótems pasivos y, desde experto, los 5 que salvan de morir |

### Gemas encajables
Se fabrican con un **diamante rodeado de 8** del material. Clic derecho con la gema y el arma o armadura en la otra mano
para encajarla. **Huecos según la rareza:** común y poco común 1, rara y épica 2, mítica 3.

| Gema | Material | Va en | Efecto (por gema) |
|---|---|---|---|
| Rubí de fuerza | redstone | arma | +2 de daño |
| Piedra de sangre | verruga del Nether | arma | te cura el 15 % del daño que haces |
| Gema ígnea | polvo de blaze | arma | prende fuego 3 s |
| Zafiro de vitalidad | lapislázuli | armadura | +1 corazón |
| Topacio de celeridad | azúcar | armadura | +5 % de velocidad |

### Encantador rúnico
Mesa de encantamiento + 4 diamantes + 4 obsidianas llorosas. Pones el objeto y **eliges el encantamiento** de la lista
(rueda del ratón para desplazar). Cada clic sube **un nivel**: cuesta **4 niveles de experiencia y 1 gema por nivel**
(esmeralda, umbrita, draconita o resonita). Respeta las incompatibilidades y no ofrece maldiciones.

### Menas y armaduras de gema
Cada dimensión del mod tiene su mena: **un solo bloque por chunk, y solo en más o menos la mitad de los chunks**.
Necesitan pico de hierro (umbrita) o de diamante (draconita y resonita); sueltan la gema (Fortuna aumenta la cantidad,
Toque de seda da la mena, que se puede fundir).

| Mena | Dónde | Alturas | Armadura (sobre la de diamante) |
|---|---|---|---|
| Umbrita | Tierras del Vacío, en piedra del vacío | -60 a 100 | dureza 3, empuje 10 % |
| Draconita | Reino del Dragón, en piedra del End | 10 a 80 | dureza 3.5, empuje 10 %, no arde |
| Resonita | Abismo de Sculk, en pizarra profunda | 4 a 120 | dureza 4, empuje 15 %, no arde |

Las tres tienen la defensa de la netherita (3/8/6/3). Cada pieza se fabrica (sin forma) con la pieza de diamante y gemas:
casco 2, peto 4, grebas 3, botas 2.

**Menas del mundo normal** (vetas pequeñas y algo más raras que el diamante, en piedra y pizarra profunda, de -64 a 64; pico de hierro):

| Mena | Biomas | Herramientas (durab. / vel. / daño) | Bonus del set |
|---|---|---|---|
| Jade | selvas, bosques y cuevas frondosas | 1700 / 8.5 / 3.0 | Regeneración |
| Ópalo | océanos, montañas y biomas nevados | 1800 / 8.0 / 3.5 | Respiración acuática y gracia del delfín |
| Granate | desiertos, badlands y sabanas | 1650 / 8.0 / 4.0 | Fuerza |

Cada una tiene bloque (sirve de base del faro), armadura con defensa de diamante (se fabrica como la de diamante),
espada, pico, hacha, pala, azada, daga, lanza y guadaña.

### Artefactos
Objetos que suben la **vida máxima** mientras están puestos en sus ranuras. Las ranuras se abren con la tecla **K**
(configurable en Controles → Dragon Realm) o con el botón **❤** del inventario: 2 de anillo, 1 de amuleto, 1 de cinturón
y 1 de talismán (Mayúsculas+clic coloca cada artefacto en su ranura). Se guardan con el jugador; al morir se sueltan,
salvo con `keepInventory`. La rareza de fabricación suma un 15 % por nivel (mítica = ×1,6).

| Artefacto | Ranura | Vida (común) | Receta |
|---|---|---|---|
| Anillo de vida | Anillo | +1 ❤ | 4 lingotes de oro en cruz + manzana dorada |
| Anillo de eco | Anillo | +2 ❤ | 4 fragmentos de eco en cruz + diamante |
| Amuleto de vitalidad | Amuleto | +2 ❤ | cuerda `S S / SDS / _A_` (D diamante, A manzana dorada) |
| Cinturón del vacío | Cinturón | +3 ❤ | cuero arriba y abajo, fila central fragmento del vacío + diamante + fragmento |
| Talismán del dragón | Talismán | +5 ❤ | 4 bloques de oro en cruz + corazón del dragón |
| Anillo del bandido | Anillo | +1,5 ❤ | premio final de la historia (jefe bandido) |
| Collar del rey piglin | Amuleto | +3 ❤ | premio final de la historia (Rey Piglin) |
| Talismán del Fin | Talismán | +3 ❤ | premio final de la historia (dragona del Fin) |
| Anillo del señor del vacío | Anillo | +3 ❤ | premio final de la historia (Señor del Vacío) |
| Cinturón del caballero dragón | Cinturón | +4 ❤ | premio final de la historia (caballero dragón) |
| Collar de la reina sculk | Amuleto | +4 ❤ | premio final de la historia (Reina Sculk) |
| Talismán de escarcha | Talismán | +5 ❤ | premio final de la historia (Reina de Escarcha) |

### Encantamientos
Salen en la mesa de encantamientos, en libros de cofres y con aldeanos.

| Encantamiento | Objeto | Efecto | Nivel máx. |
|---|---|---|---|
| Robo de vida | Armas | 5 %/nivel de curarte al golpear | 3 |
| Veneno | Espadas | Envenena 3 s (+2 s/nivel) | 3 |
| Escarcha | Armas | Lentitud al golpear (incompatible con Veneno) | 3 |
| Vitalidad | Pechera | +1 ❤ por nivel | 3 |
| Celeridad | Grebas | +10 % de velocidad por nivel | 3 |
| Sabiduría | Armas | +50 % de experiencia de criaturas (+50 %/nivel) | 3 |
| Trueno | Arcos | 10 %/nivel de que caiga un rayo sobre el blanco | 3 |
| Cegador | Armas | 15 %/nivel de cegar al blanco (incompatible con Marchitar) | 3 |
| Marchitar | Armas | 20 %/nivel de aplicar Wither | 3 |
| Ingravidez | Arcos | 25 %/nivel de hacer levitar al blanco | 3 |
| Azote del vacío | Armas | +2,5 de daño por nivel a los enemigos de las dimensiones del mod | 5 |
| Alcance | Herramientas | +1 bloque de alcance por nivel (+0,5 a criaturas) | 3 |
| Zancada | Botas | subes bloques sin saltar (+0,5 por nivel) | 2 |
| Saltarín | Grebas | saltas más alto | 3 |
| Firmeza | Pechera | +20 % de resistencia al empuje por nivel | 3 |
| Buscafortunas | Casco | +1 de suerte por nivel (mejor botín y pesca) | 3 |

**Encantamientos vanilla con 3 niveles más** (Filo VIII, Protección VII, Irrompibilidad VI, Fortuna VI, Eficiencia VIII…).
Los de un solo nivel no cambian (Reparación, Toque de seda, Infinidad, Llama, Multidisparo, Canalización, Afinidad acuática y
maldiciones). Los niveles extra se consiguen con el yunque o el Encantador rúnico. Carga rápida está ajustada para que la
ballesta nunca dispare al instante.

### Armas nuevas: daga, lanza y guadaña
De **hierro, oro, diamante, netherita, umbrita, draconita y resonita** (material + palos; umbrita, draconita y resonita son
materiales nuevos entre diamante y Warden). Tienen habilidad de clic derecho como las espadas.

| Arma | Receta | Ventaja |
|---|---|---|
| **Daga** | 1 material sobre 1 palo | muy rápida; **por la espalda hace el doble de daño** |
| **Lanza** | material y 2 palos en diagonal | **+1,5 bloques de alcance** |
| **Guadaña** | 3 materiales arriba y 2 palos | lenta pero fuerte; **golpea al 50 % a los enemigos de alrededor** (no a jugadores ni mascotas) |

### Herramientas de gema
Pico, hacha y pala de **umbrita, draconita y resonita**, cada una con habilidad (**agachado se desactiva**):
- **Pico de umbrita:** mina la **veta entera** (hasta 32 menas iguales conectadas).
- **Pico de draconita:** lo que mina **sale fundido** (hierro, oro, cobre, arena → vidrio…, con Fortuna).
- **Pico de resonita:** mina **3x3** como el mazo.
- **Hachas:** **talan el árbol entero** (hasta 96 troncos, solo hacia arriba).
- **Palas:** cavan **3x3**.

### Imán
**Imán** (redstone, lapislázuli y 5 lingotes de hierro) y **Imán de resonita** (imán + 4 resonitas). Clic derecho para
encenderlo (brilla); mientras esté en el inventario atrae objetos y experiencia a **8** o **16 bloques**.

### Torres de jefe por bioma y campeones
Aparecen solas por el mundo normal: **arena amurallada** con una **torre de 4 pisos** (cofres en cada piso) y el
**altar del jefe** en el centro. Al acercarte sale una oleada de esbirros del bioma y luego el **campeón**:

| Bioma | Jefe (campeón) | Esbirros |
|---|---|---|
| Desierto y badlands | Faraón de las Arenas (husk gigante, espada y casco de oro) | husks y esqueleto |
| Nieve | Señor de la Escarcha (stray con arco) | strays y esqueleto |
| Jungla | Reina Araña de la Jungla (araña ×2,2) | arañas de cueva |
| Pantano y manglar | Matriarca del Pantano (bruja) | slime y bogged |
| Montaña | Rey de la Montaña (el **Rey Cíclope** del mod) | cíclope y esqueletos |
| Océano (sumergida) | Guardián de las Profundidades (guardián anciano) | guardianes y ahogados |
| Sabana | Gran Devastador de la Sabana (devastador) | saqueadores y vindicador |
| Bosque, taiga, llanura | Caudillo Bandido (vindicador con hacha) | saqueadores y zombi |
| Jardines del Cielo (en una **pagoda de cerezo** de 3 pisos) | **Guardián de los Cerezos**: gigante de cerezo; cada 6 s una **tormenta de pétalos** (5 de daño, te levanta y lo cura) | vex y esqueletos |
| Agujas Heladas (en una **fortaleza de hielo** con 4 torres) | **Reina de Escarcha**: cada 6 s una **nova helada** (6 de daño, te congela y Lentitud III) | strays y espectro helado |

Los dos jefes del cielo atacan el doble de seguido bajo la mitad de vida y sueltan jade u ópalo.

**Campeones**: tienen **nivel** = nivel de **combate** del jugador más cercano + dificultad (normal +3, difícil +6). Cada nivel da
+6 % de vida y +4 % de daño; se ven más grandes, con su nombre y nivel encima y **barra de jefe**. Al morir sueltan
**30 + 6 × nivel de experiencia** y tiran el botín de su bioma **1 + nivel/8 veces** (+1 en difícil). Vencido, el altar
se vuelve un cofre con ese botín. Funciona con cualquier criatura (del mod o vanilla).

### Aldea medieval
Estructura nueva (no sustituye a las aldeas vanilla) en llanuras, bosques, taigas y sabanas; **dentro no aparecen monstruos** de forma natural (los asedios sí llegan): **muralla** con almenas, torres
en las esquinas y puerta; calle hasta una **plaza** con pozo y puestos del mercado; casas de entramado de 2 pisos; huerto.

| Tienda | Quién | Mueble de trabajo (receta) | Vende / compra |
|---|---|---|---|
| Comercio general | **Tendero** | mostrador (tablas, 2 cofres, barril) | antorchas, pan, linternas, cofres, mapas, camas, silla, etiqueta; compra trigo, piedra y troncos |
| Zapatería | **Zapatero** | banco de zapatero (cuero, tablas, tijeras) | botas de cuero → malla → hierro → oro → diamante; compra cuero y piel de conejo |
| Sastrería | **Sastre** | mesa de sastre (lana, tablas, telar) | ropa de cuero, lana, estandartes, alfombras, armadura de cuero para caballo; compra hilo y lana |
| Taberna (2 pisos) | **Tabernero** | barra de taberna (botellas, tablas de abeto, barril) | carne, estofado, miel, tarta, pastel, zanahorias y manzana doradas; compra trigo y patatas |
| Herrería | **Herrero del pueblo**, armero y herrero de armaduras | — | ver abajo |

Los aldeanos sin oficio pueden tomar estos muebles como cualquier puesto de trabajo.

**Herrero del pueblo**: clic derecho con un arma, herramienta o armadura gastada y la **repara del todo** cobrando
**minerales de su material** (hierro, oro, diamante, netherita, cuero o cobre): 1 por cada 25 % de desgaste.

**Jornaleros contratables** (hombres y mujeres, con 4 tonos de piel; las mujeres llevan pelo largo y falda) (en la aldea, o con su huevo): clic derecho con esmeraldas = **3 días** de contrato (se puede
alargar). Trabajan alrededor del sitio donde los contratas (el dueño, agachado + clic, lo cambia) y guardan lo que
consiguen en el **cofre o barril** a 5 bloques.
**Panel del jornalero** (clic derecho de su dueño, sin esmeraldas): muestra oficio, **días de contrato que quedan**, estado,
puesto de trabajo y trabajos hechos, con botones **Sígueme / Deja de seguirme** (te sigue sin trabajar; el guardia te defiende),
**Trabaja aquí**, **Alargar** (paga otros 3 días) y **Despedir**.

| Jornalero | Precio | Trabajo |
|---|---|---|
| Granjero | 4 | cosecha los cultivos maduros a 8 bloques y los replanta |
| Leñador | 4 | tala árboles enteros (solo troncos sobre tierra con hojas, no casas) y planta un brote |
| Minero | 6 | cada minuto trae piedra, carbón, hierro, cobre, oro, redstone, lapislázuli y, raro, diamantes |
| Guardia | 8 | ataca a los monstruos a 24 bloques de su puesto (espada, 40 de vida, armadura) |
| Comerciante | 6 | cada 2 minutos vende lo del cofre (trigo, zanahorias, patatas, troncos, piedra, carbón, hierro, remolacha) por esmeraldas |

### Aldeanos con vida propia
Cada aldeano tiene **nombre** (en español), **sexo**, **personalidad** (amable, tímido, gruñón, bromista, orgulloso o
romántico), **3 cosas que le gustan** y **2 que odia**, y una **relación** contigo de −100 a 100 (enemigos → desconocidos →
conocidos → amigos → amigos íntimos → almas gemelas). **Clic derecho** abre su menú (con etiqueta, correa o huevo en la
mano va como siempre):

| Botón | Efecto |
|---|---|
| Hablar | +1 a +3 según su personalidad (1 vez al día); lo que dice cambia con la relación |
| Saludar | +1 (1 vez al día) |
| Bromear | +4 si le hace gracia, −3 si no (los bromistas casi siempre ríen; los gruñones casi nunca) |
| Dar regalo | lo que llevas en la mano: +8 si le gusta (+10 a los orgullosos), −6 si lo odia, +5 esmeralda/diamante/oro, +2 lo demás (1 al día) |
| Comerciar | abre el comercio de siempre (con los precios de tu reputación); los enemigos no comercian |
| Contratar | desde relación 20: se vuelve **jornalero** según su oficio (granjero, minero, leñador, guardia o comerciante) y se le paga como a ellos |
| Cortejar | desde relación 40: +6 o −4 (a los románticos les encanta) |
| Pedir matrimonio | desde 80, con un **anillo de compromiso** (diamante y 3 lingotes de oro) en la mano; solo una pareja por jugador |
| Tener un hijo | casados y relación 90, cada 3 días: nace un bebé con nombre que **crece en 3 días** |
| Divorciarse | si estáis casados: se rompe la boda, la relación baja 40 y pierdes 10 de reputación |

Tu **cónyuge te regala algo cada mañana** (pan, galletas, flores, tarta o una esmeralda) si estás a menos de 24 bloques.
Con **reputación de amigo** o más, hablar y saludar dan +1 extra; cada subida grande (+4 o más) da +1 de reputación y casarse +20.

### Subterráneo: criptas, templos enterrados y ciudades perdidas
| Estructura | Dónde | Qué hay |
|---|---|---|
| **Ruinas subterráneas** | mundo normal, a y = −12 | sala de ladrillo derrumbada, telarañas, generador de zombis y 2 cofres |
| **Cripta** | mundo normal, a y = −4 | pasillo de sarcófagos y velas, generadores; al fondo el **Señor de la Cripta** (esqueleto wither campeón) |
| **Templo enterrado** | bajo el desierto, las mesetas y la jungla (y = 30) | salas de arenisca con 6 cofres; en la cámara de oro el **Sumo Sacerdote** (evocador campeón) |
| **Ciudad perdida** | muy hondo (y = −50) | calles de pizarra, 8 edificios en ruinas con cofres, sculk; en la plaza el **Coloso** (bruto de sculk campeón) |

Los tres jefes usan el **altar de campeón** de las torres: una oleada de esbirros, luego el jefe con nivel (jugador + dificultad)
y el altar se vuelve un cofre con botín escalado. Además, **dentro de las cuevas normales** aparecen detalles: columnas rotas,
restos de aventureros con calavera, muros caídos, campamentos abandonados (farol, barril y cofre) y altares de velas.

### Clima: ventiscas y sequías

| Clima | Cuándo y dónde | Efecto | Criaturas que trae |
|---|---|---|---|
| **Ventisca** | cuando llueve en un bioma frío (nieva) | Lentitud I y congelación (cualquier pieza de **cuero** te protege) | espectros helados y vagabundos |
| **Sequía** | uno de cada 3 días sin lluvia, en desiertos y badlands | Hambre I (salvo dentro del agua) | escorpiones y momias |

Solo bajo el cielo abierto del mundo normal; un aviso aparece al entrar. Como mucho 3 criaturas del clima cerca de ti.

### Fauna realista
| Animal | Dónde | Come / caza | Comportamiento |
|---|---|---|---|
| **Ciervo** | bosques y taigas, en manadas de 2-4 | pasta hierba; se cría con trigo o manzana | huye del jugador (agáchate para acercarte) y de osos, lobos y cocodrilos |
| **Oso pardo** | taigas, bosque oscuro y abedules viejos | bayas dulces de los arbustos; con hambre caza ciervos, conejos y peces | se defiende si le pegas |
| **Foca** | playas nevadas, ríos y océanos helados, picos de hielo | caza bacalao y salmón | en grupo; huye del jugador y de los osos polares |
| **Mono** | jungla, en tropas de 3-5 | se cría con sandía, manzana o cacao | huye del jugador salvo que lleves su comida |
| **Cocodrilo** | pantanos y manglares | con hambre caza ciervos, monos, gallinas, cerdos, conejos y ovejas | lento, muerde fuerte |
| **Jabalí** | bosques y taigas | come bayas; se cría con zanahoria, patata o remolacha | embiste si le pegas |
| **Avestruz** | sabanas, en grupos | picotea hierba; se cría con semillas | muy rápido, huye del jugador y de los lobos |
| **Alce** | taigas y llanuras nevadas | pasta hierba; se cría con trigo o algas | enorme; se defiende con fuerza |
| **Capibara** | pantanos, manglares, ríos y jungla | pasta hierba; se cría con sandía, caña de azúcar o manzana | tranquilo (no huye); lo cazan lobos y cocodrilos |
| **Camello** (vanilla) | ahora también aparece solo en el desierto | | |

**Monturas salvajes**: ponle una **silla** a un avestruz o alce adulto y haz clic con la mano vacía para montarlo
(se quedan domesticados: ya no huyen ni atacan). El **avestruz** es la montura más rápida; el **alce** sube escalones,
casi no retrocede y da **Resistencia I** a su jinete. Al morir sueltan la silla.

**Capibara mascota**: dale una **sandía** (1 de cada 3 intentos) y será tuya: te sigue (se teletransporta si te alejas),
clic con la mano vacía para que se siente o te siga, no desaparece y, cerca de ti, te da **Regeneración** suave cada 30 s.
Se sigue criando con caña de azúcar o manzana.

**Cocina de caza**: el jabalí suelta **carne de jabalí** y el alce **carne de alce** (cocínalas en horno, ahumador o fogata).

| Plato | Receta (sin forma) | Efecto |
|---|---|---|
| Estofado de jabalí | jabalí asado + zanahoria + patata + cebolla + cuenco | Fuerza 30 s |
| Brocheta del cazador | jabalí asado + tomate + maíz + palo | Velocidad 30 s |
| Asado de alce | alce asado + ajo + cebolla + patata asada | Vida extra 60 s |
| Chile picante con alce | alce asado + chile + tomate + cebolla + cuenco | Resistencia al fuego 45 s; protege de la ventisca |

Todos tienen **hambre**: comer la baja y los cura; los depredadores solo cazan cuando tienen hambre. Si uno se aleja de
su manada, vuelve con ella. Sueltan cuero y carne (cruda o asada si mueren quemados).

### Enemigos del mundo normal
| Enemigo | Dónde (de noche o a oscuras) | Golpe especial | Botín |
|---|---|---|---|
| **Bandido** | llanuras, bosques y sabanas | lleva espada o hacha de hierro; ralentiza | esmeraldas, cuero, a veces hierro |
| **Escorpión** | desiertos y badlands | veneno | ojo de araña, cuerda, a veces granate |
| **Acechador del pantano** | pantanos y manglares | lentitud II y te hunde | bolas de slime, nenúfares, a veces jade |
| **Espectro helado** | biomas nevados | te congela y da fatiga minera | bolas de nieve, hielo compacto, a veces ópalo |
| **Jefe bandido** | campamentos de bandidos y asaltos | hacha de diamante; Debilidad; bajo la mitad de vida **llama a 2 bandidos** | esmeraldas, oro, a veces mapa del tesoro |

Los bandidos también atacan a aldeanos y comerciantes.

**Campamentos de bandidos** (llanuras, praderas, bosques y sabanas): empalizada rota, 3 tiendas, fogata y carreta con el botín
robado; los guardan el jefe bandido y 3 bandidos.

**Asalto de bandidos** (evento de noche, 6 %): si estás en una aldea, 4 bandidos y su jefe atacan a los aldeanos (`/evento bandidos`).

**Caravanas** (de día, 35 % cada día): pasa un **mercader de caravana** con 2 llamas camino de un destino a 160 bloques. Al minuto
la **emboscan 3 bandidos**. Si llega (o aguanta 5 minutos), quien esté a menos de 32 bloques cobra **8-14 esmeraldas**,
experiencia y reputación (`/evento caravana`).

### Agricultura, plantas medicinales y árboles
**Hortalizas** (se siembran en tierra arada; maduras también aparecen **silvestres** por el mundo y dan semillas):

| Cultivo | Silvestre en | Al comerlo |
|---|---|---|
| Tomate | sabana, jungla y llanuras | 3 de hambre |
| Cebolla | llanuras y bosques | 2 |
| Lechuga | llanuras y ríos | 2 |
| Maíz | llanuras y sabana | 3 (asado en horno, ahumador o fogata: elote asado, 6) |
| Ajo | bosques y taigas | 1 + Resistencia 10 s |
| Chile | sabana, jungla y desierto | 1 + Resistencia al fuego 10 s |
| Fresa | bosques y praderas | 2 |
| Pepino | llanuras y ríos | 2 |
| Berenjena | sabana, jungla y llanuras | 3 |
| Pimiento | sabana, jungla y llanuras | 2 |
| Cacahuete | sabana y jungla | 2 |

En la olla de cocina: **pisto de verduras** (berenjena, tomate, pimiento y cebolla: 12 + absorción 1 min) y **guiso de cacahuete**
(cacahuete, trozos de pollo, chile y cebolla: 11 + fuerza 1 min).

Cada hortaliza da 2 semillas en la mesa de crafteo. **Comidas**: ensalada (lechuga, tomate, cebolla y cuenco: 7 + respiración acuática 2 min, que protege de la sequía),
salsa picante (tomate, chile, cebolla, ajo y cuenco: prisa minera 30 s), sopa de verduras (tomate, cebolla, ajo, maíz, papa y
cuenco: 10 + absorción) y pan de ajo (pan + ajo: resistencia 20 s).

**Plantas medicinales** (se recogen y se comen crudas): **hierba curativa** (bosques, llanuras y taigas; regeneración),
**manzanilla** (llanuras y bosque de flores; quita veneno y náusea) y **sábila** (desierto, sabana y mesetas; apaga el fuego y da
resistencia al fuego); su descripción en el juego dice qué hace cada una. Las tres + una botella = **remedio de hierbas**: cura 8 de vida, quita todos los efectos malos y da regeneración II.

**Plantas medicinales fuertes**: **ginseng** (bosques y taigas; fuerza y +2 corazones), **lavanda** (praderas; quita ceguera,
oscuridad, lentitud, debilidad y fatiga; resistencia), **menta** (ríos y llanuras; quita hambre y náusea; velocidad II y prisa),
**equinácea** (sabanas y llanuras; quita veneno y marchitamiento; absorción II y regeneración) y **mandrágora** (rara, pantanos y
bosque oscuro; quita todo lo malo, regeneración II, resistencia II y visión nocturna, pero marea un poco). Las cinco + una botella =
**elixir de hierbas**: cura 16 de vida, quita lo malo y da regeneración II, resistencia, absorción II y fuerza.

**Cesto**: los objetos que guardas se ven dentro.

**Árboles nuevos**: el **arce** de hojas rojas (bosques, abedules, bosque de flores y taiga; tronco, tablones, hojas y brote) y el
**roble gigante** de tronco 2×2 en bosques y bosque oscuro.

### Variantes de creeper
Explotan como un creeper normal y además dejan un efecto propio. Sueltan pólvora y un objeto de su tipo.

| Creeper | Dónde | Al explotar | Botín extra |
|---|---|---|---|
| De escarcha | biomas fríos | Lentitud III y congelación a 6 bloques; hiela el agua y deja nieve | bolas de nieve |
| De magma | desierto, badlands y Nether | prende fuego a los jugadores y al suelo (inmune al fuego) | crema de magma |
| Tóxico | pantanos y junglas | nube de Veneno II durante 10 s | ojo de araña |
| De tormenta | llanuras, prados y montañas | rayos donde explota y sobre cada jugador cercano | lingotes de cobre |
| De ender | el Fin | se teletransporta junto a ti si estás lejos; al explotar te teletransporta al azar | perla de ender |

### Nether: 3 monstruos nuevos
| Monstruo | Dónde | Vida | Golpe |
|---|---|---|---|
| **Sabueso de magma** | Páramos del Nether y deltas de basalto | 30 | rápido, **prende fuego** 4 s |
| **Fuego fatuo de almas** | Valle de almas | 16 | vuela y dispara como un blaze; al tocar da **Marchitamiento** |
| **Araña carmesí** | bosques carmesí y distorsionado | 26 | **Veneno** y fuego; trepa paredes |

### Herrero enano
En la **ciudad enana**. Clic derecho con un arma: la mejora (como la forja) pero cobrando **menas** en vez de cristales y con
**+15 % de éxito**; si falla, el arma **no baja**. +1 a +3: 8 lingotes de hierro · +4 a +6: 6 de oro · +7 a +9: 3 diamantes ·
+10: 1 lingote de netherita. Sin pago, te dice cuánto cuesta y la probabilidad.

### Mapas del tesoro
**Mapa del tesoro** (mapa, lingote de oro y esmeralda; también en cofres de campamentos, barcos, bastiones, ciudad enana y
templo del viento). Clic derecho: entierra un **cofre** a 120-300 bloques y te da un mapa con una **X roja** (se gasta: un mapa por clic, también en creativo; el terreno se dibuja al llevarlo en la mano). El botín depende de
la **dimensión** donde lo uses (mundo normal, Nether, End, Tierras del Vacío, Reino del Dragón, Abismo de Sculk, Islas del Cielo, Abismo Marino).

### Pozo de los deseos
Bloque (ladrillos de piedra, esmeralda y cubo de agua) que también aparece en su estructura. Clic derecho con **3 esmeraldas**:
35 % un **efecto** bueno (Suerte, Velocidad, Regeneración…), 35 % un **objeto** al azar (de diamantes a manzanas doradas),
22 % nada y 8 % una **maldición** (Mala suerte o Lentitud).

### Cristal luminoso, nubes y plumas
**Cristal luminoso**: da luz (nivel 12), se rompe con pico; sale en las geodas. **Nube sólida**: bloque blando que anula el
daño por caída. **Pluma de roc** (la sueltan los rocs): clic derecho para **planear** 60 s (Caída lenta).

### Bolsa de minerales
**Bolsa de minerales** (hilo, cofre y 5 cueros). Mientras esté en el inventario, guarda **sola** las menas, minerales en
bruto, gemas y piedras que recoges. La descripción muestra lo que lleva; **clic derecho** la vacía.
**Niveles**: cuero (1024) → hierro (2048) → oro (4096) → diamante (8192) → netherita (16384) → resonita (32768). Se mejora en la
**mesa de herrería**: cofre + bolsa + bloque del material (lingote en la de netherita), sin perder lo que lleva. En los cofres de la ciudad enana sale poco.

### Logros
En el menú de **Progresos** (Esc → Progresos) hay una pestaña **Reino del Dragón** con 22 logros: entrar en cada dimensión, matar
al Señor del Vacío, al archimago, al Rey Piglin, al gólem de cristal, a un campeón de bioma y a los seis jefes, casarse, encontrar mazmorras, torres y templos, domar monturas y mascotas,
construir un gólem de mena, vencer a uno corrupto, la bolsa de minerales y las manzanas de mena. Casi todos dan
**experiencia y un premio** (fragmentos, manzanas, diamantes, netherita…).

### Barra de vida flotante
Sobre cada criatura **herida o a la que apuntas** aparece su barra de vida (verde, amarilla o roja) con `vida/máxima`;
los monstruos muestran además su **nivel de dificultad** (Nv 1-5, según los días). No sale en jugadores.

### Manzanas de mena
Como la manzana dorada, pero de cada mena (el oro ya existe): **8 del material + manzana** da la normal y **8 bloques +
manzana** la encantada. Curan (Regeneración II y Absorción) y dan el efecto de su mena; cuanto más rara la mena, más dura
(1-4 min). La encantada dura el triple, da el efecto en nivel II y Absorción IV.

| Mena | Efecto | Mena | Efecto |
|---|---|---|---|
| Carbón | Resistencia al fuego | Esmeralda | Héroe de la aldea |
| Cobre | Prisa minera | Diamante | Fuerza |
| Hierro | Resistencia | Netherita | Resistencia al fuego, Resistencia, Fuerza y Vida extra |
| Redstone | Velocidad | Umbrita | Salto, Velocidad, Caída lenta y Visión nocturna |
| Lapislázuli | Suerte | Draconita | Fuerza, Resistencia al fuego, Resistencia y Vida extra |
| Cuarzo | Visión nocturna | Resonita | Resistencia, Fuerza, Vida extra, Visión nocturna y Prisa minera |

Nuevos **bloques de umbrita, draconita y resonita** (9 gemas; se deshacen en 9).

### Gólems de mena
Un gólem por mena (el de hierro ya es vanilla): carbón, cobre, oro, redstone, lapislázuli, cuarzo, esmeralda, diamante,
netherita, umbrita, draconita y resonita. Se construyen **igual que el de hierro**: 4 bloques de la mena en T y una calabaza
tallada encima. Protegen al jugador, se curan con su material (clic derecho) y al morir lo sueltan. Cuanto más rara la mena,
más vida, daño y armadura (de 70 puntos de vida el de carbón a 220 el de resonita; el de hierro tiene 100), y cada uno tiene un golpe especial: quema (carbón,
draconita), lanza al aire (cobre), debilita (oro), ralentiza (redstone), hace levitar (lapislázuli), ciega (cuarzo), le cura
(esmeralda), empuja muy lejos (netherita), teletransporta (umbrita) u oscurece (resonita).

**Gólem de mena corrupto** (minijefe): aparece a oscuras en las cuevas (por debajo de y=30) y **brilla** (su contorno se ve a través de las paredes). Su mena sale al azar (carbón,
cobre, hierro, oro, redstone, lapislázuli, esmeralda o diamante), tiene barra de jefe, 120 de vida, golpea con
**Marchitamiento** y lanza al aire, y al morir suelta **2-4 bloques** de su mena.

### Frasco de experiencia
Clic derecho guarda **toda** tu experiencia en el frasco; Mayúsculas + clic derecho te la devuelve. Brilla si tiene
experiencia y la descripción muestra cuánta. Receta: `_E_ / LBL / _L_` (esmeralda, lapislázuli, botella de vidrio).

### Horno factoría
Funde **varios objetos a la vez** y más rápido que un horno, con un solo combustible. Cuatro niveles:

| Horno | Ranuras | Velocidad | Receta |
|---|---|---|---|
| Básico | 3 | ×2 | `III / FRF / III` (hierro, horno, bloque de redstone) |
| Avanzado | 5 | ×3 | `DGD / GBG / DGD` (diamante, lingote de oro, horno básico) |
| Élite | 7 | ×4 | `DUD / UAU / DUD` (diamante, umbrita, horno avanzado) |
| Dracónico | 7 | ×6, sin combustible | `OHO / OEO / OOO` (obsidiana dracónica, corazón del dragón, horno de élite) |

Tolvas: por arriba entran los objetos (se reparten entre ranuras), por los lados el combustible y por abajo salen los
resultados. Al sacar resultados se suelta la experiencia acumulada.

### Gremios (aldea medieval)
En la plaza de la aldea medieval hay tres **tablones de gremio** (también se fabrican: 5 tablones de roble oscuro,
2 palos y un arco, un pico de hierro o un libro). Clic derecho para **unirte**; después muestra tu rango, tus puntos y
la **tarea actual**. Cada tarea da 40 puntos y la siguiente (las tareas se repiten y piden un 50 % más por rango).

| Gremio | Tareas | Ventaja por rango |
|---|---|---|
| Cazadores | matar zombis, esqueletos, bandidos, escorpiones, enderman… | +0,5 de daño |
| Mineros | conseguir carbón, hierro, redstone, oro, lapislázuli, obsidiana, diamantes… | +10 % de velocidad de minado |
| Magos | polvo de piedra luminosa, perlas, varas de blaze, libros encantados; matar brujas y evocadores | +1 corazón |

Rangos: **Aprendiz** (0), **Oficial** (100), **Veterano** (250), **Maestro** (500) y **Gran Maestro** (1000 puntos).

### Yunque sin límite
El yunque nunca dice «¡Demasiado caro!»: se puede reparar, combinar y renombrar aunque cueste 40 niveles o más
(pagas el coste completo).

### Decoraciones con función

| Decoración | Receta | Qué hace |
|---|---|---|
| Silla de roble (×2) | `P__ / PPP / S_S` (tablones de roble, palos) | clic derecho para **sentarte**; mira hacia donde la pones |
| Lámpara de pie | `_G_ / _S_ / LLL` (piedra luminosa, palo, losas de madera) | luz 15; clic derecho la **enciende o apaga** |
| Cesto | `C_C / C_C / CCC` (caña de azúcar) | **guarda 9 objetos** (se sueltan al romperlo) |
| Chimenea | `BBB / B_B / BCB` (ladrillos, fogata) | luz 15 y **Regeneración I** a los jugadores a 6 bloques |

### Almacenamiento
El **terminal de almacenamiento** ve todos los cofres, barriles, cajas de shulker y demás contenedores conectados
a él (tocándose entre sí, hasta 256). Su pantalla agrupa todo, tiene buscador y deja sacar (clic: un stack; clic
derecho: la mitad; Mayúsculas+clic: al inventario) y guardar objetos. El **terminal inalámbrico** se enlaza con
Mayúsculas + clic derecho en un terminal y luego lo abre **desde cualquier distancia** en la misma dimensión.

### Animales del Nether (hostiles)
| Criatura | Dónde | Cómo ataca |
|---|---|---|
| Toro de magma | Desiertos del Nether | embiste, lanza por los aires y quema |
| Oveja carmesí | Bosque carmesí | debilita al morder; su lana espinosa hiere a quien la golpea |
| Gallina de brasa | Desiertos del Nether y bosque carmesí | picotea y escupe bolas de fuego de lejos |
| Conejo de ceniza | Valle de almas y bosque distorsionado | salta sobre ti y su mordisco marchita |
| Cabra de basalto | Deltas de basalto | cornea con mucha fuerza y ralentiza |

Sueltan su carne ya cocinada (los cuece el Nether), cuero, lana, plumas o cuernos.

### Maderas nuevas
| Madera | Árbol | Dónde crece |
|---|---|---|
| Secuoya | gigante (tronco 2×2, muy alto) | taigas y taigas antiguas |
| Sauce | copa redonda con lianas | pantanos y ríos |
| Baobab | tronco grueso y copa plana | sabanas |
| Jacarandá | copa amplia de flores moradas | praderas, bosques de flores y llanuras |
| Draconia | ramas en horquilla y hojas de brasa que brillan | Reino del Dragón (sobre piedra del End) |
| Susurro | copa redonda de hojas sculk luminosas | Abismo Sculk (en cada piso de la caverna) |
| Coralina | copa desordenada de hojas de coral | Abismo Marino (fondo del mar) |

Cada una tiene tronco, tronco sin corteza (hacha), tablones, escaleras, losa, valla, puerta de valla, puerta, trampilla, hojas y brote. Las recetas son las de siempre.

### Cofres grandes
| Cofre | Huecos | Receta |
|---|---|---|
| Cofre de cobre | 36 | cofre rodeado de 8 lingotes de cobre |
| Cofre de hierro | 45 | cofre de cobre rodeado de 8 lingotes de hierro |
| Cofre de oro | 54 | cofre de hierro rodeado de 8 lingotes de oro |
| Cofre de diamante | 72 (12×6) | cofre de oro + 4 diamantes + 4 cristales |
| Cofre de netherita | 90 (15×6) | cofre de diamante + lingote de netherita + obsidiana; resiste explosiones y la lava no quema el objeto |

Funcionan con tolvas, comparadores y el botón de ordenar ⇅. Al romperlos sueltan lo que guardan.

**Madera:** cada cofre grande puede ser de cualquier madera (roble, abeto, abedul, jungla, acacia, roble oscuro, mangle, cerezo, bambú, carmesí, distorsionada, arce, secuoya, sauce, baobab o jacarandá). Haz clic sobre el cofre con 1 tablón de esa madera para pintarlo; la madera se conserva al romperlo y al mejorarlo con un kit.

**Mejoras de cofre:** clic derecho con el kit sobre el cofre lo convierte en el siguiente nivel sin vaciarlo ni romperlo (madera → cobre → hierro → oro → diamante → netherita). Kits: 8 lingotes de cobre + tablón; 8 de hierro + lingote de cobre; 8 de oro + lingote de hierro; 4 diamantes + 4 cristales + lingote de oro; netherita + obsidiana + diamante.

### Brújula del explorador mejorada
- Agachado + clic cambia el objetivo: «cualquier estructura sin explorar» o una estructura concreta que exista en la dimensión actual.
- Clic busca el objetivo elegido y la aguja apunta a él. En la mano muestra su nombre, la distancia y el rumbo (norte, sureste…), y avisa al llegar.

### Encantamientos Leñador y Minero de vetas
- **Leñador** (hachas, nivel I–III): al romper un tronco de un árbol natural (con hojas) cae el árbol entero (32/64/128 troncos) y las hojas se deshacen rápido.
- **Minero de vetas** (picos, nivel I–III): al romper una mena saca toda la veta del mismo mineral (16/32/64 bloques), respetando Fortuna y Toque de seda.
- Agachado no actúan. Gastan durabilidad por bloque y paran si la herramienta se rompe.

### Comodidades del campo
- **Cosecha con clic derecho**: en un cultivo maduro (también la verruga del Nether) recoges el fruto y queda replantado solo.
- **Hojas rápidas**: al talar un tronco, las hojas que se quedan sin árbol caen en pocos segundos.
- **Experiencia junta**: los orbes cercanos se recogen todos de golpe (y siguen reparando con Reparación).

### Frasco, vasija y banderines
- **Frasco** (cristal y una tapa de madera): guarda un montón de un mismo objeto y lo muestra dentro. Clic derecho con el objeto
  para meterlo; con la mano vacía saca uno, y agachado, todo. Al romperlo suelta lo que lleve.
- **Vasija** (6 ladrillos): al romperla suelta algo al azar: pepitas de oro, flechas, huesos, carbón, una esmeralda o, con suerte,
  un diamante. Con toque de seda se queda entera. Aparecen en las criptas y los osarios.
- **Banderines** de cuatro colores para colgar en fiestas y plazas (cuerda y lana; salen 3). No estorban al pasar.

### Luz en la mano
Con una antorcha, farol, piedra luminosa, cubo de lava o cualquier bloque que brille en la mano (o en la otra mano), alumbras a tu
alrededor mientras caminas, y la luz te sigue. Funciona en servidor para todos. Se apaga en Opciones (X) → «Luz en la mano».

### Antorcha guardiana
Antorcha alta con un brasero de luz que impide que aparezcan monstruos de forma natural a 32 bloques mientras su chunk esté cargado.
Los generadores de monstruos, las oleadas y los eventos siguen funcionando. Receta: piedra luminosa arriba, dos lingotes de oro
y dos troncos de roble oscuro descortezados.

### Señor de la Forja (jefe)
Autómata enano de 3 bloques con un martillo enorme. Se despierta usando una **brasa de la forja** (4 bloques de magma,
4 de hierro y chatarra de netherita) sobre un **alto horno**. Cada ataque se anuncia con una pose y partículas antes de golpear:
- **Martillazo**: alza el martillo (llamas en el suelo) y golpea; la onda alcanza 5 bloques y te lanza por los aires.
- **Giro**: da vueltas con el martillo y te aparta; mientras gira recibe la mitad de daño.
- **Embestida** (fase 2): ruge, se agacha y carga en línea recta.
- **Erupción** (fase 3): marca con llamas el suelo bajo tus pies y alrededor, y al poco estalla la lava.
Al cambiar de fase ruge y te empuja; en la fase 3 ataca más rápido y gana Resistencia.
Suelta un lingote de netherita, diamantes, restos antiguos y bloques de hierro.

### Mazmorras y minas vanilla mejoradas
- La mazmorra pequeña de vanilla ahora es una **sala de 9×9 con tres variantes**:
  - **Cripta**: ladrillos con musgo, cuatro pilares, velas y calaveras; generador de esqueletos o zombis y 3 cofres.
  - **Nido**: lleno de telarañas y huesos; arañas o arañas de cueva.
  - **Osario**: toba y bloques de hueso con farolillos de almas; esqueletos o esqueletos glaciales.
  Como en vanilla, aparece en cuevas y respeta sus aberturas.
- Las **minas vanilla** ganan farolillos colgados en algunas vigas, barriles de minero con botín y restos de mineros (calavera y antorcha).

### Fauna con manías
- **Mapache** (bosques y pantanos): con hambre roba comida de cofres y barriles cercanos y la lava en el agua antes de comérsela.
- **Pangolín** (sabanas y selvas): si le pegas se enrolla en una bola acorazada durante 5 s y recibe solo un 20 % del daño.
- **Topo** (llanuras, praderas y bosques de flores): a veces desentierra pedernal, arcilla, huesos, pepitas o incluso una esmeralda.
  Si te acercas sin agacharte, se esconde bajo tierra.

### Botín, tumbas y comida
- **Botín por jugador**: los cofres, barriles y dispensadores de estructuras dan a cada jugador su propio botín, así que en un servidor nadie se queda sin nada.
- **Tumba**: al morir, tu inventario y tu armadura quedan en una lápida donde caíste, y el chat te da las coordenadas. Solo tú la abres
  (clic derecho) y lo recuperas todo, con la armadura ya puesta. No se rompe con explosiones. Con `keepInventory` no aparece.
- **Variedad de comida**: se recuerdan tus últimas 8 comidas. Repetir la misma alimenta un 75 %, 50 % o 25 %, así que conviene variar.
- **Bolsas de comida**: la bolsa guarda 3 comidas distintas y la grande 6 (hasta 64 de cada una). Clic derecho con comida
  sobre la bolsa para meterla, o con la mano vacía para sacarla. Se come directamente de ella, empezando por la que menos has
  repetido. Si lleva 2 tipos o más, **no cuenta la comida repetida**; si lleva uno solo, cuenta pero menos (90 %, 80 %, 65 %).
  Receta: cuerda, 5 de cuero y un cuenco; la grande, la pequeña con cuero, cuerda y piel de conejo.
- **Vista previa de comida**: la descripción dice cuánto llena y su saturación (ya con la variedad aplicada), y con comida en la mano
  la barra de hambre parpadea con lo que vas a recuperar.

### Mochilas
- **Mochila**: 27 ranuras, clic derecho para abrirla. Receta `SLS / LCL / LLL` (cuerda, cuero, cofre).
- **Mochila excelente**: 54 ranuras, no se quema y **recoge sola** lo que no cabe en tu inventario. Se mejora en la
  mesa de herrería: plantilla de umbrita + mochila + bloque de diamante (conserva el contenido).

No admiten mochilas ni cajas de shulker dentro.
- **Mejoras** (clic derecho con la mejora sobre la mochila en el inventario, hasta 4): **imán** (atrae objetos a 6 bloques; agachado no),
  **comida** (comes de la mochila con hambre), **recogida** (guarda lo que no cabe) y **reponer** (rellena lo que tienes en la mano).
  Receta: cuero en las esquinas, cuerda en el centro y dos materiales (hierro+redstone, pan+zanahoria dorada, tolva+cuerda, cofre+papel).


### Gusano de mina
Los cinco primeros días salen tres veces menos.
Aparece en cuevas y minas oscuras de **todas las dimensiones**, en grupos de 1–3, con una textura distinta en cada una
(mundo normal, Nether, End, Tierras del Vacío, Reino del Dragón, Abismo de Sculk) y botín propio de la dimensión.

### Monstruos más fuertes con los días
Los monstruos vanilla (y los mini) se endurecen según los días del mundo: a partir del día **5, 15, 30, 50 y 80** sube
un nivel. Cada nivel da +10 % de vida y daño; zombis, esqueletos y piglins además pueden llevar armadura (cuero/oro →
cota de malla/hierro → hierro/diamante → diamante → diamante/netherita) y los zombis armas. Desde el nivel 3 el equipo
puede venir encantado. Solo sueltan ese equipo un 2 % de las veces. Los jefes no cambian.
Cada vez que sube (o baja) el nivel sale un **aviso en el chat**.

Los **illagers** (evocador, vindicador, saqueador, ilusionista), las **brujas** y el **devastador** ya no sueltan botín
(tampoco el tótem de inmortalidad).

### Mini monstruos
Mini esqueleto, mini creeper (explosión más pequeña), mini araña y mini enderman: la mitad de tamaño y de vida, más
rápidos; aparecen de noche en el mundo normal y sueltan el botín de su versión normal.

### Cíclope
Gigante de un ojo (3 bloques de alto, 40 ❤) en **todas las dimensiones**, con textura propia en cada una. Golpea con un
garrote y cada 8 s pisotea el suelo: daña y lanza por los aires a todo lo que tenga a 4,5 bloques. Suelta un **ojo de
cíclope** (si lo mata un jugador), cuero y botín de su dimensión (hierro, oro, perlas, fragmentos del vacío, draconita o
fragmentos de eco).

### Tótems
**En la mano te salvan de morir** como el de inmortalidad (y además):

| Tótem | Efecto extra | Receta (`_X_ / XNX / _O_`, N núcleo, O ojo de cíclope) |
|---|---|---|
| Llamas | resistencia al fuego; quema a los enemigos cercanos | X polvo de blaze |
| Vacío | también salva del vacío (te lleva al punto de aparición); si no, te teletransporta lejos | X fragmento del vacío |
| Tormenta | rayos sobre los enemigos cercanos y Velocidad II | X pararrayos |
| Vida | recuperas 5 ❤, Regeneración III y Absorción IV | X rodaja de sandía reluciente |
| Eco | invisibilidad; los enemigos quedan a oscuras, lentos y débiles | X fragmento de eco |

**Pasivos** (funcionan desde cualquier parte del inventario; receta `_X_ / XNX / _X_`):
Prisa (Prisa I, bloque de redstone), Viento (Velocidad I, pluma), Marino (respiración acuática y gracia del delfín,
cristales de prismarina) y Nocturno (visión nocturna, zanahoria dorada).

**Núcleo de tótem**: `_G_ / GEG / _G_` (oro, esmeralda). También salen tótems en los cofres de las estructuras.

### Piedras de viaje y mapa del mundo
**Piedra de viaje** (`_A_ / SES / BBB`: amatista, ladrillos de piedra, perla de ender, pizarra pulida): clic derecho la
descubre y abre el mapa. Aparecen en todas las estructuras nuevas. Si la colocas con un nombre puesto en el yunque, usa
ese nombre; si no, recibe uno inventado.

**Minimapa** (arriba a la derecha, 64×64 bloques, tecla **N** para ocultarlo): terreno alrededor, flecha hacia donde miras, norte y coordenadas; baja si tienes efectos activos.

**Panel de lo que miras** (arriba al centro, tecla **O** para ocultarlo): icono y nombre del bloque o criatura, herramienta que pide (verde si puedes picarlo, rojo si no), crecimiento de cultivos, vida, armadura, dueño, si es cría y de qué mod es.

**Visor de recetas** (tecla **R**): todos los objetos con buscador (`@mimod` = solo Dragon Realm); clic izquierdo = cómo se fabrica, clic derecho = en qué se usa, rueda para pasar recetas. En cualquier inventario, **R** o **U** sobre un objeto abre su receta o sus usos.

**Lista de objetos en el inventario**: al abrir el inventario o cualquier cofre, a la derecha aparece la lista de todos los objetos con buscador y páginas (rueda o < >). Clic izquierdo = cómo se fabrica, clic derecho = para qué sirve. Se quita con `itemPanel=false` en `config/mimod-client.properties`.

**Opciones del cliente**: `config/mimod-client.properties` guarda si se ven el panel y el minimapa.

**Mapa del mundo** (tecla **M**): muestra el terreno que has explorado (se guarda en `.minecraft/mimod_map/` por mundo y
dimensión), tu posición y las piedras descubiertas. Tiene **relieve** (sombras según la altura), el **agua más oscura cuanto
más honda**, la hierba y las hojas con el **color de su bioma**, y **modo cueva**: bajo tierra el mapa y el minimapa muestran
las cuevas a tu altura. Arrastra para moverte, rueda para el zoom, espacio para centrarte.
**Clic en una piedra** (en el mapa o en la lista de la izquierda, que incluye las de otras dimensiones) para viajar:
1 nivel de experiencia en la misma dimensión, 3 a otra dimensión (gratis en creativo).
**Puntos guardados:** clic derecho en el mapa guarda ese sitio y «Guardar aquí», el sitio donde estás. Clic en un punto para cambiarle el nombre o el
color, o borrarlo. Se guardan por mundo en `puntos.json`, junto al terreno explorado. **Tú** sales como una flecha con una onda alrededor (en el borde si estás fuera de la vista)
y una **calavera** marca tu **última muerte**. Los puntos y la calavera salen también en el minimapa; si quedan lejos, en el borde, hacia donde están.

### Misiones
181 misiones en 8 capítulos (Supervivencia, Nether y End, Minas abandonadas, Tierras del Vacío, Reino del Dragón,
Abismo de Sculk, **Exploración** e **Inventos**) de cuatro tipos: **derrotar** criaturas (vanilla y del mod), **conseguir**
objetos, **viajar** a dimensiones (o biomas) y **explorar** estructuras (entrar en ellas). Además, un capítulo de **3 misiones diarias** que cambian cada día.
Todas están disponibles desde el principio; al completarlas recibes objetos y experiencia. El progreso se guarda por jugador
(se conserva al morir).

**Pantalla de misiones** (tecla **J**, configurable en Controles → Dragon Realm, o clic derecho con el libro): barra de
progreso total, capítulos con su avance a la izquierda y, a la derecha, cada misión con su barra `n/m` y la recompensa
(pasa el ratón sobre ella para ver el objeto y la experiencia). Al completar una misión aparece un aviso emergente como el
de los logros. En el chat siguen disponibles `/misiones` y `/misiones <capítulo>`.

### Historia principal (diálogos con aldeanos)
En el menú de cualquier aldeano adulto, el botón **Historia** cuenta el siguiente paso de una aventura encadenada que
recorre los reinos: al hablar aceptas el paso (solo cuenta desde entonces); al cumplirlo, vuelve con un aldeano para
seguir. Cada arco se abre al terminar el anterior y cada paso da su recompensa; el último paso de cada arco da un artefacto único.

| Arco | Pasos |
|---|---|
| Mundo normal | derrotar 3 bandidos → explorar un campamento bandido → derrotar al jefe bandido |
| Nether | viajar al Nether → explorar la fortaleza piglin → derrotar al Rey Piglin |
| Fin | viajar al Fin → derrotar a la dragona del Fin |
| Tierras del Vacío | viajar → explorar la fortaleza del vacío → derrotar al Señor del Vacío |
| Reino del Dragón | viajar → explorar la ciudadela dragón → derrotar al caballero dragón |
| Abismo de Sculk | viajar → explorar la catedral de sculk → derrotar a la Reina Sculk |
| Islas del Cielo | viajar → explorar el templo del viento → derrotar a la Reina de Escarcha (estrella del Nether) |
| Abismo Marino | viajar → llegar a la fosa abisal → derrotar al **Leviatán** (ver [El Leviatán](#el-leviatán)) → **Colgante de la marea** |

**Dragones elementales** (ideas de Ice and Fire, modelo y código propios): dragones de **fuego** (badlands, desiertos, colinas),
**hielo** (nieve y picos helados) y **rayo** (junglas y sabanas), muy raros. Tienen **niveles 1-10 en 5 etapas** (crecen al comer carne,
con el tiempo y al pelear): vida 30 → 200, más daño, armadura y tamaño; desde el nivel 5 echan su **aliento** (fuego que quema, hielo
que congela y ralentiza, rayo que debilita; el del rayo adulto además llama rayos). Los salvajes de etapa 3+ atacan, tienen su guarida
donde aparecen y duermen allí de noche. Al morir sueltan **escamas** según su nivel y los adultos (etapa 4+) a veces un **huevo**.
El huevo es un bloque: nace en **2 minutos** si está junto a fuego/lava/fogata (fuego), junto a agua (hielo) o a cielo abierto con
lluvia (rayo), y la cría es de quien lo puso. Desde el nivel 7 se **monta** y vuela (mano vacía; mira arriba/abajo para subir o bajar).
Lingote de oro: marca su guarida. **Armadura de escamas** (casco, peto, grebas, botas) con bonus de set: fuego = resistencia al fuego y
fuerza; hielo = resistencia y regeneración; rayo = velocidad y prisa.

**Más estructuras del mundo normal**: **faro** en la costa (escalera hasta la linterna y cofre en el balcón); **mina enana
abandonada** bajo tierra (3 variantes: piedra, pizarra profunda y granito; dos pisos de galerías al azar con raíles, soportes y
vagonetas con cofre, unidos por un pozo con escaleras; salas de forja, veta rica con diamantes y gólems de mena, almacén con TNT,
derrumbe con telarañas y arañas, lago o caída de lava y campamento de mineros); **torre de la bruja** en el pantano (sobre pilotes, calderos, soporte de pociones y un huerto con mandrágoras y otras
hierbas raras); **monasterio de montaña** (claustro, fuente, capilla con campana, biblioteca con mesa de encantar y libros encantados,
monjes); **barco pirata varado** en la playa (velas, cañones, bodega y el camarote del capitán con mapas del tesoro); **arena de
gladiadores** (gradas y ruedo de arena: pisa cerca del núcleo y empiezan **5 oleadas**; al vencerlas, cofre de premio con diamantes,
equipo encantado y tótems). **Cementerio maldito** (tumbas, verjas y un mausoleo con cofre; de noche salen zombis, esqueletos y
espectros de tumba, y **fantasmas** que flotan hacia ti, debilitan al acercarse y se desvanecen con el sol). En el Abismo Marino, el **Templo del Abismo Marino**: palacio sumergido de prismarina con el **trono del leviatán**
(3 oleadas de criaturas del abismo y luego el leviatán).

**Criaturas por dimensión** (3 en cada una, con misiones de caza): mundo normal (espectro de tumba, trol de las montañas, acechador de
espinas), Nether (diablillo de brasas, bruto de basalto, reptador de almas), End (reptador del End, centinela del End, fuego fatuo de coro),
Tierras del Vacío (merodeador, bruto de ceniza, fuego fatuo de prisma), Reino Dragón (guerrero dracónido, dragoncillo, chamán de escamas
que llama refuerzos), Abismo de Sculk (reptador del eco, horror de sculk, fuego fatuo resonante), Reino del Cielo (arpía de tormenta,
carnero de nube, duendecillo de escarcha) y Abismo Marino (rape abisal, bruto de coral, cangrejo de la fosa).

**Mejoras del mundo**:
- **Aldeanos con aspecto de persona**: los aldeanos normales se ven como gente (hombres y mujeres, dos tonos de piel) con la ropa
  de su oficio: sombrero de paja del granjero, túnica del bibliotecario, capucha del clérigo, delantal del herrero, etc.
- **Ataques propios**: los brutos golpean el suelo, los acechadores aúllan y aceleran a su manada, los reptadores lanzan red
  pegajosa y los flotantes hacen llover chispas y se esfuman al recibir golpes. **Mini-jefes**: el trol de las montañas y el horror
  de sculk (más grandes, triple de vida y barra de jefe).
- **Noches con evento**: de noche, en el **cementerio maldito** se levantan los muertos, y en el **faro** una tormenta trae piratas
  (ahogados, saqueadores y un vindicador). Una vez por noche.
- **Aldeas de Minecraft más vivas**: pueden salir una **plaza con fuente**, un **mercado** con puestos y toldos y una **taberna**
  con su tabernero, en las aldeas de llanura, desierto, sabana, nieve y taiga.
- **Reliquias únicas** (artefactos con efecto mientras los llevas): lente del farero (visión nocturna, faro), cinturón del capataz
  enano (prisa, mina), anillo de la bruja (regeneración), rosario del monje (resistencia), doblón del capitán (gracia de delfín,
  barco pirata), laurel del campeón (fuerza, arena), anillo del sepulturero (velocidad, cementerio) y corona del leviatán (poder
  del conducto, templo del abismo).
- **Pesca de verdad**: cada sitio tiene sus peces (trucha en ríos, bagre en pantanos, piraña en la jungla, atún en el mar, pez de
  hielo en aguas frías, pez sol en mares cálidos, carpa en lagos, pez ciego en cuevas; y anguila abisal, pez linterna, koi de las nubes,
  carpa de brasa, pez del Vacío, pez del eco y pez de Ender en sus dimensiones). **Cañas mejorables** en la mesa de herrería (hilo +
  caña + hierro, diamante o netherita): pican antes y sacan más peces locales; desde diamante, **peces legendarios** (koi dorado, rey
  anguila del abismo, pez estelar y salmón de fuego) que al comerlos dan efectos fuertes.
- **Mazmorras al azar**: con la **llave de mazmorra** (oro, perla de Ender y hierro; también en cofres) entras en una mazmorra
  **nueva cada vez**: 16 salas unidas por pasillos al azar, salas de combate, **trampas** de flechas y de lava, un tesoro, la sala de
  la **llave del jefe** y la sala del **jefe final** (rey liche, gólem de cristal, trol o horror de sculk) tras una reja cerrada.
  Al vencerlo aparecen la **salida** y un cofre de premio con más llaves.
- **Rey liche**: en las noches de **luna llena** se levanta en el cementerio maldito (con barra de jefe). Lanza calaveras de wither,
  congela con una nova de escarcha, levanta esqueletos (y fantasmas en su segunda fase, cuando además se teletransporta a tu espalda).
  Suelta **huesos del liche** y una pieza del **set de hueso** (corona, peto, grebas y botas; set completo: fuerza y visión nocturna).
- **Abismo Marino**: **barcos hundidos** y **ruinas de coral** con cofres que traen pociones de respiración acuática.


**Estructuras de dragones**: **nidos de dragón** de fuego (badlands, desierto, colinas), hielo (nieve, picos helados) y rayo
(junglas, sabanas): cráter quemado, congelado o calcinado con un montón de oro, 2 huevos, 2 cofres y un **adulto dormido**. Duerme
mientras nadie se acerque: de pie lo despiertas a 8 bloques, **agachado** puedes llegar a 2,5 para robar los huevos (si le pegas, se
despierta). **Cueva del tesoro** bajo tierra (de fuego, hielo o rayo): un dragón adulto sobre su botín, 3 cofres y un huevo.
**Campamento de cazadores de dragones**: tiendas, ballestas, fogata y un **cazador** que compra escamas (4 → 8 esmeraldas) y huevos
(48 esmeraldas) y vende ballestas y flechas espectrales.

### El Leviatán
El terror del Abismo Marino: una serpiente de **unos 50 bloques** (1024 de vida) cuyo cuerpo serpentea detrás de la cabeza. Nace rara vez en la fosa abisal, guarda el trono del Templo y,
con el evento **Caza del Leviatán** (`/eventodim leviathan_hunt`), sale de lo hondo a buscarte.

- **Acecho:** antes de atacar te rodea en la oscuridad unos 15 segundos. Oyes su corazón y la vista se te nubla.
- **Embestida:** se frena, ruge y sale disparado. Puede **atraparte en las fauces** y arrastrarte al fondo: agacharse no sirve, golpéalo para que te suelte.
- **Chorro abisal:** un rayo recto de 32 bloques que gira despacio; las paredes lo paran.
- **Salto:** si ves burbujas a tus pies, apártate: sube desde el fondo con la boca abierta. Rompe los botes de un golpe y los navíos de tres (respeta `mobGriefing`).
- **Coletazo** si te quedas junto al cuerpo, y **remolino** desde la 2.ª fase.
- **Fases:** a 2/3 de vida pega más fuerte y llama ahogados; a la mitad, guardianes del vacío; a 1/3 **pierde las placas del lomo**: es más rápido, pero recibe un 35 % más de daño.
- **Punto débil:** la cabeza (×1,5) y, con la boca abierta, otro ×1,5. El cuerpo solo recibe ×0,7 y la cola ×0,5.
- Sin jugadores cerca, caza peces, calamares y delfines.

**Equipo de leviatán:** el Leviatán suelta 14-22 **escamas de leviatán** (armadura con bonus de set *respiración acuática + poder del conducto*, espada, pico, hacha, pala, azada, daga, lanza y guadaña) y, con un 35 % de probabilidad, un **huevo de leviatán**: nace una **cría de leviatán** domada (come pescado) que, a 20 bloques o menos de ti, te da **respiración acuática y fuerza**, que duran 30 s más después de alejarte.


### Modelos de las criaturas
Las 151 criaturas y vehículos tienen modelo y textura propios, no de vanilla, con textura a doble resolución, materiales con relieve
(pelaje, plumas, escamas, metal remachado, roca con vetas, cristal, corteza, tela raída) y brillo de varios tonos. Los genera
`tools/gen_rigs.py` en `assets/mimod/rigs/*.json` (los lee `RigModel` en el cliente) junto a sus texturas con las mismas UV. El mímico
cerrado parece un cofre de verdad: solo abre la tapa y enseña dientes, ojos y lengua cuando ataca.

Texturas y modelos: `python3 tools/gen_textures.py` los regenera (requiere Pillow; con `pyoxipng` además los comprime sin pérdida).
Los generadores comparten `tools/res.py` y solo escriben lo que cambia.

Los modelos de objeto y bloque sencillos no tienen archivo: `DefaultModels` los deduce del tipo de objeto y de la textura con su mismo nombre.
Un paquete de recursos puede sustituir cualquiera poniendo su JSON en `assets/mimod/models/…`, como siempre.

## Compilar

```bash
./gradlew build
```

El jar queda en `build/libs/dragon-realm-mod-<versión>.jar` (el `-sources.jar` no hace falta).
Cópialo a la carpeta `mods/` junto con Fabric API.

Para probar en desarrollo: `./gradlew runClient`.

## Pruebas

`tools/smoke.sh` (necesita `xvfb-run`, un minuto y medio) abre el cliente en una pantalla virtual y comprueba que no se cierra al abrir las
pantallas, dibujar todas las criaturas, bloques, objetos y armaduras y visitar las dimensiones, y que nada se sale ni se pisa en las ventanas. No hace capturas.

`./gradlew runGameTest` (también corre dentro de `./gradlew build`) ejecuta 223 GameTests en un servidor headless:
portales, teletransporte, generación de las dimensiones y sus biomas, criaturas, progresión de jefes, armaduras (vacío, Warden, Wither),
botas silenciosas, espadas, mazos 3x3, mirada del vigía, ballestas, aparición en minas, Warden, estructuras, rareza de los cofres,
rareza de fabricación y enfriamientos, habilidad sónica, categorías de habilidades, habilidades de hachas y arcos, bonus de set, gemas, encantador rúnico, jefes finales, dragón domado, progresión abierta en 7 líneas, reputación con aldeas, mejora de armas, títulos, diario del explorador, misiones diarias, aldeanos nuevos, armas nuevas, herramientas de gema, imán, barra de vida, bosque de cristal, monturas, asedio a la aldea, aviso de dificultad, encantamientos nuevos y niveles vanilla, manzanas de mena, gólems de mena, mazmorras con oleadas, eventos al azar, brújula del explorador, torre del mago y archimago, eclipse, mascotas que pelean, gólem corrupto, guardián del vacío, bolsa de minerales, logros, pociones combinadas, misiones, encantamientos, probabilidad de habilidad, frasco de experiencia, horno factoría, gusano de mina, almacenamiento, mochilas, estructuras nuevas, monstruos por días, botín de illagers, mini monstruos, cíclope, tótems, piedras de viaje, torres de jefe por bioma y campeones, aldea medieval, herrero del pueblo, jornaleros contratables, aldeanos con vida propia (relaciones, regalos, matrimonio e hijos), Islas del Cielo y su portal, Abismo Marino (Leviatán, manta abisal, equipo de escamas y cría de leviatán), monstruos del Nether, Rey Piglin, gólem de cristal, herrero enano, pozo de los deseos, mapas del tesoro, corazón del dragón, menas de jade, ópalo y granate, jefes del cielo, bandidos y caravanas, monturas salvajes y capibara mascota, cocina de caza, ventiscas y sequías, historia principal, botines y recetas.
Uno de ellos revisa lo visual sin abrir el juego: que cada objeto, bloque y criatura tenga modelo y texturas,
que cada nombre tenga traducción y que cada receta y botín cargue.
La configuración acepta la EULA de Minecraft (`eula = true` en `build.gradle`).

## Clases de personaje
Pulsa **Y** para elegir clase cuando quieras (la primera es gratis; cambiarla cuesta 5 niveles). Habilidades en **Z**, **G** (nivel 10) y **V** (nivel 20), con su tiempo de espera en el HUD.
- **Guerrero**: +3 corazones y armadura. Carga, Grito de guerra, Torbellino.
- **Mago**: esperas un 30 % más cortas. Bola de fuego, Escudo arcano, Teletransporte.
- **Arquero**: más velocidad. Disparo triple, Flecha explosiva, Salto atrás.
- **Pícaro**: ataca y corre más rápido. Sigilo, Puñalada por la espalda, Bomba de humo.

## Herramientas mejoradas
La **Forja de Mejora** también acepta picos, hachas, palas, azadas y tijeras: cada nivel (hasta +10) suma +1,5 de velocidad de picado (como Eficiencia, y se acumula con ella). Las hachas ganan además daño.

## Magia
- **Maná**: barra azul junto a las casillas de habilidad; se recarga sola. Sube con la rama Magia, la clase mago (+50) y los zafiros de la armadura (+10 cada uno). Las habilidades del mago gastan maná.
- **Báculos** (madera, cristal, abismo, dragón): clic derecho lanza el hechizo elegido; **B** cambia de hechizo. Mejor báculo = más poder y menos coste. Se mejoran en la Forja de Mejora.
- **Libros de hechizo**: al leerlos aprendes el hechizo. Cada escuela tiene 5 rangos: **bajo, medio, alto, rey y divino**.
  Fuego: bola de fuego, lluvia de fuego, ola de llamas, meteoro, infierno · Hielo: rayo de escarcha, nova, ventisca, prisión de hielo, cero absoluto ·
  Rayo: chispa, relámpago, rayo en cadena, tormenta, ira del cielo · Vida: curar, regeneración, purificar, santuario, renacer ·
  Sombra: drenar vida, lobos de sombra, maldición, paso sombrío, eclipse (×1,5 con el set de hueso) · Tierra: empujón, muro de piedra, terremoto, piel de piedra, cataclismo.
  Bajos y medios en la torre de bruja y mazmorras; altos y rey en premios de mazmorra y jefes; divinos muy raros (premio de mazmorra, rey liche, leviatán, dragón abisal, rey cíclope).
- **Por elemento hay 39 hechizos**: 15 bajos, 9 medios, 7 altos, 5 reyes y 3 divinos (234 en total). Además de los anteriores, cada elemento tiene dardos, toques, esquirlas, pulsos, ondas, lanzas, ráfagas, embestidas, armaduras, auras, torbellinos, haces, bombardeos, juicios, dominios, avatares, diluvios, apocalipsis y ascensiones, con el efecto de su elemento (fuego quema, hielo congela, rayo daño extra, vida cura, sombra marchita, tierra lanza por los aires).
- **Grimorio (H)**: 6 espacios para los hechizos que llevas (B pasa entre ellos). Solo un divino; si lo llevas, de los otros elementos solo cabe un alto y el resto tienen que ser bajos. Sin divino: hasta 3 reyes (máximo 2 del mismo elemento), y si llevas alguno el resto solo puede ser medio o bajo. El grimorio tiene pestañas por elemento y rango.

## Niveles de los monstruos
Cada monstruo normal nace con su nivel (se ve en su barra de vida, «Nv»). El rango sube con los días del mundo:
días 0–4 → nivel 1–4 · días 5–14 → 3–7 · 15–29 → 6–10 · 30–49 → 9–13 · 50–79 → 12–16 · 80+ → 15–19.
Cada nivel da +6 % de vida y +4 % de daño, y al matarlo sueltan experiencia extra según su nivel.
Además cada monstruo tiene un 5 % de probabilidad de traer cada efecto (fuerza, velocidad, resistencia, resistencia al fuego, regeneración, salto).
**Luna de sangre**: 15 % por efecto y todos salen con el nivel máximo de su etapa.

## Apariencia de armadura
El **espejo de apariencia** (oro, amatista, panel de cristal y palo) cambia cómo se ve tu armadura sin cambiar su protección: con una pieza de armadura en la otra mano, la que llevas puesta en ese mismo hueco toma su aspecto (la pieza de la mano no se gasta). Agachado, el espejo quita todos los aspectos. La descripción de la pieza muestra el aspecto que lleva.

## Contratos de jefe
El **tablón de recompensas** ofrece cada día, además de las cacerías y entregas, un **contrato de jefe**: uno de los 24 jefes del mod. Al usar el tablón queda aceptado; al matar a ese jefe recibes **su fragmento** (ya ligado a ti, como si lo hubiera soltado) y 600 de experiencia. Así puedes completar la armadura definitiva sin depender solo del 20 %.

## Torre infinita
Con el **sello de la torre infinita** (obsidiana, ojos de ender, llave de mazmorra y diamante) entras en una sala de la dimensión de mazmorras. Cada piso es una oleada: empieza con 3 monstruos y sale uno más cada 2 pisos (hasta 12), con más nivel según subes; **cada 5 pisos aparece uno de los jefes** del mod. Al limpiar un piso recibes esmeraldas y experiencia (en pisos de jefe, también diamantes; cada 20, chatarra de netherita) y subes al siguiente. Al morir o abandonar (agachado + sello) se guarda tu **récord**; `/torre` muestra los récords de los jugadores conectados.

## Bloques
Casi todos los bloques tienen dibujo propio (`tools/gen_blocks.py`). Cada **trono y altar de jefe** lleva su emblema, pináculos en las esquinas y la gema en relieve; cada **máquina** se reconoce por el frente y se ve
encendida o apagada; cada **mena** crece con la forma de su gema; los once **cultivos** y las **hierbas** tienen silueta propia; cada **madera** tiene su corteza, su copa y su puerta; y los seis **portales** se mueven de forma distinta.

## Objetos
Los 304 objetos pequeños tienen dibujo propio (`tools/gen_items.py`). Cada **fragmento de jefe** es un cuarto de medallón con el emblema de su jefe; cada **libro de hechizo** lleva el símbolo de su escuela y, según el rango, cantoneras de plata,
oro, amatista o diamante; **anillos, colgantes, cinturones y tótems** se distinguen por su forma y no solo por el color; cada **gema** tiene su talla, cada **pez** su silueta y cada **plato** sus ingredientes a la vista.

## Partículas
18 propias (`tools/gen_particles.py`): llamarada de dragón, fuego de alma, ascuas, copos, rayos, espectros, hojas, pétalos, esquirlas, fragmentos de vacío, ecos de sculk, medusas, esporas, luciérnagas, runas, destellos, ondas de choque y tajos.
Las usan los hechizos, los dragones, los jefes, las espadas, las criaturas de cada dimensión y los portales; los golpes de área dejan una onda en el suelo del tamaño exacto del golpe, y cada bioma propio tiene su ambiente.

## Cielos
Cada dimensión a cielo abierto tiene el suyo (`tools/gen_skies.py`), con estrellas propias, estrellas fugaces y un horizonte que se funde con la niebla:
- **Reino del Dragón**: un sol que es un ojo de dragón ardiendo, y una luna partida.
- **Tierras del Vacío**: un agujero negro con su disco, una galaxia y nebulosas.
- **Reino del Cielo**: un planeta con anillos, islas lejanas con cascadas y, de noche, auroras. El sol y la luna siguen la hora.
- **Abismo Marino**: una luna gigante, otra rota y auroras turquesa sobre el mar.
- **Bosque del Ocaso**: un sol enorme que nunca termina de ponerse.

## Texturas de los jefes
Los 29 jefes (los 24 de los fragmentos, el Devorador, el gusano colosal, el gólem de cristal y los mini-jefes) llevan textura al **doble de resolución**: luz desde arriba con sombras frías y brillos cálidos, relieve en juntas y escamas, arañazos en el metal, mechones en el pelaje, trama en la tela, suciedad en las partes bajas y el resplandor de sus partes brillantes derramado alrededor.

## Guía del aventurero
Libro azul que recibes al entrar por primera vez (también si ya jugabas antes de que existiera). Se fabrica con libro + pluma y se abre además con el botón **Guía** de la pantalla de misiones (J). Tiene 13 capítulos cortos, uno por sistema, con las teclas que tengas puestas, y una lista de 8 **primeros pasos** que se marcan solos.

## Casa propia
La **piedra del hogar** (farol, esmeralda, cama y ladrillos de piedra) marca tu casa; solo puedes tener una y solo tú (o un operador) puedes romperla.
- **Terreno protegido** (24 bloques): no aparecen monstruos de forma natural y las explosiones de criaturas y los jefes no rompen bloques.
- **Nivel 1–5**: sube cada 3 comodidades *distintas* a 8 bloques de la piedra (cama, puerta, luz, ventana, almacén, cocina, chimenea, asiento, alfombra, maceta, libros, taller, encantamientos, huerto y adornos). Clic derecho dice cuáles tienes y cuántas faltan.
- **Ventajas en casa**: nivel 2 regeneración si estás herido y sin pelear, 3 suerte, 4 prisa, 5 resistencia. Dormir en casa da 2, 4 o 6 corazones extra durante 10 minutos.
- **`/casa`** te lleva desde cualquier dimensión (no en combate ni desde una mazmorra); la espera baja de 10 a 2 minutos con el nivel.

## Estaciones
El mundo normal pasa por **primavera, verano, otoño e invierno**, 10 días cada una (opción «Días por estación», 0–60; 0 las apaga). El minimapa muestra la actual y el **calendario** (reloj rodeado de papel) o `/estacion` dicen cuánto queda; un operador puede saltar con `/estacion primavera|verano|otono|invierno`.
- **Primavera**: los cultivos crecen un 50 % más. **Verano**: un 20 %.
- **Otoño**: la mitad de las cosechas maduras dan uno más; hojas naranjas.
- **Invierno**: en los biomas templados nieva en vez de llover y la nieve cuaja (se derrite sola en primavera, también la nieve en capas que pongas al aire libre), los cultivos sin techo crecen a la mitad y los monstruos nacen con un nivel más.
Desiertos, selvas, biomas ya fríos y las demás dimensiones no cambian.

## Árbol de habilidades
En la pantalla de clases (Y) hay un botón **Árbol de habilidades** (también `/arbol`, `/arbol aprender <nodo>`). Cada nivel que subes en cualquier habilidad (combate, magia, comercio…) da **1 punto**. Tres ramas de 5 nodos con rangos; cada nodo pide el anterior:
- **Guerrero**: Fuerza (+daño) → Vitalidad (+corazones) → Furia (+velocidad de ataque) → Berserker (+10 % de daño); Portador (requisitos de armadura −4 por rango).
- **Explorador**: Celeridad → Caída suave → Alcance → Pulmones; Fortuna (+suerte).
- **Guardián**: Pico ágil → Eficiencia; Coraza (+armadura) → Firmeza (empuje) → Baluarte (+dureza).
Reiniciar devuelve todos los puntos por 5 niveles de experiencia.

## Requisitos de armadura
Las armaduras fuertes piden **nivel de combate** (lo dice su descripción): hierro nada, diamante 5, jade y ópalo 5, granate y vacío 7, netherita, umbrita, hueso y escamas de dragón 9, draconita, wither y leviatán 11, resonita y guardián 13 y la definitiva 20. Un operador puede apagarlo en las opciones (X). Si no llegas, cada pieza pesa: lentitud y fatiga de minería; con 2 piezas, debilidad; con 3 o más, lentitud II. El nodo Portador baja el requisito. Misiones: conseguir un peto de diamante y uno de netherita.

## Habilidades de mascota
Las monturas domadas y las crías de dragón aprenden ataques al subir de nivel: **embestida** (desde nivel 2), **rugido** (60 %: empuja y debilita a los monstruos cercanos) y **aliento de fuego** (nivel máximo; los dragones ya tienen el suyo). Atacan solas a su objetivo o a quien hiera a su dueño; rugen si hay 3 enemigos o más. Misiones: conseguir los huevos de dragón de hielo y de rayo.

## Eventos de cada dimensión

**Con los días, más monstruos:** según el nivel de dificultad del mundo (0–5, sube con los días), la luna de sangre, la invasión del vacío, el asedio y el asalto de bandidos son hasta 2,5 veces más frecuentes, y los eventos de dimensión llegan más a menudo (en el mundo normal, de 1 entre 40 a 1 entre 16 por minuto).
Cada minuto, en una dimensión con jugadores, puede empezar un evento propio (3 minutos). Al acabar, quien haya matado criaturas del evento (o aguantado un peligro) recibe un botín del tesoro de esa dimensión. Comando: `/eventodim <nombre>` y `/eventodim fin`.
- **Mundo normal**: Temblores (sale el **gusano colosal**).
- **Nether**: Tormenta de ceniza (quema sin resistencia al fuego) · Cacería de almas (horda).
- **End**: Vientos del vacío (te levantan) · Lluvia de estrellas (caen tesoros).
- **Tierras del Vacío**: Grieta del vacío (horda) · Lluvia de cristales.
- **Reino del Dragón**: Vuelo de dragones (horda) · Lluvia de fuego.
- **Abismo de Sculk**: El Gran Silencio (oscuridad) · Enjambre de ecos (horda).
- **Reino del Cielo**: Tormenta eléctrica · Vientos dorados (velocidad, salto y regalos).
- **Abismo Marino**: Marea creciente (horda) · Bioluminiscencia (visión, gracia del delfín y tesoros).

## Gusano colosal (sub-jefe)
No sale hasta el **día 5**; hasta el día 30 viene debilitado (130 de vida, 40 % menos de daño y un solo acompañante). 260 de vida, barra de jefe. Se entierra (invisible e invulnerable) y sale bajo ti lanzándote por los aires, escupe nubes de ácido y en la segunda fase llama a gusanos de mina. Suelta cristales, diamantes, esmeraldas y a veces un libro de hechizo de tierra alto.

## Procesado de minerales (idea de Mekanism)
Máquinas con combustible (como el horno). Los polvos se funden en lingotes.
- **Cámara de enriquecimiento** (×2): mena o metal en bruto → 2 polvos. También: mena de carbón/diamante/esmeralda ×2, redstone/lapislázuli ×12, polvo sucio → polvo, grava → pedernal.
- **Cámara purificadora** (×3, gasta **cápsulas de oxígeno**: botella + 2 algas): mena → 3 grumos; esquirla → grumo; escombros ancestrales → 2 de chatarra de netherita.
- **Cámara de inyección química** (×4, gasta **viales de ácido**: botella + pólvora + harina de hueso): mena → 4 esquirlas.
- **Trituradora**: grumo → polvo sucio, lingote → polvo, roca → grava → arena, hueso → 6 harinas, vara de blaze → 4 polvos.
- **Mejora de velocidad** (hasta 8 en su ranura): cada una +1× de velocidad, gastando algo más de combustible.
Cadena ×4: inyección → purificador → trituradora → enriquecimiento → horno. Las tolvas meten arriba (entrada), por los lados (combustible y gas) y sacan por abajo.

## Mazos grandes y durabilidad
- Hay mazos normales de umbrita, draconita, resonita, leviatán, jade, ópalo y granate.
- Para cada material (piedra, hierro, oro, diamante, netherita y las menas del mod) hay cuatro mazos grandes: **reforzado** (5x5), **de impacto** (3x3x3), **de impacto reforzado** (5x5x3) y **destructor** (5x5x5).
- Cada mazo grande se fabrica con el mazo normal, su núcleo y 2 lingotes del material.
- Hay cuatro núcleos: reforzado (obsidiana + bloque de hierro), de impacto (TNT + redstone), de impacto reforzado (los dos núcleos anteriores + oro + diamantes) y destructor (TNT, vara de blaze y bloques de diamante).
- Los mazos más grandes son más duraderos y más lentos.
- Agachado, cualquier mazo rompe solo 1 bloque.
- Con poca durabilidad, la descripción avisa de que el mazo está a punto de romperse.
- **Durabilidad en la descripción** de cualquier objeto que se gaste. La tecla **Ñ** (punto y coma) cambia el modo: barra, números, texto (de «Intacto» a «A punto de romperse») u oculta. El modo se guarda en `config/mimod-client.properties`.

## Tubos de almacenamiento
- El **tubo de almacenamiento** une el terminal con cofres, barriles y cajas de shulker que están lejos.
- Se fabrica con hierro, redstone y hierro en fila (salen 8).
- Los tubos se conectan solos a otros tubos, al terminal y a los contenedores, y pueden subir, bajar y ramificarse.
- La red llega a 256 contenedores como máximo.
- **Importador** y **exportador** (con un tubo, redstone y una tolva o un soltador): se colocan contra un cofre que queda fuera de la red.
  - El importador mete su contenido en la red, 8 objetos cada medio segundo.
  - El exportador deja en ese cofre el objeto de su filtro.
  - Para poner el filtro, haz clic derecho con el objeto; para borrarlo, agáchate y haz clic derecho con la mano vacía.
- En el terminal, el botón **#/A** ordena por cantidad o por nombre, y buscar `@mod` (p. ej. `@mimod`) filtra por mod.

## Bosque del Ocaso (dimensión)
- **Portal:** marco de bloques de musgo o ladrillos de piedra musgosos, encendido con **bayas luminosas**.
- El bosque vive en un atardecer eterno y tiene cuatro biomas: bosque, ruinas, pantano y glaciar.
- **Jefes en cadena, con candado:**
  - **Orden:** naga → liche del ocaso → rey minotauro → hidra → reina de las nieves.
  - **Zonas cerradas:** las ruinas, el pantano y el glaciar te rechazan hasta que vences al jefe anterior.
    - Ruinas: ceguera, debilidad y fatiga.
    - Pantano: hambre y veneno.
    - Glaciar: lentitud y frío.
  - **Invocación:** cada jefe sale de su **altar**. El altar solo responde si ya venciste al anterior y se apaga tras usarlo.
  - **Naga:** serpiente con segmentos que reciben golpes; embiste y te aprieta.
  - **Liche del ocaso:** rayos arcanos; se teletransporta y deja **copias falsas** que mueren de un golpe.
  - **Rey minotauro:** está al fondo del **laberinto**, que se abre con la **llave del laberinto** (la suelta el liche). Embiste y golpea el suelo; en el laberinto también hay minotauros y cofres.
  - **Hidra:** tres cabezas que escupen fuego. Pierde una cabeza por cada 45 de daño y le vuelve a crecer a los 10 s, salvo que esté ardiendo o el golpe sea de fuego (el muñón queda cauterizado). Con menos cabezas recibe más daño.
  - **Reina de las nieves:** es invulnerable mientras tenga sus 4 **escudos de hielo**, que se rehacen con el tiempo. Lanza rayos helados y un estallido de escarcha.
- **Trofeos y objetos de jefe:**
  - Cada jefe deja su **trofeo**, un busto decorativo.
  - **Cetro del liche:** rayo arcano.
  - **Tomo de muerte:** roba vida.
  - **Cetro de escarcha:** rayo que congela.
  - **Bola de cadena:** arma pesada con barrido en clic derecho.
  - Los objetos con cargas se recargan en el yunque con **escamas de naga**.
- **Fauna:** ardillas, pingüinos, cuervos, ciervos y **luciérnagas**. Atrapa una luciérnaga con un frasco de cristal para tener un **frasco de luciérnagas**, que da luz 15.
- **Arbustos de bayas de cobre y de hierro:** crecen mejor a oscuras y, maduros, dan pepitas. 9 pepitas de cobre forman un lingote.
- **Tendedero de secado** (5 palos): en un minuto convierte la carne en **cecina** y la carne podrida en cuero.
- Tiene su propia **historia** (botón «Historia»), con un anillo de premio al final.

## Cajones (idea de Storage Drawers)
- **Cajón de roble**: guarda un solo tipo de objeto en gran cantidad y lo muestra en el frente con el número.
- **Cajón compactador** (2 y 3 niveles): convierte solo lingote ↔ pepita ↔ bloque.
- Clic derecho mete; doble clic con la mano vacía mete todo lo igual; golpear saca un montón (agachado, uno).
- **Mejoras** (máx. 4, agachado con la mano vacía quita la última): capacidad I/II/III, vacío, imán, tolva e indicador de llenado.
- **Llaves**: bloquear el tipo, ocultar el número y cajón personal.
- **Controlador**: mete en todos los cajones conectados. Los cajones y el controlador se unen con los **tubos** a la red del terminal (los cajones se llenan antes que los cofres).

## Comerciantes goblin (idea de Goblin Traders)
- En **cuevas** del mundo normal (bajo y=50, sin cielo) aparece a veces un **comerciante goblin**: vende cosas raras por esmeraldas (diamantes, tótem, manzana encantada, cristal refinador…) y compra cobre en bruto.
- En el **Nether y las dimensiones del mod** aparece el **goblin del Nether**: cobra en lingotes de oro (chatarra de netherita, plantilla de netherita, fragmentos del vacío…) y compra cuarzo.
- Solo hay uno cerca a la vez y se va a los 10 minutos.

## Estructuras nuevas (ideas de Explorify)
- **Posada** (posadero, barra, camas), **campamento** (tiendas y hoguera), **granja** (huerto, corral y granjero), **atalaya** (mirador con cofre arriba),
  **mausoleo** (cripta con generadores), **alijo de provisiones**, **cruce con poste indicador**, **pirámide de las badlands** (trampa de TNT) y **barco del End estrellado**.
- El **poste indicador** (también se fabrica: tablones + brújula) dice al usarlo qué estructura queda más cerca, a cuántos bloques y hacia dónde.

## Menú de opciones (idea de Framework)
- Tecla **X**: opciones del cliente (panel de lo que miras, minimapa, lista de objetos, durabilidad) y del servidor.
- Las del servidor (goblins, eventos del mundo, niveles de monstruos y montones por cajón) se guardan en `config/mimod-server.properties`, solo las cambia un operador y se mandan a todos los jugadores.

## Baratijas y mímico (idea de Artifacts)
- 27 baratijas nuevas para las ranuras de artefactos (tecla K), cada una con un poder: fuerza, velocidad, subir bloques, minar rápido, no ser empujado, suerte, encogerse, más alcance, visión nocturna, respirar bajo el agua, nadar como delfín, héroe de la aldea, caer despacio, invisible al agacharse, inmune al wither o al veneno, robo de vida, prender fuego, espinas, rayos, correr al recibir daño, más invulnerabilidad, resistencia al fuego, imán, comida infinita y un tótem que te salva del vacío.
- Salen en los cofres de las estructuras nuevas y del **mímico**: un cofre que muerde si te acercas (mausoleo y pirámide de las badlands).

## Estructuras del Nether y madera por bioma (ideas de Formations)
- Nether: **choza de basalto**, **ruina de piedra negra**, **campamento del Nether**, **huerto de verrugas**, **costillar gigante**, **agujas de cuarzo**, **altar del ancla** y **santuario de lava**.
- Todas las estructuras del mod cambian la madera de roble por la del bioma (abeto, jungla, acacia, roble oscuro, abedul, cerezo o mangle) y cada cama sale de un color distinto.

## Ecología (ideas de Ecologics)
- Playas: **cocoteros** con **cocos** (se parten en trozos), **conchas** y el **cangrejo cocotero** (carne y pinzas; dos pinzas + oro = anillo de brazo largo).
- **Jarabe de arce**: usa un frasco de cristal sobre un tronco de arce; con trigo y huevo salen **tortitas**.
- **Hielo fino** en ríos y llanuras heladas: se rompe poco después de pisarlo.
- Los cactus sueltan a veces **higo chumbo** (se puede asar). Ardillas y pingüinos también salen en el mundo normal.

## Rocas y estalactitas (ideas de BCLib) y botón de opciones
- Formas por campos de distancia: **rocas** hechas de varias esferas en las dimensiones del mod y **estalactitas/estalagmitas** de piedra en las cuevas.
- En el menú de pausa hay un botón **Dragon Realm…** que abre las opciones (también con X).

## Tratos con bandidos
- Con mala reputación entre los aldeanos (mal visto u odiado) los bandidos no te atacan (salvo que les pegues) y te venden algo por esmeraldas: clic derecho para ver la oferta, otra vez con las esmeraldas en la mano para pagar.
- Pero pueden estafarte: 40 % cumplen, 20 % se quedan el dinero, 20 % te dan basura, 15 % te tiran algo del inventario al suelo y 5 % te roban algo y huyen (si lo derrotas, lo recuperas). Cada caso se explica con un mensaje.

## Guardias de aldea (idea de Guard Villagers)
- Cada aldea tiene hasta 2 **guardias** con espada que patrullan, atacan a los monstruos (menos creepers) y, si la aldea te odia, también a ti. Se puede desactivar en las opciones (X).

## Tablón de recompensas (idea de Bountiful)
- Cada día ofrece 2 **cacerías** y 2 **entregas** con premios grandes. Al usarlo se aceptan las cacerías y se cobran las entregas que lleves encima. Hay uno en la posada y se fabrica con tablones, una esmeralda y un palo.

## Cocina (idea de Farmer's Delight)
- **Tabla de cortar**: clic derecho con ternera, cerdo, pollo, pescado, calabaza o sandía para trocearlos (carne picada, beicon, trozos de pollo, filetes). Se cocinan en el horno.
- **Olla** sobre fuego (hoguera, fuego, magma o lava): echa los ingredientes y usa un cuenco para sacar 3 raciones. Recetas: estofado de ternera (carne picada + patata + zanahoria), sopa de pollo (pollo + zanahoria + patata + champiñón), guiso de pescado (filete + patata + alga) y huevos con beicon (beicon + huevo + pan). Agachado con la mano vacía vacías la olla.
- **Hamburguesa**: pan + hamburguesa a la plancha + zanahoria.

## Comodidades (ideas de Quark)
- Botón **⇅** en el inventario, cofres y cajas de shulker: junta los montones y los ordena.
- Clic derecho con la mano vacía en una escalera o losa de abajo: te sientas.

## Saco de dormir y hamaca (idea de Comforts)
- Sirven para pasar la noche como una cama, pero **no cambian tu punto de reaparición**. Saco: lana blanca + 3 de lana verde; hamaca: cuerdas y lana blanca.

## Jefes nuevos de las dimensiones
- **Reino del Dragón**: Matriarca Dracónica (Nido de la Matriarca: aliento de fuego, crías de dragón, lluvia de bolas de fuego) y Heraldo de Escamas (Bastión del Heraldo: embestida ardiente, onda de choque, anillo de fuego).
- **Abismo Sculk**: Guardián del Eco (Santuario del Eco: rayo sónico, pulso de oscuridad, rayos a todos) y Tejedor Sculk (Guarida del Tejedor: telarañas venenosas, salto por la espalda, robo de vida).
- **Abismo Marino**: Kraken Abisal (Gruta del Kraken: tinta, tirón de tentáculos, golpe con ahogados).
- Tres fases por vida: cada fase añade un ataque y ataca más seguido. Cada arena tiene un trono con 3 oleadas y el jefe.

## Fragmentos de jefe y armadura definitiva
- Cada uno de los 24 jefes suelta su fragmento con un 20 % de probabilidad, ligado a quien le dio el último golpe: solo esa persona puede recogerlo y en otro inventario se cae. Los jefes debilitados no sueltan fragmentos.
- Armadura definitiva (yelmo, peto, grebas y botas): 6 fragmentos concretos + la pieza de netherita. Más defensa que la netherita, no arde y, con las 4 piezas, da fuerza II, resistencia II, regeneración y resistencia al fuego.

## Jefe final: Devorador de Reinos
> Antes de los portales hubo un solo mundo, y un hambre sin forma que lo habitaba: el Devorador. Se comió el fuego del primer dragón,
> el silencio de las profundidades, la marea del abismo, el cielo y el ocaso. Los 24 guardianes que hoy custodian los reinos nacieron
> de lo que no pudo tragar, y entre todos lo encerraron. Su sello solo cede ante quien viste la armadura forjada con los pedazos de todos ellos.

- Se invoca con el **Sello de los Reinos** (estrella del Nether, netherita y fragmentos de eco), solo vistiendo la armadura definitiva completa.
- Aspecto: titán de obsidiana agrietada con el pecho abierto y el sol que devoró ardiendo entre las costillas. Detrás lleva el portal roto
  de los seis reinos con un eclipse; tiene máscara sin rostro con seis ojos, cornamenta inmensa, el cráneo del primer dragón en un hombro,
  una garra descomunal y una espada rota de seis fragmentos, uno de cada reino.
- 5 fases con título y diálogo propios (El Hambre, Las Llamas del Dragón, El Eco Silencioso, La Marea y la Escarcha, El Vacío Final).
  Al empezar cada una invoca jefes debilitados al azar: 4, 6, 8, 10 y 12. Mientras vivan, no recibe daño.
- 15 ataques (3 nuevos por fase), cada uno se anuncia en pantalla y se carga antes de lanzarse:
  Temblor Devorador, Cadenas del Vacío, Tajo de Almas · Lluvia de Meteoros, Aliento del Primer Dragón, Anillo Infernal ·
  Rugido Sónico, Eco de la Oscuridad, Púas de Sculk · Marea Abisal, Juicio de la Tormenta, Lanzas de Escarcha ·
  Paso del Vacío, Singularidad, Devorar (roba tus efectos buenos y se cura).

## Niveles y rareza de los artefactos
- Cada artefacto (también baratijas y reliquias) tiene **nivel 0–10**: gana experiencia al matar con él puesto (los jefes dan mucha más)
  o haciendo clic derecho sobre él con un frasco de experiencia en el cursor.
- **Poder** = +15 % por rareza y +10 % por nivel: sube la vida que da, la fuerza de las baratijas (daño, velocidad, alcance, robo de vida,
  espinas, rayos, fuego…) y, al llegar alto, el nivel del efecto de las reliquias.
- Los artefactos de cofres y botines ahora también salen con rareza al azar (de Común a Mítico).

## Cuevas raras (idea de Alex's Caves)
Tres biomas de cueva nuevos en el mundo normal (solo en zonas sin generar):
- **Imantadas** (zonas frías): magnetita y brutos imantados. Con sus esquirlas se hace el **guantelete imantado**: atrae objetos y monstruos; agachado, los empuja.
- **Tóxicas** (zonas secas): su roca envenena si vas sin botas; hay reptadores tóxicos. Con sus cristales se hace el **frasco tóxico**, que deja una nube venenosa.
- **Primitivas** (zonas cálidas): musgo, helechos, colmillos de sable y **raptores** que se doman con carne y se montan. La mena de ámbar a veces guarda un huevo de raptor (también se fabrica con 8 de ámbar y un huevo).

## Viñedos y bebidas (idea de Vinery y Brewery)
- **Vides**: hay vides silvestres tintas y blancas en bosques y llanuras. Planta una uva en un **enrejado** puesto sobre tierra: trepa a los enrejados
  de al lado y de arriba. Brota más en primavera, madura en verano y otoño y duerme en invierno. Clic derecho para vendimiar (2 uvas más en otoño).
- **Barril de crianza**: 4 frutos iguales y 1 de azúcar para cerrarlo; da 4 botellas. Joven al día 1, crianza al 3, reserva al 7 y gran reserva al 14.
  Envejece un 25 % más rápido si se cierra en otoño y otro 25 % en una bodega (sin ver el cielo). Dormir también cuenta.
- **Bebidas**: vino tinto (fuerza), vino blanco (velocidad), sidra de manzana (prisa), cerveza de trigo (resistencia), hidromiel (regeneración),
  licor de bayas (resistencia al fuego), vino luminoso de bayas luminosas (visión nocturna) y chicha de maíz (absorción).
  Cada añada alarga el efecto un 50 % y desde reserva sube a nivel II. Más de 3 seguidas marean.

## Barcos y aeronaves con carga (idea de Small Ships e Immersive Aircraft)
| Nave | Plazas | Huecos | Velocidad |
|---|---|---|---|
| Balandra | 4 | 54 | 10 bloques/s |
| Galeón | 8 | 90 | 8 bloques/s |
| Dirigible | 4 | 54 | 9 bloques/s |
| Girocóptero | 2 | 9 | 16 bloques/s |

- **Control**: W/S avanza y frena, A/D gira. Los barcos se ponen en el agua y con lluvia van un 20 % más rápido.
- **Aeronaves**: avanzando, suben o bajan hacia donde miras; sin acelerar se quedan quietas en el aire. Queman carbón, bloques de carbón o de algas secas, varas de blaze
  o lava de su bodega; sin combustible o sin piloto bajan despacio.
- **Bodega**: agachado + clic derecho, o la tecla de inventario a bordo. Al romper la nave cae la carga.
- **Animales**: llévalos atados con riendas y haz clic en la nave para subirlos; con una rienda en la mano, bajan.

## Sonidos
Todos propios, creados desde cero con un sintetizador (`tools/gen_sounds.py`), sin muestras de nadie:
- **21 familias de voces** para más de 100 criaturas (suelta, herida, muerte y rugido): dragón, leviatán, serpiente, gólem, liche, sculk, gusano, el Devorador… Cada una a su tono: las grandes suenan más graves y se oyen desde más lejos.
- **28 efectos**: un sonido por escuela de magia, alientos, ondas de choque, tajos, aparición y derrota de jefes, cuerno de guerra, misión cumplida, subida de nivel, mejoras, portales y piedras de viaje.
- **Ambiente de las 6 dimensiones**: un fondo continuo y sonidos lejanos sueltos (un dragón, susurros, campanas, ballenas, un búho…). Su volumen es el de «Ambiente/Entorno» del juego.
- Todos tienen subtítulo en español.
