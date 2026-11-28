# Temporal Acceleration — version de développement 0.12.0

Nom et identifiant **provisoires** : `Temporal Acceleration` / `temporal`.
Première cible : **Minecraft Java 26.1.2 uniquement**, NeoForge **26.1.2.126**.

## 0.12.0-dev — apparence validée et wrench

- Wrench : rotation à 90° du contrôleur/générateur, placement orienté vers le joueur, démontage accroupi + clic droit des blocs Temporal avec leur inventaire, y compris en main secondaire. Priorité conservée aux réglages/retrait des modules posés ; propriétaire et événements de casse respectés. RF/combustion non transportés. Voir `docs/WRENCH.md`.
- Tag de classement `c:tools/wrench` et instructions FR/EN. Pas de démontage arbitraire des blocs d’autres mods.
- Refonte validée intégrée : Tier 1–5 + Creative centrés, sans pieds et intérieur symétrique ; Links et cinq upgrades plats ; deux machines cubiques texturées ; bouclier au sablier et protecteur bas statique, orientable sur les six faces. Clocks et dessin de la wrench conservés. Source reproductible et contrôles visuels : `docs/ART.md`.
- Fuel Generator : nouvelle UI 248×216, combustible à gauche, réserve et jauge RF horizontale à droite, inventaire natif en bas. Production, durée des combustibles, réserve et transferts inchangés. Pas de valeurs fictives de la preview dans l’interface.

## État réel

- Cinq modules accélérateurs gratuits et continus, nommés **Tier 1 à Tier 5**, avec couleurs et icônes distinctes.
- Fixation sur une face d’un bloc existant : aucun emplacement supplémentaire, aucune modification de son inventaire ou de son Block Entity.
- Clé de réglage : clic droit pour l’interface ; accroupissement + clic droit retire immédiatement le module.
- Rayon/vitesse : sliders et saisie précise, enregistrement automatique ; bordure colorée et croix de fermeture.
- Configuration TOML native serveur et client ; moteur centralisé avec déduplication des cibles et budgets partagés.
- Accélération des block entities avec ticker serveur et des cultures dérivées de `CropBlock`.
- Vitesses des blocs en **pourcentages totaux** : 100 % = ×1, 150 % = ×1,5, 200 % = ×2.
- Les sources se cumulent par addition : 200 % + 400 % = 600 %, soit cinq ticks supplémentaires plus le tick normal.

L’objet **Clock Ticker** donne accès à une **réserve unique par personnage** et prépaie des effets de 30 secondes.
Plusieurs objets ne multiplient ni la réserve ni le gain ; un objet donné utilise le compte du destinataire.
L’infobulle affiche seulement le temps sauvegardé en secondes, minutes et heures.
Le multiplicateur est inscrit sur les **six faces de la cible**, jamais flottant au-dessus ni dans la barre d’action.
Une cible recouverte d’un autre bloc conserve ses indications latérales ; le texte reste fixe sur chaque face.
Le bouton **Afficher la zone** trace un cube de la couleur du tier, avec contour et six parois à environ **9 % d’opacité**,
visibles uniquement par son utilisateur, de l’intérieur comme de l’extérieur.
Cette version reste à vérifier en jeu. Les particules forment une aura discrète autour des porteurs de modules
réglés au-dessus de 100 % et des cibles actives du Clock Ticker : couleur du tier ou cyan pour le Clock Ticker.
`particles = false` dans la configuration client coupe les nouvelles émissions, indépendamment de `showZones`
et `showTargetSpeed` ; les particules déjà présentes disparaissent naturellement.
L’aura reste locale au bloc, quelle que soit la portée du module : distance 32 blocs, au plus 48 particules
par salve de 4 ticks client, avec rotation entre sources proches et respect du limiteur de particules vanilla.
Aucune émission lorsque la fonctionnalité est désactivée, le jeu en pause ou la simulation gelée.

Les premiers tests en jeu de 0.1.0-dev sont déclarés concluants par l’utilisateur, sans machines de mods tiers.
Les changements suivants restent à tester en jeu : [tests manuels](docs/TESTS_MANUELS.md).
Voir aussi [spécification](docs/SPEC.md) et [vérifications](docs/VERIFICATION.md).

## Direction visuelle

Les objets utilisent des **modèles 3D originaux** et des atlas **64×64** : fiole de verre cyan
avec petit cadran doré suspendu et **2 pixels de modèle de profondeur** pour le Clock Ticker,
à une échelle **réduite de 25 %** dans tous les contextes d’affichage, clé mécanique à mâchoires et poignée nervurée,
modules en forme de **sablier**. Les cinq tiers conservent leurs couleurs et leurs repères **centrés**.
Les modules font **un pixel de modèle de profondeur** ; sur une face de bloc entière, leur taille
est d’environ **4,5×4,5 pixels de bloc** (modules réduits de 25 %, y compris en inventaire), avec une réduction proportionnelle sur les faces étroites.
Les modules fixés aux blocs utilisent le même modèle que leur objet, sans nouvelle case occupée.

Les sources reproductibles sont dans `tools/generate_resources.py` ; `python tools/preview_resources.py`
génère `tools/art-preview.png`, une planche de prévisualisation logicielle **hors jeu**.
`python tools/test_resources.py` vérifie statiquement modèles, textures et recettes.

## Contrôleur temporel et sceaux de liaison (0.7.0-dev)

- **Contrôleur temporel** (`temporal:temporal_controller`) : machine avec interface et **9 slots de base**, extensibles à **18 puis 27**, un seul sceau par slot.
- **Sceau de liaison** (`temporal:target_link`) : clic droit sur une machine avec ticker serveur ou une culture `CropBlock` pour enregistrer une cible. Le sceau ne s'empile pas ; un nouveau clic droit remplace sa liaison.
- Les slots forment **jusqu’à trois rangées de 9**, débloquées par les upgrades. **Clic droit ou Maj + clic gauche sur un slot** pour régler sa vitesse indépendamment des autres cibles ; son contour cyan indique la sélection. Le clic gauche normal permet de prendre ou déposer un sceau, sans changer la sélection. Les gestes de sélection ne déplacent aucun objet. Configuration initiale **100 %**, saisie et slider avec sauvegarde automatique.
- Slider à gauche, saisie numérique à droite. Chaque slot indique son état uniquement par sa bordure : gris vide, vert prêt, orange hors zone, jaune déchargé/invalide, rouge bloqué, violet doublon. La sélection conserve un contour cyan séparé. Détails au survol du sceau ou du slot vide ; aucun symbole/message sous les slots. La couleur du champ est recalculée à la réception des données serveur, même si sa valeur ne change pas.
- Bouton compact d’affichage de zone en haut à droite ; contour et parois translucides partagent le rendu des modules.
- La vitesse choisie reste affichée pendant la synchronisation ; la confirmation serveur est identifiée par emplacement, liaison et numéro de requête, pour qu’une réponse ancienne n’annule pas un réglage plus récent.
- Plafond de base : configuration du **Tier 1**, soit **400 %** par défaut. Les Speed Boosters augmentent le tier ; le Creative Speed Booster donne le plafond créatif si celui-ci est autorisé côté serveur. Le contrôleur nécessite du RF depuis la version 0.11.0 (les modules fixés restent inchangés).
- Portée : **±16 blocs en X/Y/Z de base**, jusqu’à **±48** avec upgrades, coins inclus, soit un cube **33×33×33 à 97×97×97** centré sur le contrôleur, dans sa dimension uniquement.
- **Afficher/Masquer la zone** : contour cyan et parois transparentes visibles uniquement par le joueur concerné.
- Pour le sceau simple, un bloc cassé ou remplacé invalide définitivement l'ancien sceau, même si le même type de bloc est reposé. Il faut refaire la liaison. Les changements d'état ordinaires (four allumé, croissance de la culture) ne l'invalident pas.
- `/tick freeze` n'empêche plus de lier une cible ni de configurer sa vitesse ; les ticks supplémentaires restent suspendus jusqu'à `/tick unfreeze`.
- Décharger un chunk suspend l'effet ; le recharger le reprend si la cible et le contrôleur existent toujours. Aucun chargement forcé. Sceaux, identités et vitesses sont sauvegardés avec le monde.
- Une cible dupliquée dans les slots d'un même contrôleur ne compte qu'une fois. Plusieurs contrôleurs et modules peuvent se cumuler, sous les plafonds et budgets safety partagés.
- Blacklists, protections et activation serveur des machines/cultures s'appliquent aussi au contrôleur. Le moteur ne scanne que les positions liées, **pas le cube entier**.
- À la destruction du contrôleur, son inventaire est relâché. Une nouvelle insertion de sceau remet la vitesse du slot à **100 %**.

Les visuels et interactions de cette nouvelle machine restent à valider en jeu ; les tests automatisés ne remplacent pas cette validation. Voir [les tests du contrôleur](docs/CONTROLLER_TESTS.md).

## Advanced Target Link (0.8.0-dev)

- `temporal:advanced_target_link` : **Advanced Target Link**, nouveau sceau non empilable, accepté dans les mêmes slots de liaison. Recette : un Target Link entouré de quatre lingots d’or en croix.
- Clic droit sur un bloc pour définir **A**, puis un autre clic pour définir **B**. Sélection rectangulaire alignée sur X/Y/Z, **18 blocs au total maximum, A et B inclus** : `18×1×1` et `3×3×2` possibles, `3×3×3` interdit. Les coins peuvent être n’importe quels blocs, pas obligatoirement des machines.
- Après A, l’objet tenu affiche la sélection vers le bloc visé : six parois blanches transparentes, contour de **5 px** et cadre 3D sur les **12 arêtes**, de section **1/16 de bloc**. Les autres zones restent inchangées. Plus de 18 cellules : rouge ; le clic B est refusé mais A est conservé pour corriger B. Après validation, le prochain clic recommence une sélection.
- L’accélération s’applique seulement aux machines/cultures compatibles à l’intérieur, jamais aux blocs voisins. Portée du contrôleur (16 à 48 blocs selon ses upgrades), dimension, chargement, blacklist, protections, plafond du tier débloqué et budgets existants conservés. Tous les coins doivent tenir dans la portée ; aucun chunk forcé, aucune énumération d’une zone trop grande.
- Une zone est une sélection de coordonnées persistante : contrairement au sceau simple, elle continue de cibler les blocs compatibles qui y sont remplacés ou replantés. Une cellule protégée/incompatible n’empêche pas les autres cellules de fonctionner. Si un chunk de la zone n’est plus chargé, l’effet de ce sceau est suspendu.
- **Ctrl + clic droit sur un slot** affiche/masque sa cible (bloc simple ou zone), indépendamment de la sélection d’édition. Aperçu blanc privé, persistant après fermeture de l’interface, sans effet sur l’accélération. Un second Ctrl-clic droit le masque. L’affichage respecte `showZones`, est nettoyé au changement de monde et actualisé si le sceau est retiré/changé dans l’interface.

## Upgrades du contrôleur (0.10.0-dev)

- Panneau **2×2 accolé en haut à droite**, replié à l’ouverture ; petit bouton **U** pour afficher/masquer. Masquer le panneau ne désactive aucun upgrade et ne change ni leurs piles ni les slots de liaison. Les plafonds se comptent sur l’ensemble des quatre emplacements.
- **Expansion Matrix** (`temporal:expansion_matrix`) : **maximum 2**, empilables ; chaque item ajoute **9 slots** (9 → 18 → 27). Retrait bloqué s’il verrouillerait une rangée contenant un sceau. Maj-clic retire seulement les items excédentaires d’une pile ; sceaux et vitesses sont conservés à la sauvegarde.
- **Range Extender** (`temporal:range_extender`) : **maximum 4**, empilables ; **+8 blocs de rayon** par item (16 → 24 → 32 → 40 → 48) sur X/Y/Z. Affichage de zone actualisé aussi après fermeture de l’interface. Retirer un upgrade met les cibles hors portée en pause, sans effacer leurs liaisons.
- **Speed Booster** (`temporal:speed_booster`) : **maximum 4** au total ; un item débloque un tier supplémentaire. Sans upgrade : **Tier 1, 400 %** ; avec 1/2/3/4 : **Tier 2/3/4/5, 1 800 / 4 200 / 10 240 / 32 000 %** par défaut. Les valeurs suivent la configuration serveur des modules. Plafond commun à tous les sceaux, simples ou zonés. Retrait autorisé : les vitesses effectives baissent immédiatement, sans perdre les liaisons.
- **Creative Speed Booster** (`temporal:creative_speed_booster`) : **maximum 1**, **sans recette** ; remplace le plafond par celui du module créatif. Respecte `creative.modulesEnabled` : désactivé, le contrôleur retombe sur le tier donné par ses boosters normaux. Les budgets et le plafond cumulé par bloc restent actifs.
- Ctrl + molette parcourt les slots débloqués. Les slots verrouillés refusent les sceaux. D’éventuels sceaux anciens/anormaux dans ces slots restent récupérables, mais inactifs.
- Recettes : or en haut, fer en bas, redstone à gauche et à droite ; coffre au centre pour Expansion Matrix, perle d’Ender pour Range Extender, module Tier 1 pour Speed Booster. Disponibles dans l’onglet créatif fonctionnel.
- Migration : les neuf slots existants et leurs réglages sont conservés ; le rayon passe à 16, certaines anciennes cibles nécessitent donc des Range Extenders. Aucun chargement forcé ni relèvement des budgets safety. En 0.10.0, les anciens contrôleurs sans booster sont désormais plafonnés au Tier 1 ; ajouter quatre Speed Boosters pour retrouver le plafond du Tier 5.

## Alimentation RF et générateur (0.11.0-dev)

- Contrôleur : **10 M RF** de réserve, **1 M RF/t** d'entrée maximum sur toutes les faces réunies. Jauge et détail consommation/état au survol.
- **10 000 RF/t** de base ; +25 % par Expansion Matrix, +15 % par Range Extender, ×2 par Speed Booster. Le créatif remplace ce dernier multiplicateur par ×32. Tout équipé : **336 000 RF/t**, ou **672 000 RF/t** avec créatif.
- **Module d’efficacité** (`temporal:efficiency_upgrade`, 0.11.1) : **maximum 5 au total** dans le panneau d’upgrades existant, −5 % par item sur le coût final, soit **−25 %** avec cinq (réduction additive). Base : **7 500 RF/t**, tout équipé normal : **252 000 RF/t**, créatif : **504 000 RF/t**. Modèle de carte bleu acier, symbole batterie « − » ; recette des upgrades avec quartz au centre. Arrondi supérieur au RF entier, sauvegarde et plafond partagé entre slots.
- Débit seulement avec une cible admissible au-dessus de 100 %, un paiement par tick simulé. En panne de RF : accélération suspendue, sceaux/réglages conservés.
- **Générateur à combustible** (`temporal:fuel_generator`) : **80 RF/t**, réserve **100 000 RF**, sortie automatique sur les six faces. Durées de combustion vanilla (charbon : 1 600 ticks, 128 000 RF), seau de lave restitué. Pause sans gaspillage lorsque plein ; aucune génération supplémentaire via accélération temporelle.
- Recette du générateur : `III / IFI / IRI` (I = fer, F = four, R = redstone). Combustible, combustion et jauge dans son interface.
- Échanges via l'API moderne NeoForge Energy, libellés RF. Réglages d'équilibrage serveur : [guide RF](docs/ENERGY.md). Validation du rendu et des réseaux tiers encore à faire en jeu.

## Compilation

- Java **25**, 64 bits ; Gradle **9.2.1** fourni par le wrapper.
- ModDevGradle **2.0.148**, NeoForge **26.1.2.126**.
- Windows : `gradlew.bat build` ; Linux/macOS : `./gradlew build`.
- Tests : `gradlew.bat test` ; rapport : `build/reports/tests/test/index.html`.
- Client de développement : `gradlew.bat runClient`.
- Serveur de développement : `gradlew.bat runServer` (consentement à l’EULA Minecraft requis).
- JAR : **`build/libs/temporal-0.12.0-dev.jar`**.

Le résolveur Foojay peut télécharger Java 25 sans modifier le JDK global. La première compilation nécessite
un accès réseau pour les dépendances, Gradle et éventuellement la toolchain. Aucune acceptation automatique de l’EULA.

## Configuration serveur

NeoForge génère `temporal-server.toml` (type SERVER, également utilisé en solo) et
`temporal-client.toml` (préférences locales). Les noms ne sont pas ceux du fichier embarqué
`META-INF/neoforge.mods.toml`. Arrêter complètement le monde/serveur avant de modifier sa configuration.

| Section | Réglage | Défaut / limites |
| --- | --- | --- |
| `targets` | `machines`, `crops` | activés |
| `targets` | `blacklist` | identifiants, tags `#namespace:tag`, mods `namespace:*` ; dirt et grass block par défaut |
| `blocks.tier1` | `horizontalRadius` / `verticalRadius` / `speedPercent` | 1 / 1 / 400 % ; orange |
| `blocks.tier2` | `horizontalRadius` / `verticalRadius` / `speedPercent` | 2 / 2 / 1 800 % ; bleu |
| `blocks.tier3` | `horizontalRadius` / `verticalRadius` / `speedPercent` | 3 / 3 / 4 200 % ; vert |
| `blocks.tier4` | `horizontalRadius` / `verticalRadius` / `speedPercent` | 5 / 5 / 10 240 % ; violet |
| `blocks.tier5` | `horizontalRadius` / `verticalRadius` / `speedPercent` | 8 / 8 / 32 000 % ; or |
| tous les tiers | rayons indépendants | **0** à **16** ; X/Z horizontal, Y vertical |
| tous les tiers | vitesse | **100** à **128 000 %**, plafond absolu codé en dur ; sélection bornée au tier |
| `safety` | `maxCombinedSpeedPercent` | **128 000 %** ; configurable de 100 à 128 000 % |
| `safety` | `maxExtraTicksPerLevel` | **20 480** ; de 0 à 65 536 |
| `safety` | `maxScannedPositionsPerLevel` | **131 072** ; de 0 à 262 144 |
| `reservoir` | `capacityTicks` | **51 840 000** (30 jours) ; de 1 à **2 147 483 647** |
| `reservoir` | `initialBalanceTicks` | **0** ; crédit de départ unique, de 0 à 2 147 483 647 ticks, borné à la capacité |
| `reservoir` | `accumulationPerSecond` | 20 ticks stockés par 20 ticks de jeu éligibles |
| `reservoir` | `effectDurationSeconds` | **30 secondes** ; de 1 à 3 600 |
| `reservoir` | `minMultiplier` / `maxMultiplier` | ×2 / **×256** ; puissances de deux de 2 à **1 024** uniquement |

Les **configurations existantes ne sont pas écrasées**. Pour adopter les nouveaux plafonds de 0.3.1, modifier
les cinq sections `[blocks.tierN]` et les trois valeurs `[safety]` selon le tableau, monde/serveur arrêté.
Les modules déjà posés conservent leurs réglages, bornés aux plafonds serveur ; les nouveaux démarrent à **100 %**
(ou au plafond serveur s’il est inférieur), avec la portée maximale de leur tier.

### Blacklist des blocs

```toml
[targets]
blacklist = ["minecraft:dirt", "minecraft:grass_block", "#minecraft:logs", "examplemod:*"]
```

- `namespace:bloc` : exclut un bloc précis.
- `#namespace:tag` : exclut tous les membres d’un **tag de blocs**, y compris les tags de datapacks.
- `namespace:*` : exclut tous les blocs enregistrés dans ce namespace (généralement un mod entier).

Les règles se cumulent par **OU** et s’appliquent aux modules, au contrôleur et au Clock Ticker.
Les tags absents et mods non installés ne correspondent à aucun bloc. Les tags restent actualisés après
rechargement des datapacks. Aucun joker partiel (`mod:ore*`) n’est accepté. Une liste vide désactive les exclusions.
Les exemples de tag et de mod ci-dessus ne sont pas ajoutés par défaut : seuls dirt et grass block le sont.

**Ancienne configuration :** renommer `targets.excludedBlocks` en `targets.blacklist` en conservant sa liste.
Il n’y a pas de migration automatique de l’ancienne clé. Les anciennes entrées `mod:id` restent valables.

### Interface des modules

L’éditeur utilise un thème technique sombre, avec accents aux couleurs du tier : cadre à coins marqués,
curseurs fins, champs numériques et boutons plats personnalisés. Survol et focus clavier sont visibles ;
une valeur invalide est signalée en rouge. Le bouton de zone indique son état actif, avec effet immédiat.
Enregistrement automatique, saisie précise, sélection/copier-coller, navigation clavier et fermeture
par croix, Échap ou touche d’inventaire configurée (E par défaut) sont conservés.
La saisie et la navigation des widgets gardent la priorité si elles consomment cette touche.

### Protection contre l’accélération

Visuels : petit bouclier en laiton avec cadran barré centré ; protecteur sous forme de socle
avec deux exemplaires du même bouclier en orbite. Rotation client interpolée à chaque image,
un tour en 8 secondes à 20 TPS, sans ticker serveur supplémentaire. Le socle est la partie cliquable
et solide ; les boucliers sont visuels. En inventaire, ils sont présentés dans une pose fixe.

- **Module anti-accélération** (`temporal:protection_module`) : fixé sur une face, protège uniquement
  le bloc porteur. Retrait par **accroupissement + clic droit à la wrench**, par le propriétaire.
  Il occupe le même emplacement d’attache qu’un accélérateur : un seul module par bloc.
- **Protecteur temporel** (`temporal:temporal_protector`) : vrai bloc avec Block Entity, rayon horizontal
  X/Z et vertical Y **1 à 16**, soit **3×3×3 par défaut** et **33×33×33 maximum**
  (même limite technique que les modules). La wrench ouvre les réglages
  avec sliders, saisie précise, enregistrement automatique et aperçu de zone immédiat.
  Pioche en pierre minimum pour le récupérer ; **accroupissement + clic droit à la wrench** le récupère
  instantanément avec ses permissions de propriétaire. Les réglages repartent au défaut après une nouvelle pose.
- Les protections bloquent **toutes les accélérations de Temporal**, y compris les variantes créatives,
  mais jamais les ticks normaux ni les autres mods. Une Clock Ticker déjà active est annulée avec
  remboursement du temps inutilisé. Les protections restent actives si les accélérateurs sont désactivés.
- Seuls les porteurs encore présents dans des chunks chargés contribuent ; aucun chargement forcé.
  Plafond commun : **256 modules et protecteurs par dimension**. Les réglages et propriétaires sont
  sauvegardés dans les données persistantes de la dimension.
- Recettes provisoires : module = quatre lingots de fer + redstone ; bloc = module + huit lingots de fer.

### Objets créatifs (sans recette)

- **Clock Ticker créative** (`temporal:creative_clock_ticker`) : mêmes cibles, durées et vitesses que la clock
  normale, mais aucun coût ni besoin de temps stocké. Le temps gratuit ne peut jamais être remboursé.
- **Module temporel créatif** (`temporal:creative_accelerator`) : rayons horizontal et vertical **0–16** chacun, vitesse
  **100–128000 %**, réglages initiaux **0 / 0 / 100 %**. Les protections serveur restent prioritaires.
- Disponibles dans l’onglet créatif, sans recette. Leur utilisation ne requiert pas le mode créatif si un
  administrateur donne l’objet ; leur obtention normale ne passe pas par le craft.
- Configuration serveur : `[creative] clockEnabled = true` et `modulesEnabled = true` indépendants.
  Les interrupteurs globaux `[clock] enabled` et `[blocks] enabled` ont priorité.
  Désactiver une variante bloque aussi ses effets actifs ; les modules restent récupérables à la clé.
- Les objets désactivés par la configuration serveur affichent **Désactivé** en rouge atténué dans l’infobulle.

### Activation des fonctionnalités

Les options serveur suivantes sont toutes à `true` par défaut :

```toml
[blocks]
enabled = true

[clock]
enabled = true
```

Désactiver `blocks.enabled` bloque la pose, la configuration et l’accélération de tous les modules,
mais conserve les modules posés et leur retrait à la clé accroupi. Il n’y a pas de désactivation par tier.
Désactiver `clock.enabled` bloque l’utilisation du Clock Ticker, le gain de temps et le crédit initial ;
les effets actifs sont annulés avec remboursement du temps inutilisé. Les soldes sont conservés.
Les objets et recettes restent disponibles ; ces options désactivent leur fonctionnement, pas leur enregistrement.

### Modules, clé et migration

Les réglages de tier sont les **plafonds serveur**. La vitesse à la pose est **100 % pour tous les tiers**
(minimum effectif du plafond : 100 %) ; la portée initiale est **0 pour tous les tiers** (bloc porteur uniquement). La clé permet de sélectionner
deux rayons indépendants de 0 à leur plafond du tier : **Horizontal (X/Z)** et **Vertical (Y)**,
ainsi qu’une vitesse entière de **100 %** au plafond du tier, sans dépense de réserve.
Les sliders de vitesse avancent par **100 points de pourcentage** ; les rayons gardent un pas de 1 bloc.
La saisie manuelle reste précise (par exemple 150 %). Si le plafond n’est pas multiple de 100, le dernier cran du slider est le multiple inférieur ; le plafond exact reste saisissable au clavier.
Les sliders et champs numériques sont synchronisés ; les valeurs valides sont enregistrées automatiquement
après un court délai de saisie (4 ticks client). Une saisie vide/hors limite n’est jamais envoyée.
Fermer par la croix/Échap enregistre immédiatement la dernière valeur valide en attente.
Le bouton Afficher/Masquer la zone agit immédiatement et transmet les réglages valides en attente.
Il n’y a plus de bouton Appliquer ni Retirer dans l’interface.
Rayons 0 / 0 = le bloc porteur uniquement ; la zone mesure `(2H+1) × (2V+1) × (2H+1)`.
Exemples : H=2 / V=0 donne **5×1×5**, H=0 / V=3 donne **1×7×1**.
Le centre reste le bloc porteur. Les modules sauvegardés avec l’ancien rayon reprennent automatiquement
cette valeur pour H et V (bornées aux plafonds). **Configuration serveur :** avant mise à jour,
remplacer chaque ancienne clé `blocks.tierN.radius` par `horizontalRadius` et `verticalRadius`
avec sa valeur personnalisée ; sinon les nouveaux plafonds prennent les valeurs par défaut du tier.
Client et serveur doivent utiliser cette même version (protocole modules 5).
Un module par bloc, 256 par dimension ; seul son propriétaire peut le régler ou le retirer.
La clé s’utilise sur le bloc porteur, quelle que soit la face visée. **Accroupissement + clic droit** retire le module
sans ouvrir l’interface. Le module est rendu à l’inventaire, ou tombe au sol si plein.
Casser le porteur rend également le module ; sa suppression/remplacement invalide l’attache.
Les déplacements par piston d’un porteur équipé sont bloqués. Aucun chunk n’est chargé par le système.
Les attaches et leurs réglages sont sauvegardés par dimension ; les zones affichées restent locales et temporaires
à la session de monde client. `showZones = false` désactive leur rendu.

Objets : `temporal:tier_1_accelerator` à `temporal:tier_5_accelerator`, `temporal:wrench`.
Recettes des modules : `MRM / RCR / MRM` ; M = cuivre, fer, or, diamant, netherite, respectivement.
**Tier 1 inchangé** : R = redstone, C = horloge.
**Tier 2 à Tier 5** : les **quatre R sont quatre modules du tier précédent**, C = une redstone. Clé : `I I /  C  /  I `, I = fer, C = cuivre.
Les couleurs s’accompagnent de l’indication T1…T5 pour ne pas dépendre uniquement de la couleur.

**Rupture volontaire avec les accélérateurs 0.2.x** : anciens blocs, Block Entity, objets, recettes, ressources et
alias supprimés. Les anciennes installations/piles ne sont pas migrées ; utiliser de préférence un nouveau monde de test.
La configuration utilise exclusivement `[blocks.tier1]` à `[blocks.tier5]` ; les anciens réglages de tiers ne sont plus lus.
La réserve personnelle et le crédit de départ restent inchangés.

Limite connue : une suppression **sans drops**, suivie d’un remplacement par le **même type de bloc dans le même tick**,
peut conserver l’attache, car la validation de secours compare le type au prochain passage du moteur.
Les changements ordinaires de propriétés (four allumé, âge d’une culture) conservent volontairement le module.

### Accélération et protections

Le plafond `maxCombinedSpeedPercent` s’applique au cumul **et à un bloc seul**. Un module à **100 %**
n’ajoute aucun tick et ne contribue pas au cumul. Les anciennes vitesses et les plafonds de configuration inférieurs à 100 % sont ramenés à 100 %, sans ajouter de ticks. La sentinelle interne des protections reste à 0.
Un plafond de 100 % supprime tous les ticks supplémentaires.
À 150 %, une machine reçoit un tick supplémentaire tous les deux ticks de jeu : les pourcentages ne sont
pas arrondis à des multiplicateurs entiers. Les cultures utilisent la même vitesse moyenne.

Un rayon de **16** couvre **33 × 33 × 33 = 35 937 positions**. Le nouveau budget de scan par défaut permet
un parcours complet d’une telle zone ; plusieurs grandes zones peuvent encore dépasser le budget.
Les budgets bornent, par dimension et par tick de jeu, les **positions examinées** et les **ticks supplémentaires exécutés**.
Ils ne consomment pas de temps stocké et ne garantissent pas un TPS minimal : un tick de machine tierce peut être coûteux.
Un curseur répartit les scans et l’ordre des cibles tourne. Sous saturation, certaines contributions manquent et
l’accélération effective baisse. Mettre l’un des budgets à zéro désactive le travail correspondant.

Le bloc porteur d’un module reste une cible normale, y compris au rayon zéro. Le moteur agit uniquement côté serveur, dans des chunks déjà chargés
et simulés, sans accélérer les entités ou les scheduled ticks. Retrait/remplacement d’une cible : arrêt des appels.
Les changements de propriétés d’un même bloc, notamment l’âge des cultures, ne sont pas des remplacements.

L’espérance des random ticks ajoutés est `(speedPercent - 100) / 100 × random_tick_speed / 4096`.
Le tirage reproduit la fréquence moyenne, pas la distribution binomiale exacte de Minecraft.
`random_tick_speed = 0` est respecté ; les plantes hors `CropBlock` ne sont pas encore prises en charge.

### Clock Ticker

Le compte de ticks est non négatif dans un **entier signé 32 bits** ; `capacityTicks` est déjà un réglage entier 32 bits.
Le mois par défaut signifie **30 jours à 20 TPS**, pas un mois calendaire. L’utilisateur peut augmenter la capacité
jusqu’à `Integer.MAX_VALUE` (**2 147 483 647 ticks**, environ 1 243 jours à 20 TPS). Aucun `long` pour la capacité.
La valeur par défaut n’est donc pas une limite absolue d’un mois.

Paliers par cible : ×2, ×4, ×8, ×16, ×32, ×64, ×128, ×256, ×512, ×1024.
Le plafond configuré est ×256 par défaut ; ×1024 est la limite codée en dur.
Si le minimum dépasse le maximum configuré, le maximum effectif est le minimum.
Le coût est prépayé : **durée × multiplicateur total**, et non le nombre d’appels supplémentaires.
Par défaut, ×2 coûte 60 secondes stockées pour 30 secondes d’effet ; ×8 coûte 240 secondes stockées.
Un changement de vitesse remet la durée à 30 secondes (ou la valeur configurée) en créditant la partie non consommée :
`nouveau débit = nouvelle durée × nouveau multiplicateur − ancienne durée restante × ancien multiplicateur`.
Exemple : passer de ×2 à ×4 après 10 secondes coûte **120 − 20 × 2 = 80 secondes supplémentaires**.
Une différence négative rembourse le compte, dans la limite de capacité ; une réserve insuffisante laisse
l’ancien effet et le solde inchangés. Au plafond, un clic ne change rien et ne facture rien.

`clock.initialBalanceTicks` définit un **solde de départ accordé une seule fois par personnage**,
**0 par défaut**, librement dépensable jusqu’à zéro. Par exemple `initialBalanceTicks = 1200` offre **1 minute**
stockée au premier accès au monde avec cette version, assez pour un effet ×2 de 30 secondes.
Le crédit est donné au premier login, même sans objet ; l’objet permet ensuite de consulter/utiliser ce compte.
Un marqueur sauvegardé avec le personnage empêche tout nouveau crédit après reconnexion, mort, changement
de dimension, fabrication/réception d’un objet ou modification ultérieure du réglage, même si le défaut initial était 0.
Le solde de départ est borné à la capacité. Pour un ancien compte sans marqueur, le premier login avec cette
version complète seulement le solde jusqu’au montant configuré, sans addition ni réduction d’un solde supérieur.
Les anciens comptes déjà marqués ne sont jamais rechargés.

Nom affiché : **Clock Ticker** en français et en anglais ; nouvel identifiant **`temporal:clock_ticker`**.
L’ancien identifiant `temporal:time_reservoir` est un alias de migration vers le nouvel objet ; la section
`[clock]` remplace l’ancienne section `[reservoir]`. Pour une configuration existante, renommer cette
section en `[clock]` avant de lancer cette version afin de conserver ses valeurs personnalisées.
La réserve sauvegardée du personnage reste inchangée.
Obtention : `/give @s temporal:clock_ticker`, onglet des blocs fonctionnels, ou recette provisoire
`GAG / ACA / GAG` : G = lingot d’or, A = éclat d’améthyste, C = horloge.
L’objet n’est pas empilable. Son infobulle affiche uniquement le temps sauvegardé, par exemple `1 h 2 min 3 s`.

Choix **provisoires** pour les questions encore ouvertes :
- Accumulation **une seule fois par personnage**, uniquement s’il possède au moins un réservoir dans les
  36 emplacements d’inventaire/barre rapide ou en main secondaire. Joueur vivant, connecté et non spectateur,
  par lots toutes les 20 ticks de jeu éligibles consécutifs ; pas dans un coffre, au sol, hors ligne ou pendant un gel.
  Le nombre d’objets n’a aucun effet sur le gain. Sans objet porté, le compte reste sauvegardé, sans augmenter.
  Le gain fonctionne **dans toutes les dimensions**, y compris Nether, End et dimensions de mods.
- **S’accroupir + clic droit** sur une cible : démarrer au minimum configuré, puis doubler **cette cible seulement**.
  L’action Minecraft configurable est respectée, **pas Maj en dur**. Le four ne doit pas ouvrir son interface
  pendant ce geste. Un clic droit sans accroupissement n’active ni ne modifie l’effet. **Aucune commande d’arrêt**.
- Un personnage paie toutes ses cibles depuis le même compte, avec n’importe lequel de ses réservoirs.
  Un autre personnage ne peut pas remplacer un effet actif. Le multiplicateur apparaît uniquement sur ses faces ;
  les éventuelles erreurs sont envoyées dans le chat, pas dans la barre d’action.
- L’effet expire automatiquement à la fin de sa durée en ticks simulés : lag = durée réelle plus longue,
  gel de simulation = durée suspendue. Un solde tombé à zéro n’annule pas un effet déjà payé.
  Déconnexion, mort, changement de dimension ou retrait du dernier objet porté : fin anticipée avec remboursement
  de la partie non consommée, plafonné à la capacité. La présence d’un objet est vérifiée aux passages du moteur :
  un retrait puis retour entièrement entre deux contrôles n’est pas détecté.
- La **réserve** est sauvegardée avec le personnage via l’attachment NeoForge `temporal:time_account`,
  conservée à la mort et synchronisée uniquement vers son propre client, au plus une fois par tick de dimension.
  Aucun solde n’est porté par l’objet. Les **effets et paliers des cibles** ne sont pas sauvegardés.
  Déchargement ou remplacement d’une cible : remboursement du temps restant et réactivation requise.
  Un arrêt normal rembourse via les déconnexions ; un crash peut perdre le reste d’un effet prépayé non sauvegardé.
- Blocs + réservoir : vitesse totale **la plus forte**, pas addition. Le prix prépayé reste lié à la durée et à la
  vitesse choisies, même si un bloc gratuit fournit déjà la même accélération. Le plafond des blocs ne bride pas
  le plafond ×1024 de l’objet.
- Les budgets d’exécution et de scan, exclusions et types de cible restent partagés. Maximum technique de
  256 cibles actives par dimension ; les positions des cibles de l’objet sont décomptées du budget de scan en premier.
  Une réserve insuffisante refuse une activation ou un changement de vitesse, sans dette ni solde négatif.
  Le nettoyage des effets est indépendant des budgets : au plus 256 vérifications de validité par dimension
  avant chaque tick simulé, en plus des scans de zones ; les événements de déconnexion/changement de dimension,
  remplacement du joueur et déchargement de chunk révoquent immédiatement les effets concernés.
- La durée prépayée s’écoule même pour une machine inactive, une culture mûre ou sous saturation des budgets.
  Le coût ne garantit ni des objets produits ni des changements d’âge. L’identité d’une machine remplacée est
  contrôlée ; une culture replantée à l’identique entre deux passages n’est pas distinguable de l’ancienne.

Sauvegarder ses mondes avant les essais.

## Migration depuis 0.2.1-dev

La réserve par personnage est conservée. Le coût à l’appel est remplacé par un paiement anticipé durée × vitesse.
Les effets précédents n’étant pas sauvegardés, aucune migration des cibles n’est nécessaire.
Retirer l’ancien JAR avant d’installer le nouveau. La nouvelle durée vaut 30 secondes par défaut.

## Migration depuis 0.2.0-dev

Sauvegarder le monde et retirer l’ancien JAR. Le stockage par objet est remplacé par un compte par personnage.
**Les anciennes réserves d’objets ne sont pas importées** : seul le réglage `initialBalanceTicks` fournit le crédit
de départ (0 par défaut), jamais les soldes des anciens objets. Les exemplaires ne sont pas additionnés. Les anciennes clés
`temporal_stored_ticks` / `temporal_capacity_ticks` éventuellement présentes dans `minecraft:custom_data` sont ignorées,
y compris sur les objets donnés par commande. Les objets, identifiants et recettes restent utilisables.

## Migration depuis 0.1.0/0.1.1-dev

Sauvegarder le monde et sa configuration, fermer le jeu/serveur et **retirer l’ancien JAR** avant de copier le nouveau.
Ne pas charger plusieurs versions du mod à la fois. Les identifiants des blocs ne changent pas.

- Chaque ancienne clé `blocks.<tier>.multiplier` devient **`speedPercent`** : multiplier la valeur par 100
  (exemple : `multiplier = 8` devient `speedPercent = 800`). Les anciennes clés ne sont plus lues.
- `safety.maxCombinedMultiplier` devient **`maxCombinedSpeedPercent`** : multiplier l’ancienne valeur par 100
  et la borner à 64 000. Sans migration manuelle, la nouvelle clé est créée avec le défaut **32 000**.
- `overlapPolicy` et `reservoir.costPerExtraTick` sont supprimés : addition pour les blocs ; le prix actuel du réservoir est durée × vitesse.
- Les réglages valides déjà présents **ne sont pas remplacés par les nouveaux défauts**. Pour adopter les nouveaux défauts,
  régler explicitement `clock.capacityTicks = 51840000` et `safety.maxScannedPositionsPerLevel = 65536`
  dans leurs sections TOML respectives. Les anciens rayons à 0 sont hors bornes et seront corrigés par NeoForge.
- `minMultiplier` / `maxMultiplier` de l’objet restent des facteurs entiers, pas des pourcentages ;
  les valeurs qui ne sont pas des puissances de deux seront corrigées par NeoForge.

Régénération des ressources : `python tools/generate_resources.py`. Elles sont versionnées ; Python n’est pas nécessaire pour compiler.

## Origine et références

- [MDK NeoForge 26.1.2 ModDevGradle](https://github.com/NeoForgeMDKs/MDK-26.1.2-ModDevGradle) (`TEMPLATE_LICENSE.txt` conservé).
- [Configuration NeoForge](https://docs.neoforged.net/docs/misc/config/) ; [démarrage](https://docs.neoforged.net/docs/gettingstarted/).

Métadonnées « All Rights Reserved » provisoires, sans attribuer une licence de redistribution au nom du propriétaire du projet.
