# Vérifications — accélérateurs temporels

## 0.12.0-dev — visuels validés, UI et wrench intégrés

- Dernière approbation des modules : proposition 30 (intérieur symétrique pixel par pixel, boîtier centré, sans pieds). Intégration des 14 sprites approuvés, des deux machines cubiques et du protecteur statique 25 / module au sablier 13. Source figée `tools/art/approved-0.12.json`, export `tools/approved_art.py` appelé par le générateur habituel. Pas de dépendance Python externe ni de brouillon scratch nécessaire à la régénération.
- Le protecteur utilise le loader OBJ natif de NeoForge pour garder les pans réellement inclinés de la base. `.obj`, `.mtl` et PNG présents dans le JAR ; faces avec normales et UV explicites, n-gones triangulés, sans émission de lumière. Six orientations, placement vers la face cliquée, forme de sélection/collision de 1,3 pixel ; état ancien par défaut `up`. Le chemin d’orbite est supprimé de `ModuleRenderer` (vérifié aussi dans la classe compilée).
- Nouvelle UI du générateur **248×216** : combustible natif `(40,58)`, inventaire `(44+18c,132+18r)`, hotbar Y=191 ; jauge RF horizontale, combustion et état localisés FR/EN. Valeurs synchronisées réelles, ratios bornés et durée nulle protégée. Pas de titres de cartes ni d’objets de décoration fictifs de l’aperçu.
- Fonctions de wrench validées précédemment incluses. Clocks et dessin de wrench comparés au JAR 0.11.0 disponible : **textures et modèles inchangés octet pour octet** pour `clock_ticker`, `creative_clock_ticker`, `wrench`.
- **149 tests Java**, **31 GameTests obligatoires**, **20 tests de ressources**, sans échec. `test runGameTestServer build` réussi en **44 s**. Logs : `build/art-check.log`, `build/art-resources.log`. `git diff --check` code 0 avant la mise à jour documentaire.
- Nouveaux contrôles : PNG exportés comparés à chaque pixel approuvé, six modules centrés/sans pieds/intérieur symétrique, OBJ borné et fichier matériel présent, six blockstates du protecteur, placement/propriétaire/épaisseur dans les six directions, 37 slots natifs et Maj-clic aller-retour du combustible, synchronisation RF >65 535. Les tests RF utilisent désormais la structure réservée 8×5×8 au lieu de `minecraft:empty` (1×1×1).
- Premier contrôle artistique : deux anciens tests supposaient des géométries différentes par tier et des marques en fin de liste ; adaptés au dessin plat approuvé. Les tiers 4/5 peuvent légitimement partager les mêmes découpes de spans avec des couleurs inversées. Vérification des cinq textures distinctes et du nombre exact de repères colorés conservée ; aucune modification des pixels approuvés pour satisfaire les tests.
- JAR : `build/libs/temporal-0.12.0-dev.jar`, **461 477 octets**, version interne `0.12.0-dev`, sans classes/structures de GameTest. SHA-256 : `dbb4ce72758379b0ecb014eedfaf39e96e1e40745c85f372c8f52a3d51628db9`.
- **Validation client restante** : rendu/éclairage OBJ réel, interface avec la police Minecraft et plusieurs GUI scales, gestes et mods tiers. Aucun lancement client ni capture en jeu réalisé ; les tests serveur et de ressources ne le remplacent pas. Procédure : `docs/ART.md`, `docs/WRENCH.md`.

## Wrench — travail non publié, après 0.11.1

- Rotation horizontale à 90° du contrôleur et du générateur, placement face au joueur, variantes de blockstate et miroir. Mise à jour du même bloc : inventaire, RF, combustion et identité des liaisons conservés.
- Démontage accroupi + clic droit des trois blocs Temporal, y compris en main secondaire. Chemin de retrait joueur avec `CommonHooks.fireBlockBreak`, vérification que le bloc/BE n’a pas changé pendant l’événement, puis un unique retrait/loot natif. Inventaires restitués par `preRemoveSideEffects`, sans seconde copie ; RF/combustion non transportés. Priorité des modules posés et de leur propriétaire conservée. Retrait du Protecteur par paquet également protégé contre une casse annulée.
- `c:tools/wrench`, outil correct pour les blocs Temporal, infobulles FR/EN et état de disponibilité indépendant du switch des modules. Guide : `docs/WRENCH.md`.
- **149 tests Java**, **19 tests de ressources**, **29 GameTests obligatoires réussis trois fois de suite** (15 s / 14 s / 13 s), `git diff --check` code 0. Logs : `build/wrench-check.log`, `build/wrench-repeat-2.log`, `build/wrench-repeat-3.log`, `build/wrench-resources.log`.
- Nouveau groupe `WrenchGameTests` : état et identité après rotation, inventaire complet de 31 slots et lignes occupées, inventaire joueur plein, main secondaire/seau, répétition sans duplication, refus des blocs étrangers, priorité/propriété des modules, retrait unique du protecteur, annulation de casse y compris retrait réseau, portée/build/spectateur/créatif.
- API 26 : `EnumProperty<Direction>`, pas l’ancien `DirectionProperty`. Un premier test de loot en main secondaire a échoué puis passé sans changement fonctionnel : la structure vanilla `empty` ne réserve que **1×1×1**, insuffisant pour ces fixtures. Les cinq nouveaux scénarios utilisent désormais `src/gameTest/resources/data/temporal/structure/wrench_fixture.nbt` (**8×5×8**), avec assertions de limites et trois relances stables. Structure réservée au source set GameTest.
- **Aucun nouveau JAR ni nouveau dessin intégré.** Nouvelle preview des modules : `tools/preview_tier_modules.py` → `temporal-tier-modules-27.html` dans le scratch Orca. Comparaison avec le JAR 0.11.0 encore disponible localement : 45 fichiers de modèles/textures, aucun ancien fichier modifié ; seuls les deux fichiers du module d’efficacité sont nouveaux depuis 0.11.0. Les blockstates directionnels et les traductions changent pour le comportement de la wrench, pas l’apparence en cours de validation.
- Gestes/rendu à contrôler sur client ; interopérabilité avec de vrais mods de claims non exécutée (annulation simulée du même événement NeoForge en GameTest). Le JAR 0.11.1 décrit historiquement plus bas n’est plus présent actuellement dans `build/libs` ; ne pas renvoyer ce chemin comme nouvel artefact sans le reconstruire.

## 0.11.1-dev — module d’efficacité

- `temporal:efficiency_upgrade` : carte d’upgrade bleu acier à batterie « − », nom/infobulle FR/EN, recette avec quartz au centre et mêmes composants périphériques que les autres cartes. Maximum **5 au total** sur les quatre slots existants ; limite de pile native/menu portée à cinq, plafonds des autres types inchangés.
- Réduction additive de **5 % par item**, maximum **25 %**, appliquée après les pénalités normales/créatives, arrondi supérieur au RF entier et calcul sans débordement. Base à cinq : **7 500 RF/t** ; tout équipé normal **252 000 RF/t**, créatif **504 000 RF/t**. La sauvegarde et la normalisation globale des piles reconnaissent le nouveau type. Un retrait augmente immédiatement le coût et demande le complément si un paiement a déjà eu lieu pendant ce tick.
- **149 tests Java**, **24 GameTests obligatoires**, **18 tests de ressources**, sans échec ; `test runGameTestServer build` réussi en **20 s**, `git diff --check` code 0. Journaux : `build/efficiency-check.log`, `build/efficiency-resources.log`. Premier contrôle de ressources : ajout du nouveau modèle à la liste des cartes à cinq éléments (au lieu des huit éléments des autres objets).
- Nouveau test pur : progression 0–5, prix normal/créatif, bornes, arrondi et entiers extrêmes. Nouveau GameTest : cinq répartis entre slots, rejet du sixième, pile native de cinq, paiement réduit, retrait en cours de tick, sauvegarde/rechargement, normalisation d’une pile corrompue et coût transmis au menu.
- JAR : `build/libs/temporal-0.11.1-dev.jar`, version interne vérifiée, **286 244 octets**, modèle/texture/recette présents, aucune classe de GameTest. SHA-256 : `82cfccd755bcfbb20a96c99a0615557941e108800326b0b1a2c9fe72b6f689bb`.
- Rendu et véritables gestes de souris restent à vérifier sur client ; procédure ajoutée dans `docs/CONTROLLER_TESTS.md`.

## 0.11.0-dev — RF du contrôleur et générateur à combustible

- Contrôleur : réserve 10 M RF, entrée totale 1 M RF/t, coût 10 000 RF/t et pénalités validées (+25 % expansion, +15 % portée, ×2 booster, ×32 créatif à la place). Paiement entier une fois par tick simulé, veille gratuite, panne sans perte des réglages/sceaux. Admission liée aux cibles simulées et aux budgets activés, sans modification des protections ou blacklists.
- API moderne `Capabilities.Energy.BLOCK` / `EnergyHandler`, avec snapshots transactionnels de la réserve **et** des quotas partagés par face. Les changements d'énergie ne révisent pas les gardes des liaisons du contrôleur. Sauvegarde des réserves ; synchronisation des valeurs RF sur paires 16 bits.
- Générateur : 80 RF/t, réserve 100 000 RF, sortie automatique totale 80 RF/t sur six faces, priorités tournantes, pas de chargement forcé. Combustion native du four et restes de combustible, pause avant consommation lorsque plein. Garde par temps du monde contre la production multiple via les tickers accélérés.
- Jauge du contrôleur à gauche de l'inventaire, avec réserve/consommation/besoin/état au survol. Générateur avec slot combustible, jauge et combustion ; modèle/atlas acier-laiton et recette fer/four/redstone.
- Validation finale : **148 tests Java**, **23 GameTests obligatoires**, **17 tests de ressources**, aucun échec. `test runGameTestServer build` : **code 0, 14 s** ; `git diff --check` : code 0 (avertissements de normalisation CRLF des JSON générés). Journaux : `build/energy-tests.log`, `build/energy-resources.log`.
- Les cinq nouveaux GameTests vérifient paiement unique, veille, prix normal/créatif, panne réelle sur four, conservation des réglages, sauvegarde, rollback des transactions/quotas, limites globales des faces, transfert partiel exact, charbon 1 600 ticks, lave 20 000 ticks/seau vide, pause plein et absence de génération temporelle double. Les anciens tests d'accélération reçoivent désormais leur réserve RF.
- Premier essai de tests : API NeoForge absente du classpath JUnit léger ; les tests transactionnels ont été déplacés dans les GameTests natifs plutôt que d'alourdir les dépendances des tests purs. Une investigation déléguée n'a produit aucune réponse exploitable : les APIs ont été vérifiées directement dans les sources locales puis par compilation et tests serveur.
- JAR : `build/libs/temporal-0.11.0-dev.jar`, version interne `0.11.0-dev`, **283 811 octets**, ressources du générateur présentes, sans classes de GameTest ni recette du booster créatif. SHA-256 : `b7b38f54b1bfedd2960af5861ad72523175d6296d295789a505a46580b66d271`.
- Limites : jauges/rendu/clics non vérifiés sur client graphique ; transport énergétique d'un autre mod non testé. Compatibilité NeoForge Energy validée entre les deux machines et par transactions natives, pas une garantie pour chaque mod tiers. Voir [guide et équilibrage](ENERGY.md).

## 0.10.0-dev — plafonds de vitesse et Speed Boosters

- Sans upgrade : plafond `ServerConfig.moduleMaxSpeed(0)` (Tier 1). Un Speed Booster augmente le tier de un, jusqu’au Tier 5 avec quatre items au total, même répartis entre plusieurs slots.
- Creative Speed Booster : maximum un, aucune recette ; plafond du module créatif uniquement si `creative.modulesEnabled` est vrai. Sinon, repli sur les boosters normaux. Les règles de portée, blacklist, protections, catégories, gel de simulation et budgets partagés ne changent pas.
- Limites identiques côté BE et menu natif. Chargement des piles normalisé par type sur les quatre emplacements ; les quatre types d’upgrade peuvent cohabiter. Retrait d’un booster autorisé : vitesse effective immédiatement bornée au nouveau plafond et travaux en cours invalidés via la révision du contrôleur.
- Ajouts : test pur de progression bornée Tier 1 → Tier 5/créatif ; deux GameTests pour progression, limites globales, piles réparties, retrait, désactivation créative, sauvegarde/rechargement des quatre upgrades et synchronisation du plafond créatif sur deux champs 16 bits. Les tests de cuisson rapide installent explicitement quatre boosters.
- Ressources : Speed Booster vert à chevrons, variante créative mauve à symbole infini, cohérents avec les cartes d’upgrade existantes. Recette normale avec un module Tier 1 ; absence de recette créative vérifiée par un test dédié.
- Vérification finale : **146 tests Java**, **18 GameTests obligatoires**, **16 tests de ressources**, aucun échec. `build runGameTestServer` : code 0, 14 s ; `git diff --check` : code 0. Journaux : `build/speed-upgrades-check.log`, `build/speed-upgrades-resources.log`. Premier essai : import manquant de `FakePlayerFactory` dans le nouveau GameTest, corrigé par qualification complète.
- JAR contrôlé : `build/libs/temporal-0.10.0-dev.jar`, version interne `0.10.0-dev`, 258 390 octets ; sans classes de GameTest ni recette du booster créatif. SHA-256 : `9394226e2efe7cf14c6aac8a3518e8236f0cd7350991a418a8fbb22a5f883075`.
- Revue indépendante en lecture seule : aucun bug actionnable signalé sur progression, plafonds globaux, gate créative, chargement et retrait. Limites connues : nouveaux boosters non exercés par de vrais clics/glissements client ou par une sauvegarde volontairement corrompue ; interactions et rendu sur client Minecraft non testés manuellement.

## 0.9.1-dev — panneau d’upgrades repliable et touche d’accroupissement

- Petit bouton **U** : affiche/masque le panneau 2×2, masqué à l’ouverture. Ses quatre slots natifs deviennent inactifs côté client quand le panneau est replié : pas de rendu d’objets, survol ni clic fantôme. Les piles, la capacité et la portée restent inchangées. Centrage et hitbox extérieure suivent le panneau ; reconstruire les widgets conserve les brouillons d’édition.
- Aide des slots conditionnée à la touche **Accroupissement configurée**, lue physiquement pendant l’interface (clavier, souris ou scancode), plus à Maj imposé. Les raccourcis explicites de sélection/identification/molette ne changent pas.
- Régression serveur de cuisson rendue indépendante du démarrage des chunks : attend explicitement les gates de simulation du contrôleur et du four, insère ensuite combustible et minerai, puis exige toujours la cuisson dans **cinq ticks simulés**. Aucun chargement forcé ajouté au moteur et aucun relâchement du délai de cuisson. Ajustement après un échec de l’ancien délai compté dès la pose du bloc.
- `gradlew.bat --no-daemon build runGameTestServer --console=plain` : **réussi**, 14 s, **145 tests Java** sans échec, **16 GameTests obligatoires réussis**, incluant le repli/dépli des quatre slots et la conservation des upgrades. Second `runGameTestServer` : **16/16**, 15 s. Journaux : `build/upgrade-toggle-check.log`, `build/upgrade-toggle-repeat.log`.
- `python tools/test_resources.py` : **15 tests réussis** (`build/upgrade-toggle-resources.log`).
- JAR : `build/libs/temporal-0.9.1-dev.jar`, 254 292 octets, version interne contrôlée, sans classes de GameTest. SHA-256 : `796868f21c9ec1313d2a51c9a24912140841522ea635dccbf4e15415983a70da`.
- Limites : rendu, centrage aux différentes échelles, touche d’accroupissement et gestes de souris restent à vérifier sur un vrai client Minecraft ; la compilation et les tests serveur ne valident pas ces interactions visuelles.

## 0.9.0-dev — upgrades du contrôleur

- Panneau 2×2 accolé en haut à droite ; Expansion Matrix empilable, maximum global 2 (9/18/27 cibles), Range Extender empilable, maximum global 4 (rayon 16/24/32/40/48). Les 27 slots de liaison ont des indices stables, les quatre slots d’upgrade sont 27–30, l’inventaire joueur commence à 31.
- Plafonds vérifiés côté inventaire, menu et réseau ; seules les rangées débloquées produisent des sources. Les anciennes sauvegardes à neuf cibles gardent sceaux et vitesses. Les cibles hors portée sont suspendues, jamais effacées. Les deux coins d’une zone suivent le rayon réel ; budgets et chargement des chunks inchangés.
- Retrait des matrices borné par la dernière rangée non vide, y compris via les API de conteneur et retrait partiel. Maj-clic transfère une copie bornée puis retire la quantité réellement déplacée. Gardes sur remplacement au curseur et échange hotbar ; le clic natif reste autorisé pour ajouter une matrice sur une pile nécessaire.
- Portée visuelle synchronisée par un paquet BE ne contenant que `view_radius`, pas les sceaux/inventaires. Cache de rayon initialisé après chargement pour ne pas manquer la suppression du dernier extender sur un bloc rechargé. Revue native lecture seule effectuée ; les deux constats corrigés (cache et admission du clic d’ajout).
- `gradlew.bat --no-daemon build runGameTestServer --console=plain` : **réussi**, 16 s ; **145 tests Java**, aucun échec ni ignoré ; **16 GameTests obligatoires réussis**, dont quatre nouveaux : plafonds/retraits/gestes natifs, sauvegarde des upgrades et vitesse du slot 27, changements de portée, accélération réelle depuis le slot 27. Journal : `build/controller-upgrades-check.log`.
- `python tools/test_resources.py` : **15 tests réussis**, FR/EN, modèles, textures et recettes inclus. Seuil de complexité des deux nouvelles cartes fixé à cinq pièces (plaque et quatre bords), les autres modèles gardant leur seuil antérieur. Journal : `build/controller-upgrades-resources.log`.
- JAR contrôlé : `build/libs/temporal-0.9.0-dev.jar` (253 030 octets), version interne `0.9.0-dev`, ressources des deux upgrades présentes et aucune classe de GameTest embarquée. SHA-256 : `4ccc7be4161610de8e383f36e27afee96ea07ed8d3089c0c6902c1940ef5fb80`.
- Limites : pas de validation visuelle sur client Minecraft, pas de test multi-joueur réel ni de validation de toutes les automatisations tierces. Parcours manuel dans `docs/CONTROLLER_TESTS.md` ; les tests serveur ne prouvent pas le rendu du panneau ou la prédiction client.

## 0.8.2-dev — essai de cadre 3D

- Aperçus de cibles uniquement : trait de 5 px, parois transparentes conservées, ajout de douze poutrelles opaques de section carrée 1/16 de bloc, centrées sur les arêtes. Même couleur blanche/rouge que la sélection. Les coins se recouvrent pour éviter les trous ; test de profondeur conservé et aucune géométrie de gameplay ajoutée. Les zones des modules/protecteurs et la zone de portée du contrôleur restent inchangées.
- Géométrie isolée dans `ZoneFrame` : trois nouveaux tests sur les douze arêtes distinctes, quatre poutrelles par axe, section constante, raccord des coins, coordonnées négatives et rejet des bornes dégénérées/non finies.
- Inclut la limite **18 blocs** de 0.8.1 (borne inclusive 18 acceptée, 19 refusée, textes FR/EN et test de ressources adaptés). Vérification réussie : **141 tests Java**, **12 GameTests obligatoires**, **14 tests de ressources**, aucun échec (`build/zone-frame.log`, `build/zone-frame-resources.log`). JAR `build/libs/temporal-0.8.2-dev.jar`, version interne `0.8.2-dev`, 242 884 octets.
- Il s’agit d’un essai visuel à confirmer en jeu, pas d’un rendu validé sur client.

## 0.8.0-dev — Advanced Target Link et identification des cibles

- Nouvel objet non empilable `temporal:advanced_target_link`, modèle et atlas blanc/laiton dans la DA des sceaux, recette à partir d’un Target Link et de quatre lingots d’or, nom **Advanced Target Link** dans les deux langues.
- Sélection A/B persistée dans les composants d’objet, par `onItemUseFirst` serveur. Volume inclusif calculé avec multiplication contrôlée ; **9 cellules maximum**, toutes les formes rectangulaires X/Y/Z admises. Premier coin seul et zones trop grandes refusés par le parseur et les slots, avant énumération. Une sélection trop grande conserve A pour corriger B ; une nouvelle sélection efface l’ancienne liaison.
- Intégration dans les neuf slots existants, un objet par slot ; sources ponctuelles limitées aux neuf cellules au maximum. Même dimension, deux coins dans le cube ±32, aucun chargement forcé. Les protections/blacklists/tickers et budgets existants sont vérifiés sur chaque cible par le moteur commun. Un chunk de zone déchargé suspend tout le sceau. Les zones visent des positions et conservent donc leur effet après remplacement/replantation ; les sceaux simples conservent l’invalidation par incarnation.
- Aperçu client privé blanc à parois transparentes, rouge au-delà de neuf cellules ; contours 3 px contre 2 px pour les autres zones. Cible pointée après A, puis zone enregistrée si la sélection est terminée. Ctrl-clic droit sur un slot active/désactive un aperçu distinct de la sélection d’édition, conservé après fermeture de l’interface ; maximum 256 aperçus client, aucun chargement de chunk pour le rendu, nettoyage sur changement de monde et mise à jour de sceau ouvert.
- Revue indépendante lecture seule : correction d’un ancien sceau simple invalidé empêchant une nouvelle liaison valide en slot ultérieur ; les doublons excluent désormais les générations périmées. Admission par frame pour éviter le parsing et la recherche de tous les tickers par tick supplémentaire ; garde vivante sur révision/inventaire/composants, identité du contrôleur, chargement et incarnation de cible. Protections et identité des cibles restent contrôlées pendant les rafales.
- Inclut les ajustements non rebuildés de 0.7.4 : aucun symbole sous les slots, et revalidation du champ/slider à l’arrivée du plafond serveur.
- Vérification finale réussie, code 0 : `gradlew.bat --no-daemon build runGameTestServer`, **138 tests Java** sans échec ni omission, **12 GameTests obligatoires** réussis (11 spécifiques + 1 vanilla) ; **14 tests de ressources** réussis (`build/advanced-link-final.log`, `build/advanced-link-final-resources.log`). Les nouveaux cas serveur utilisent les vrais clics A/B, accélèrent deux fours dans la sélection sans accélérer le voisin et vérifient une cellule protégée au sein d’une zone mixte.
- JAR contrôlé : `build/libs/temporal-0.8.0-dev.jar` (240 228 octets), version interne `0.8.0-dev`, classe et ressources/recette Advanced présentes, aucune classe de GameTest embarquée. `git diff --check` réussi (seulement avertissements CRLF/LF).
- Rendu et gestes manuels restent non vérifiés sur client Minecraft ; parcours dans `docs/CONTROLLER_TESTS.md`.

## 0.7.4-dev — gestes d’inventaire et indicateurs par emplacement

- Sélection sur les neuf slots uniquement par **clic droit ou Maj + clic gauche** ; clic gauche normal, dépôt et glisser natifs préservés. Le bouton de souris ayant sélectionné le slot est mémorisé, pour consommer son propre relâchement (gauche ou droit) sans prise/division/transfert accidentel du sceau.
- Slider à gauche (180 px), champ numérique à droite (80 px), sans modification de la synchronisation optimiste et des confirmations serveur de 0.7.3.
- États 0–5 : bordure colorée et symbole ASCII distinct (vide gris `-`, prêt vert `+`, hors zone orange `>`, déchargé/invalide jaune `?`, bloqué rouge `!`, doublon violet `=`). Contour de sélection cyan séparé. Aucun message d’état ni rappel de gestes sous les slots.
- Détail FR/EN au survol : enrichissement de l’infobulle native du sceau, infobulle sur le slot vide ou le symbole. Les explications ne sont pas fondées seulement sur la couleur.
- Trois tests unitaires supplémentaires sur les gestes (clic gauche normal non consommé, clic droit/Maj + clic gauche réservés) et les indicateurs (alpha opaque, couleurs/symboles distincts, repli neutre). Vérification complète réussie, code 0 : **133 tests Java**, **9 GameTests obligatoires** et **13 tests de ressources**, aucun échec (`build/slot-indicators-check.log`, `build/slot-indicators-resources.log`).
- JAR contrôlé : `build/libs/temporal-0.7.4-dev.jar`, version interne `0.7.4-dev`, sans classes de GameTest.
- Limite : rendu et manipulation réels de l’interface non testés sur client Minecraft ; parcours manuel actualisé dans `docs/CONTROLLER_TESTS.md`.

## 0.7.3-dev — sélection directe et synchronisation sans rebond

- Cause du retour visuel : `ControllerScreen.flush()` mettait le délai à -1, puis `containerTick()` réinjectait immédiatement la vitesse du menu encore ancienne dans le champ et le slider, avant le retour réseau.
- Correction : `ControllerSpeedSync` maintient un brouillon indépendant pour chacun des neuf emplacements. L’état optimiste est conservé jusqu’à un accusé correspondant exactement au numéro de requête ; les réponses antérieures et changements de liaison ne peuvent pas l’écraser. Une nouvelle saisie non envoyée n’est pas annulée par l’accusé précédent.
- `ControllerPackets` protocole 2 : réponse après publication des changements natifs du menu sur la même connexion ordonnée. Même menu ouvert, validité/reach, joueur, slot, liaison et plafond restent contrôlés ; un réglage refusé reçoit la vitesse réellement conservée par le serveur. Aucune accélération n’est accordée par le seul affichage optimiste.
- Régression unitaire de la séquence de synchronisation : avant correction du modèle extrait, **2 échecs / 5** (`build/slider-sync-red.log`) : retour à l’ancienne vitesse en attente et écrasement d’une requête plus récente. Ce test n’est pas une capture graphique du client.
- Liste déroulante supprimée : clic gauche sur un slot à curseur vide pour le sélectionner, sans prendre son sceau ; le glisser/relâchement correspondant est consommé. Clic droit, Maj-clic et dépôt d’un objet porté restent natifs. Numéro et contour cyan indiquent la sélection, rappel compact des commandes en FR/EN.
- Vérification finale : `gradlew.bat --no-daemon build runGameTestServer` puis `python tools/test_resources.py`, code 0. **130 tests unitaires** (aucun échec/erreur/ignoré), **9 GameTests obligatoires réussis**, **13 tests de ressources réussis** (`build/slider-sync-green.log`, `build/slider-sync-resources.log`).
- JAR contrôlé : `build/libs/temporal-0.7.3-dev.jar`, version interne `0.7.3-dev`, aucune classe de GameTest embarquée.
- Validation visuelle et clics réels sur client Minecraft non effectués ; parcours manuel actualisé dans `docs/CONTROLLER_TESTS.md`.

## 0.7.2-dev — interface du contrôleur et vitesses cohérentes

- Neuf slots réels sur une ligne, sélection par liste déroulante (clic ou flèches/Entrée/Échap), popup rendu au-dessus des slots et clics consommés pour éviter les déplacements d’objets involontaires. Bouton de zone compact en haut à droite, dimensions et état en petit ; retrait des mentions redondantes de vitesse/gratuité.
- Cause des textes et contours invisibles : couleur cyan RGB sans alpha opaque, transmise à des API ARGB. `ModuleWidgets.Action`/`NumberInput` normalisent l’alpha ; le contour `ModuleRenderer.Zone` devient opaque, les parois gardent leur alpha transparent indépendant. Les titres du contrôleur n’utilisent plus la couleur sombre vanilla.
- Minimum effectif **100 %** pour modules normaux/créatifs et contrôleurs : validation côté serveur, autosave et UI ; anciens réglages sauvegardés 0–99 normalisés sans rejeter les codecs. Les anciens plafonds TOML 0–99 restent lisibles et sont interprétés comme 100 %, plutôt que corrigés vers un défaut accélérant. Sentinelle interne des protections conservée à 0.
- `SpeedControl` partagé : sliders de vitesse par pas de **100 points** (souris/clavier), rayons toujours par blocs, saisie entière précise conservée. Pour un plafond non multiple de 100, le slider s’arrête au multiple inférieur ; le plafond exact reste saisissable.
- Première vérification complète : `gradlew.bat --no-daemon build runGameTestServer`, code 0 (`build/ui-speed-check.log`), **125 tests unitaires** sans échec/erreur/ignoré et **7 GameTests réussis**. `python tools/test_resources.py` : **13 tests réussis**. Vérification finale identique après ajout des deux régressions : code 0, **9 GameTests obligatoires réussis** (huit spécifiques + un vanilla), dont disposition réelle des slots et décodage de sauvegardes (`build/ui-speed-regressions.log`).
- JAR contrôlé : `build/libs/temporal-0.7.2-dev.jar`, version interne `0.7.2-dev`, aucune classe de GameTest embarquée.
- Relecture statique ciblée : aucun défaut concret confirmé sur popup/slots, callbacks de sliders, minimum/migration des vitesses, sentinelle des protections ou alpha des contrôles et contours. Cette relecture ne remplace ni les tests ni une vérification graphique.
- Limite : pas de validation visuelle native effectuée sur un client Minecraft ; le parcours manuel FR/EN, échelles GUI, dropdown et aperçu de zone reste à faire (`docs/CONTROLLER_TESTS.md`). Une compilation ou des tests serveur ne prouvent pas le rendu graphique.

## 0.7.1-dev — liaison possible pendant `/tick freeze`

- Cause confirmée après reproduction du signalement : `AccelerationEngine.canLink` passait par `tickingChunk`, qui refuse volontairement toute exécution lorsque `tickRateManager.runsNormally()` est faux. La capture de coordonnées était ainsi refusée comme si le four était incompatible.
- Correctif : admission sur un chunk **déjà chargé**, avec résolution locale des BE en attente, indépendamment du gel. Aucun chargement forcé ajouté ; catégories serveur, blacklist et protections restent contrôlées. Les gates `tickingChunk` de l'exécution du contrôleur et de chaque cible sont conservées.
- Régression rouge : `gradlew.bat --no-daemon runGameTestServer` avant correctif, échec de `temporal:link_item_frozen` : `Right-clicking a vanilla furnace must bind the actual held seal on tick 0` (`build/link-freeze-red.log`).
- Après correctif : `gradlew.bat --no-daemon build runGameTestServer`, **réussi**, code 0 ; **7 GameTests obligatoires réussis** (six spécifiques + un vanilla). Le nouveau cas teste le clic réel du sceau sur un four gelé, sa configuration et l'absence de cuisson supplémentaire malgré un passage explicite dans le moteur pendant le gel. L'état de gel est restauré en `finally`. Test du clic non gelé également ajouté.
- JAR : `build/libs/temporal-0.7.1-dev.jar`. Rendu et interactions manuelles restent à vérifier en jeu.

## 0.7.0-dev — contrôleur temporel à neuf cibles

- Machine avec inventaire natif de neuf sceaux non empilables ; configuration indépendante, 100 % à l'insertion, plafond du Tier 5 normal. Cube ±32 XYZ, même dimension, aperçu de zone local au joueur.
- Identité persistante des cibles et attachment des BE ; mixin `LevelChunk.setBlockState` obligatoire pour observer les mutations effectives, y compris celles sans loot/notification des voisins. Croissance et changements d'état du même bloc conservent l'identité.
- Sources ponctuelles dans le moteur partagé, sans scan du cube complet ni chargement forcé. Protections, blacklist et budgets conservés. Identité, présence et vitesse effective revérifiées pendant les rafales.
- Revue statique : correction du constructeur d'écran 26.1.2, résolution des BE en attente dans les chunks déjà chargés, neutralisation des raccourcis hotbar pendant la saisie, lecture dynamique des vitesses pendant les rafales. Chute de l'inventaire déléguée au comportement natif `BlockEntity.preRemoveSideEffects` (source Minecraft vérifiée).
- `gradlew.bat --no-daemon build compileGameTestJava` : **réussi**, code 0. **118 tests Java**, zéro échec/erreur/ignoré ; **13 tests de ressources réussis**.
- Inspection du JAR : version interne `0.7.0-dev`, configuration et classe mixin présentes ; tests de développement `ControllerGameTests` absents de l'archive distribuée.
- `gradlew.bat --no-daemon build runGameTestServer` : **réussi**, code 0 ; **5 GameTests obligatoires réussis**, dont quatre propres au contrôleur et un test vanilla. Vérifications en serveur : four allumé et cultures en croissance conservant leur liaison, casse/repose invalidant les anciens sceaux, contraintes des neuf slots et accélération effective d'un four à 32 000 % (lingot obtenu dans les cinq ticks de la vérification, contre 200 ticks normaux). Le mixin obligatoire s'est chargé et a été exercé par ces tests.
- JAR final : `build/libs/temporal-0.7.0-dev.jar`. Aucun test visuel ni multijoueur manuel ; cycle réel de déchargement/rechargement des chunks et compatibilité avec les machines tierces restent à vérifier : voir [parcours restant](CONTROLLER_TESTS.md).

## 0.6.2-dev — visuels protecteurs validés et boucliers en orbite

- Aperçus statiques et GIF validés avant intégration : bouclier à petit cadran barré centré, socle
  avec deux boucliers opposés. Clock, wrench et accélérateurs inchangés.
- Rendu client via extraction/soumission des modèles existants ; période de 160 ticks, interpolation
  par frame et positions relatives à la caméra. Aucun ticker serveur ni chargement forcé ajouté.
  Le socle seul est solide/cliquable ; rendu sans occlusion d’un cube plein.
- Modèle d’item distinct : socle et deux boucliers fixes ; modèle du bloc placé : socle seul,
  complété par l’animation cliente. Les métadonnées du logiciel de preview ne sont pas exportées.
- Tests ajoutés : opposition, rayon constant, interpolation, boucle, grands temps, valeurs limites ;
  vérification du modèle d’inventaire, de la base simple et de la profondeur d’un pixel du module.
- Tests de ressources initialement bloqués par deux attentes obsolètes (ancien modèle cubique et ancienne
  référence d’item) ; attentes mises à jour pour le nouveau modèle sans supprimer les contrôles de loot/tags.
- `python tools/test_resources.py && gradlew.bat build --console=plain` : réussi, code 0.
  **115 tests Java, 0 échec, 0 erreur, 0 ignoré ; 11 tests de ressources réussis**.
- JAR `build/libs/temporal-0.6.2-dev.jar`. Fluidité, éclairage, interactions et rendu réel en jeu
  restent à confirmer ; la preview GIF seule ne constitue pas une validation du moteur de Minecraft.

## 0.6.1-dev — protecteur jusqu’au rayon 16

- Protecteur : maximum horizontal et vertical **16**, soit 33×33×33 ; minimum et défaut 1/1 conservés.
- Index par chunks, au plus neuf références par source, sans développer les 35937 positions par zone.
  Bornes exactes et identité du porteur toujours vérifiées ; invalidations de chunks conservées.
- Tests étendus aux rayons 1, 2, 8 et 16 ; index testé aux frontières de chunks positives/négatives,
  protection du porteur seul, effacement, rayons invalides et arithmétique aux limites des coordonnées.
- `python tools/test_resources.py && gradlew.bat build --console=plain` : réussi, code 0.
  **112 tests Java, 0 échec, 0 erreur, 0 ignoré ; 10 tests de ressources réussis**.
- JAR `build/libs/temporal-0.6.1-dev.jar`. Validation réelle en jeu restante.

## 0.6.0-dev — protection du bloc porteur et zone protectrice

- Module anti-accélération sur le seul porteur ; bloc protecteur avec Block Entity sans ticker,
  rayons X/Z et Y indépendants **1..2**, zone initiale 3×3×3, maximum 5×5×5.
  Réglages autosave, retrait instantané à la wrench accroupi ; propriétaire vérifié côté serveur.
- Toutes les accélérations Temporal, y compris créatives, sont filtrées avant les ticks supplémentaires.
  Les effets Clock Ticker protégés sont annulés avec remboursement du reliquat ; activation protégée refusée.
- Tags mineable/pickaxe + needs_stone_tool et table de loot du bloc ; récupération distincte du retour
  des modules pour éviter les doubles objets. Les tags vanilla 26.1.2 excluent bien needs_stone_tool des
  outils en bois, et pas de la pioche en pierre. Comportement réel de minage restant à vérifier en jeu.
- Première relecture : trois risques signalés (capacité, données anciennes et cache). Corrections :
  refus de pose avant consommation à la limite, restitution explicite en cas de refus tardif,
  réconciliation de l’ancien porteur, nettoyage même sans loot, invalidation des chunks et revalidation
  des porteurs à chaque résultat positif. Seconde relecture ciblée : terminée, aucun autre problème de correction relevé dans les quatre fichiers examinés.
  Relecture statique uniquement, sans exécution en jeu.
- Build `gradlew.bat build --console=plain` **réussi**, code 0 : **109 tests Java, 18 suites,
  0 échec, 0 erreur, 0 ignoré**. **10 tests Python de ressources réussis** ; 37 JSON valides,
  clés de traduction FR/EN identiques.
- JAR `build/libs/temporal-0.6.0-dev.jar` : **163155 octets**,
  SHA-256 `8da115b00f8cb7edf275d0cdbed32a782923454ec34daf9cdbd6f2dfbdb3996b`.
- Aucun lancement de client ni serveur dédié ; rendu, multijoueur, casse/récupération et cycle des chunks
  restent à confirmer selon `docs/TESTS_MANUELS.md`. Les tests Java couvrent les règles pures, pas une simulation complète.

## 0.5.0-dev — rayons horizontal et vertical indépendants

- H règle X/Z, V règle Y : volume `(2H+1) × (2V+1) × (2H+1)`. Defaults 0/0 ; vitesse initiale 100 %.
  Plafonds H/V configurables séparément par tier ; créatif 16/16.
- Moteur, contour/parois, paquets protocole 4, sliders/champs numériques et autosave adaptés.
  Ancien rayon sauvegardé repris sur les deux axes ; plafonds de config personnalisés à copier manuellement
  de `radius` vers `horizontalRadius` et `verticalRadius` avant mise à jour.
- Build `gradlew.bat build --console=plain` réussi, code 0 : **106 tests Java, 0 échec, 0 erreur,
  0 ignoré**. **9 tests Python de ressources réussis**.
  Tests d’indexation exhaustive sans doublons, zones plates/colonnes, limites indépendantes et autosave.
- Relecture statique ciblée terminée : aucun défaut actionnable identifié. Migration du rayon sauvegardé,
  plafonds indépendants, indexation, paquets/protocole 4, autosave et géométrie cohérents.
  Pas de tests automatiques de migration du codec complet ni d’aller-retour réseau.
- JAR `build/libs/temporal-0.5.0-dev.jar` produit. Migration de monde, paquets et rendu réels
  en jeu restent à vérifier.

## 0.4.1-dev — modules réduits de 25 %

- Réduction de 25 % des cinq tiers et du module créatif dans les sept contextes d’objet et une fois posés.
  Taille sur face entière : 4,5×4,5 pixels de bloc au lieu de 6×6. Réduction proportionnelle sur faces étroites.
  Clock et wrench inchangées.
- Build `gradlew.bat build --console=plain` réussi, code 0 : **101 tests Java, 0 échec, 0 erreur,
  0 ignoré**. **9 tests Python de ressources réussis**, dont les échelles des six modules.
- JAR `build/libs/temporal-0.4.1-dev.jar` produit. Rendu réel en jeu restant à vérifier.

## 0.4.0-dev — variantes créatives et infobulles

- Deux objets sans recette : Clock Ticker créative (coût nul) et module créatif (plafonds 16 / 128000 %, pose 0 / 100 %).
  Deux options serveur indépendantes sous `[creative]`, options globales prioritaires ; infobulle rouge atténué.
- Build `gradlew.bat build --console=plain` réussi, code 0 : **101 tests Java, 16 suites, 0 échec,
  0 erreur, 0 ignoré**. **8 tests Python de ressources réussis**.
- Tests ajoutés : variantes de module, coût créatif nul, absence de remboursement gratuit, 1000 activations
  sans création de temps, transitions payé/gratuit et retour au paiement normal.
- JAR `build/libs/temporal-0.4.0-dev.jar` : 141839 octets. Contrôle ZIP : définitions créatives présentes,
  aucune recette pour les variantes, traductions FR/EN de la mention de désactivation présentes.
- Relecture indépendante terminée sur 11 fichiers : aucun défaut concret relevé sur paiements/remboursements,
  priorité des options, indexation de la variante créative, valeurs initiales et récupération du bon objet.
  Cette relecture ne remplace pas les tests en jeu : rendu, sauvegarde réelle et serveur dédié non testés.

## 0.3.15-dev — Clock Ticker affinée et réduite

- Après validation des aperçus : profondeur totale de 2 pixels de modèle, échelles d’affichage réduites
  de 25 % dans les sept contextes (inventaire, sol, cadre, première/troisième personne et deux mains).
  Modules et wrench inchangés.
- Build `gradlew.bat build --console=plain` réussi, code 0 : **96 tests Java, 0 échec, 0 erreur,
  0 ignoré**. **7 tests Python de ressources réussis**, dont profondeur de la clock et sept échelles.
- JAR `build/libs/temporal-0.3.15-dev.jar` produit. Rendu réel en jeu restant à vérifier.

## 0.3.13-dev — visuels validés sur aperçu

- Visuels approuvés par l’utilisateur avant intégration : modules sabliers, repères de tier centrés,
  épaisseur totale d’un pixel de modèle ; Clock Ticker en fiole cyan avec petit cadran suspendu.
- Prévisualisations générées dans `tools/.art-preview-resources`, sans écraser les ressources de jeu
  ni reconstruire le JAR avant validation. Ressources approuvées ensuite intégrées par le générateur.
- Échelle du module posé limitée à 0,5 : environ 6×6 pixels sur bloc entier ; réduction sur faces étroites.
- `python tools/test_resources.py` : **5 tests réussis**, incluant profondeur et centrage des cinq tiers.
  Texture et modèle de wrench comparés au JAR précédent : **strictement inchangés**.
- Build `gradlew.bat build --console=plain` réussi, code 0 : **96 tests Java, 15 suites,
  0 échec, 0 erreur, 0 ignoré**, plus les cinq tests Python de ressources.
  JAR `build/libs/temporal-0.3.13-dev.jar` : **133661 octets**.
  SHA-256 `52d03f06f11343319a09b6a12f1cd19ea69c36600e8364010f43750f12f8e35c`.
- L’aperçu logiciel est validé, mais aucun rendu en jeu n’a été vérifié.

## 0.3.12-dev — refonte visuelle chrono-tech

- Sept atlas RGBA 64×64 et sept modèles à éléments 3D, source reproductible `tools/generate_resources.py`.
  La régénération ne modifie aucun fichier de ressources : déterminisme vérifié.
- `python tools/test_resources.py` : **4 tests réussis** (sept modèles, dimensions/CRC PNG,
  géométries distinctes des tiers, quatre modules précédents dans les recettes).
- Aperçu logiciel `tools/art-preview.png` généré et examiné ; ce n’est pas une capture Minecraft.
- Modèles d’objets résolus par tier à chaque extraction, placés sur la face du porteur à partir de leur
  boîte réelle, sans échelle de texte ni miroir. Géométrie de placement couverte par quatre nouveaux tests.
- Relecture statique indépendante des quatre fichiers centraux : aucun défaut identifié (pas de preuve en jeu).
  Première compilation bloquée sur `LevelRenderer.getLightColor` : remplacé par l’API source-vérifiée
  `LevelRenderer.getLightCoords` de Minecraft 26.1.2. Une assertion de coordonnées nulles a été
  corrigée pour tolérer la représentation flottante `-0.0`, sans changement de placement.
- Build final `gradlew.bat build --console=plain` : **réussi**, code 0.
  **95 tests, 15 suites, 0 échec, 0 erreur, 0 ignoré**, plus les quatre tests Python de ressources.
  JAR `build/libs/temporal-0.3.12-dev.jar` : **134809 octets**, sept modèles d’objets présents.
  SHA-256 `218ef790d8ca8b594dc5cf5075aa9797da1518043452b567083e2e80eec0d218`.
- Aucun client de jeu lancé : éclairage, UV, six orientations,
  deux mains et rechargement des ressources restent à confirmer en jeu.

## 0.3.11-dev — fermeture via touche d’inventaire

- `ModuleScreen.keyPressed` reconnaît `minecraft.options.keyInventory.matches(event)` après les widgets,
  sans touche E physique codée en dur. Le chemin `onClose` conserve l’enregistrement des dernières valeurs valides.
- Croisements avec saisie/navigation : les événements consommés par les widgets gardent priorité.
- Build `gradlew.bat build --console=plain` réussi, code 0 : **91 tests, 0 échec, 0 erreur, 0 ignoré**.
  JAR `build/libs/temporal-0.3.11-dev.jar` produit.
- Réassignation et fermeture en jeu non vérifiées.

## 0.3.10-dev — blacklist étendue

- Configuration renommée `targets.blacklist` ; copie manuelle depuis l’ancienne clé `excludedBlocks` documentée.
- `BlockExclusions` valide et compile identifiants exacts, tags `#namespace:tag`, mods `namespace:*`.
  Sept tests couvrent syntaxe, refus des règles ambiguës, namespace exact, mélange OU, doublons et tags actualisés.
- `BlockBlacklist` met en cache les règles et TagKey, pas les membres des tags ; reconstruction si la liste change.
  Éligibilité Clock Ticker et deux contrôles d’exécution de zone utilisent le même filtre.
- Build `gradlew.bat build --console=plain` réussi, code 0 : **91 tests, 0 échec, 0 erreur, 0 ignoré**.
  JAR `build/libs/temporal-0.3.10-dev.jar` produit.
- Relecture indépendante : aucun défaut fonctionnel relevé ; syntaxe, filtre commun et tags vivants confirmés.
  Note de performance non bloquante : filtrer les candidats machine/culture avant la blacklist éviterait des
  conversions d’identifiant sur les positions inertes pendant les grands scans. Optimisation non incluse.
- Tags et rechargement de datapacks en jeu non vérifiés.

## 0.3.9-dev — blacklist initiale

- `targets.excludedBlocks` contient par défaut `minecraft:dirt` et `minecraft:grass_block`.
  Les listes existantes restent inchangées ; aucune migration destructive.
- Contrôles d’exclusion existants communs au Clock Ticker et aux accélérations de zone conservés.
- Build `gradlew.bat build --console=plain` réussi, code 0 : **84 tests, 0 échec, 0 erreur, 0 ignoré**.
  JAR `build/libs/temporal-0.3.9-dev.jar` produit ; comportement en jeu non vérifié.

## 0.3.8-dev — ajustements visuels de l’éditeur

- Contour extérieur des sliders supprimé au survol/focus ; mise en évidence limitée au curseur.
- Croix de fermeture dessinée par traits symétriques dans un carré de 8×8 centré dans le bouton,
  au lieu du glyphe typographique décalé. Nom accessible et fonctionnement inchangés.
- Build `gradlew.bat build --console=plain` réussi, code 0 : **84 tests, 0 échec, 0 erreur, 0 ignoré**.
  JAR `build/libs/temporal-0.3.8-dev.jar` produit ; rendu à confirmer en jeu.

## 0.3.7-dev — interface personnalisée

- `ModuleWidgets` : boutons plats avec état actif, cadre technique aux couleurs du tier et champs à bordure
  personnalisée ; saisie et narration conservées via les mécanismes Minecraft existants.
- `ModuleScreen` : rendu personnalisé des sliders, piste et curseur ; interactions et autosave inchangés.
  Nom accessible traduit pour la croix ; focus/survol et valeurs invalides distingués visuellement.
- Quatre tests ajoutés : conservation RGB, bornage de l’opacité, parcours clavier des cinq rayons
  et pas précis de vitesse (dont plafond zéro).
- Build `gradlew.bat build --console=plain` réussi, code 0 : **82 tests, 0 échec, 0 erreur, 0 ignoré**.
  JAR `build/libs/temporal-0.3.7-dev.jar` produit.
- Relecture statique : deux problèmes relevés, corrigés ensuite : pas clavier arrondis à zéro sur les petits
  rayons, et absence de nom de réglage dans la narration des sliders. Les flèches avancent maintenant d’une
  unité exacte ; la narration annonce Rayon/Vitesse. Aucun problème supplémentaire relevé dans `ModuleWidgets`.
- Build final après corrections `gradlew.bat build --console=plain` réussi, code 0 : **84 tests,
  0 échec, 0 erreur, 0 ignoré**. JAR `build/libs/temporal-0.3.7-dev.jar` mis à jour.
- Rendu et interactions réelles en jeu non vérifiés.

## 0.3.6-dev — aura de particules

- `particles` client pilote désormais l’émission d’une aura hélicoïdale discrète : couleur du tier pour
  les porteurs de modules >100 %, cyan pour les cibles Clock Ticker non expirées.
- Indépendante des zones et labels ; maximum 32 blocs, 48 particules/4 ticks client toutes sources confondues,
  rotation entre sources proches, chunks chargés uniquement, limiteur vanilla non contourné.
- Pas d’émission en pause/gel ni lorsque la fonctionnalité serveur correspondante est désactivée.
  Les particules déjà créées terminent naturellement leur vie ; aucun nouveau paquet réseau.
- Géométrie hélicoïdale et bornes testées, API particules/caméra vérifiée dans les sources 26.1.2.
- Build `gradlew.bat build --console=plain` réussi, code 0 : **80 tests, 12 suites, 0 échec, 0 erreur, 0 ignoré**.
  JAR `build/libs/temporal-0.3.6-dev.jar` : **115333 octets**,
  SHA-256 `0e8dda54bbea554defaa00f90f992d3ed4830ed30d417803314ff3fe593ebbfe`.
- Relecture indépendante terminée : aucun problème concret trouvé ; plafond partagé, rotation, filtrage des
  sources, indépendance des préférences et isolation client confirmés statiquement.
- Rendu de l’aura et validation sur serveur dédié restent à effectuer.

## 0.3.5-dev — section clock

- Section de configuration du Clock Ticker renommée de `[reservoir]` vers `[clock]`, pour toutes les options.
  `blocks.enabled` inchangé ; aucune modification des identifiants d’objet ou des soldes sauvegardés.
- Configuration existante : renommer manuellement `[reservoir]` en `[clock]` avant lancement pour conserver
  les valeurs personnalisées ; pas de migration automatique de la configuration.
- README, spécification et tests manuels actualisés. Les sections ci-dessous décrivent les versions historiques.
- Build `gradlew.bat build --console=plain` réussi, code 0 : **77 tests, 0 échec, 0 erreur, 0 ignoré**.
  JAR `build/libs/temporal-0.3.5-dev.jar`. Vérification en jeu de la configuration restante.

## 0.3.4-dev — activation globale

- `blocks.enabled` et `reservoir.enabled`, booléens serveur indépendants, défaut `true`.
  Pas d’activation par tier, conformément au choix final ; recettes et objets conservés.
- Modules désactivés : pose, configuration et sources d’accélération bloquées ; récupération à la clé conservée.
- Clock Ticker désactivé : utilisation, gain et crédit initial bloqués ; effets prépayés annulés et remboursés
  au prochain début de tick de dimension, même quand la simulation est gelée. Soldes conservés.
- Premier délégué de relecture sans résultat (limite de tours) ; nouvelle relecture lancée.
- Build `gradlew.bat build --console=plain` réussi, code 0 : **77 tests, 11 suites, 0 échec, 0 erreur, 0 ignoré**.
  JAR `build/libs/temporal-0.3.4-dev.jar` : **109549 octets**,
  SHA-256 `09bf42cf5c224fef31610c136013f3a3749358c8ae953376342d0ecad389ae7a`.
  Parité des clés FR/EN vérifiée.
- Relecture indépendante finale : aucun problème trouvé dans les cinq fichiers concernés ; contrôles de
  désactivation, récupération et remboursement avant contrôle de gel confirmés statiquement.
- Scénarios de désactivation en jeu non exécutés.

## 0.3.3-dev — rayon initial zéro

- Les cinq tiers démarrent à rayon 0 (bloc porteur uniquement) ; vitesse initiale 100 % bornée au plafond.
  Les modules existants conservent leurs réglages ; plafonds de portée inchangés.
- Build `gradlew.bat build --console=plain` réussi, code 0 : **77 tests, 0 échec, 0 erreur, 0 ignoré**.
  JAR `build/libs/temporal-0.3.3-dev.jar`. Pose et affichage en jeu restent à vérifier.

## 0.3.2-dev — interface à enregistrement automatique

- Boutons Appliquer/Retirer supprimés, panneau raccourci ; retrait à la clé accroupi conservé.
- Réglages valides regroupés après 4 ticks client, sans fermeture. Dernière valeur valide transmise dès
  la fermeture (croix/Échap ou remplacement d’écran), sans double envoi ; valeurs invalides jamais envoyées.
- Afficher/Masquer la zone conserve son effet immédiat et transmet aussi les réglages valides en attente.
- Nouveau module pur `ModuleAutoSave` : tests de regroupement, absence d’envoi sans changement,
  fermeture immédiate/idempotente, saisie invalide et retour à la valeur sauvegardée.
- Contrôles serveur existants inchangés : propriétaire, outil, portée, identité, porteur et plafonds.
- Build `gradlew.bat build --console=plain` réussi, code de sortie 0 : **77 tests, 11 suites,
  0 échec, 0 erreur, 0 ignoré**.
  JAR `build/libs/temporal-0.3.2-dev.jar` : **108793 octets**,
  SHA-256 `69e783d001521bfab8c53a63b36b3ed56bc7d4bbc1e13fedf14072efe4038c35`.
- Essais GUI et effets de zone en jeu restent à effectuer.

## 0.3.1-dev — nouveaux plafonds et ergonomie

- Plafonds rayon/vitesse : T1 1/400 %, T2 2/1800 %, T3 3/4200 %, T4 5/10240 %, T5 8/32000 %.
  Sélection dès zéro ; zéro désactive la source sans geler le bloc vanilla. Pose à **100 %** pour tous les tiers,
  bornée au plafond serveur si inférieur ; portée initiale = plafond du tier. Anciens modules non réinitialisés.
- Défauts safety : 20480 ticks supplémentaires, 131072 positions scannées, 128000 % combinés.
  Limite technique relevée à 128000 % ; codec de sauvegarde et contrôles serveur acceptent les vitesses dès zéro.
- Clé : accroupissement + clic droit réutilise le retrait validé serveur, sans interface, avec restitution de l’objet.
- Interface : sliders + saisie précise synchronisés, bordure du tier, croix ; invalidité bloque Appliquer,
  valeurs en attente conservées au redimensionnement. Fermer n’applique pas.
- Zone : contour conservé et six faces à 24/255 d’opacité (~9 %), pipeline vanilla translucide double face,
  test de profondeur sans écriture de profondeur. Zone toujours privée au client demandeur.
- Compilation Java initiale réussie. Premier build : 72 tests, un échec dans une assertion ancienne du plafond
  technique (64000 % attendu), mise à jour vers 128000 %.
- Build final `gradlew.bat build --console=plain` : **réussi**, code de sortie 0 ;
  **72 tests, 10 suites, 0 échec, 0 erreur, 0 ignoré**.
  JAR `build/libs/temporal-0.3.1-dev.jar` : **106822 octets**,
  SHA-256 `67c0a15d629a8c449fa9aedd0f97ecc54d40c992a4a0f3f498ee00f209371f82`.
- Relecture indépendante du code : aucun problème bloquant trouvé ; ne remplace pas un essai en jeu.
- Contrôle statique complémentaire : cinq plafonds exacts, nouveaux défauts safety, vitesse à la pose bornée,
  23 JSON valides et parité FR/EN incluant le bouton Fermer.
- Essais en jeu, GUI réelle, retrait des deux mains et rendu translucide restent à effectuer.

## 0.3.0-dev — modules sur face, cinq tiers et Clock Ticker

- Remplacement des nouvelles sources par des attaches sauvegardées par dimension, sans remplacer le bloc
  porteur ni son Block Entity ; centre de zone = porteur, rayon 0..16, un module par bloc, 256 par dimension.
- Cinq tiers numérotés ; plafonds par défaut 1/200 %, 2/400 %, 4/800 %, 8/1600 %, 16/3200 %.
  Couleurs distinctes et marqueurs T1…T5 ; interface à la clé, contrôle serveur des demandes, zone privée au client.
- Tier 1 : recette inchangée. Tiers suivants : quatre modules inférieurs, quatre matériaux et une redstone.
- Nom/ID principaux : **Clock Ticker**, `temporal:clock_ticker` ; ancien ID de cet objet aliasé vers le nouveau.
  Compte personnel, gain, crédit de départ et facturation inchangés.
- Anciens accélérateurs basic/advanced/elite supprimés intégralement à la demande utilisateur : aucune inscription
  de bloc/Block Entity, aucun objet/alias/ressource/recette/tag restant. Rupture de sauvegarde volontaire pour ces blocs.
- Relecture statique indépendante : correction du codec de sauvegarde des tiers 4/5 (borne partagée avec les règles).
  Protection piston étendue à la liste des blocs détruits, pas uniquement déplacés.
- Limite connue non résolue : suppression sans drops puis remplacement par le même type entre deux contrôles
  peut conserver l’attache ; aucune interception exhaustive de tous les chemins `setBlock` n’a été ajoutée.
- Quatre tests des règles de module ajoutés : cinq tiers/couleurs, rayon zéro/volume maximal,
  bornes techniques et plafonds serveur. Les codecs de monde et migrations d’alias nécessitent encore un essai réel.
- Contrôle statique : **23 JSON valides**, modèles/textures référencés présents, clés FR/EN identiques,
  aucune ressource d’ancien accélérateur ; vérification de quatre ingrédients du tier inférieur dans chaque recette T2…T5.
- Première compilation : erreur `PacketDistributor.sendToServer` corrigée avec `ClientPacketDistributor` pour cette API.
  Compilation intermédiaire réussie, avant derniers changements de registre et suppression des blocs.
- Compilation finale `gradlew.bat clean build --console=plain` : **réussie**, code de sortie 0.
  **69 tests, 10 suites, 0 échec, 0 erreur, 0 ignoré**.
  JAR `build/libs/temporal-0.3.0-dev.jar` : **104364 octets**,
  SHA-256 `d85af006af4b8671d66809ca01fee33e6ac904615f6916d3a0be901445b8b6a0`.
- Aucun test en jeu ni serveur dédié lancé, aucun rendu visuel validé.

## 0.2.4-dev — crédit de départ unique par personnage

- `reservoir.initialBalanceTicks` : 0 par défaut, entier 0..2147483647, crédit plafonné à la capacité.
- Au premier login sans marqueur : compléter le solde jusqu’au montant configuré, pas l’ajouter.
  Fonctionne sans objet porté ; l’objet accède ensuite au même compte. Aucune réserve protégée : tout est dépensable.
- Marqueur persistant `initial_credit_applied`, également posé pour un crédit de zéro.
  Sérialisation avec le compte et conservation via `copyOnDeath` ; aucun nouveau crédit à la reconnexion,
  mort, changement de dimension, réception d’objet ou hausse ultérieure du réglage.
- Migration : ancien format `{ticks: int}` accepté, marqueur absent = crédit initial encore à appliquer une seule fois.
  Un ancien solde supérieur au montant configuré est conservé, sous réserve de capacité.
- Huit tests de règles et quatre tests de codec ajoutés : solde initial, consommation jusqu’à zéro, rechargement,
  clonage par sérialisation, migration, défaut zéro, capacité et borne 32 bits.
- Relecture ciblée indépendante : aucune anomalie concrète dans le compte, son codec, l’attachement et le hook de login.
- Première compilation du mod réussie ; tests de codec initialement non compilables car les bibliothèques
  Mojang/Gson n’étaient pas dans le classpath des tests. Ajout des mêmes versions que le jeu en dépendances
  de test uniquement (DataFixerUpper 9.0.19, Gson 2.13.2), sans ajout au JAR ni au classpath de production.
- `gradlew.bat clean build --console=plain` : succès ; **65 tests**, 0 échec, 0 erreur, 0 ignoré (9 suites).
- JAR : `build/libs/temporal-0.2.4-dev.jar`, **68 853 octets**.
- SHA-256 : `6edc85a134fca148e5bb149bd0dc6d3892acabff29292ca57cbdafb96c31befb`.
- Aucun essai en jeu effectué ; le cycle réel de connexion/mort/migration reste à valider manuellement.

## 0.2.3-dev — multiplicateur sur les faces

- Correction de l’interprétation de l’affichage : plus de name-tag flottant au-dessus de la cible.
  Texte directement posé sur les six faces, au centre de chaque surface, orientation fixe (pas de billboard).
- Faces issues de la boîte englobante de la forme de sélection du bloc ; fallback au cube pour une forme vide.
  Les modèles non cubiques ne reçoivent pas de projection sur chaque polygone de leur maillage animé.
- Déport de surface de 0,003 bloc contre le z-fighting, taille adaptée à chaque face, texte et fond avec test de profondeur.
  Seules les faces tournées vers la caméra sont soumises ; pas de texte inversé vu de l’intérieur.
  Un bloc posé au-dessus masque seulement la face supérieure, sans masquer les faces latérales.
- Réseau, contrôles, durée et facturation inchangés. Rendu client via extraction/soumission de texte standard.
- Huit tests de géométrie ajoutés : six normales, positions, faces latérales à mi-hauteur,
  rotations vers l’extérieur, culling, formes non cubiques, taille et surfaces dégénérées.
- `gradlew.bat clean build --console=plain` : **BUILD SUCCESSFUL**, **53 tests**, 0 échec, 0 erreur, 0 ignoré.
- JAR : `build/libs/temporal-0.2.3-dev.jar` (**66 926 octets**), géométrie et métadonnées 0.2.3-dev vérifiées.
  SHA-256 : `ffce0514385412ba6cc4331f1a78446140b5af0cde7b531aa28d73ae7b68e498`.
- Aucun essai visuel en jeu effectué pour cette correction. Matrices finales, lisibilité sur textures,
  occlusion entre blocs empilés et modèles non cubiques restent à valider en jeu.

## 0.2.2-dev — durée prépayée et affichage au-dessus de la cible (historique, rendu remplacé en 0.2.3)

- Accroupissement + clic droit uniquement ; aucun geste d’arrêt. Durée de 30 secondes par défaut,
  configurable via `reservoir.effectDurationSeconds` (1..3600).
- Paiement anticipé durée × multiplicateur total. Le temps non consommé est crédité avant comparaison
  avec le nouveau coût ; refus atomique si le solde ne suffit pas. Au plafond : aucun changement ni débit.
- Les effets prépayés ne dépendent plus d’un solde positif. Nettoyage anticipé : remboursement une seule fois,
  plafonné à la capacité. Clone : priorité HIGH, avant la copie d’attachments NeoForge à priorité NORMAL.
- Infobulle réduite au temps sauvegardé en s / min / h. Suppression des messages d’activation en barre d’action.
- Affichage client dans le monde, ancré à la cible : extraction `ExtractLevelRenderStateEvent`,
  soumission `SubmitCustomGeometryEvent`, name-tag vanilla avec occlusion, portée de 32 blocs.
  Cache lié à l’instance de monde client ; instantanés réseau bornés à 256 cibles, sans solde personnel.
  Point d’entrée client séparé et limité à `Dist.CLIENT`.
- Accumulation existante par événement joueur, sans filtre de dimension : inventaire/barre rapide/main secondaire,
  un gain par personnage, pas par objet.
- Contrôles statiques : **22 JSON valides**, FR/EN identiques au générateur, aucune clé de traduction manquante.
- Sources Minecraft/NeoForge vérifiées : `ServerLevel.tickTime()` n’avance que pendant une simulation ;
  `PlayerList.remove()` émet la déconnexion avant la sauvegarde ; copie des attachments au clone à priorité NORMAL.
- Relecture statique effectuée : nettoyage de possession séparé du décompte pendant `/tick freeze`,
  sans charger de chunk ni avancer la durée. Connexion tardive : instantané envoyé aussi pendant le gel.
  L’API dépréciée `hasChunkAt` a été remplacée par une consultation de chunk sans chargement.
- Limite préexistante conservée : culture détruite puis replantée à l’identique entre deux contrôles non détectée.
  Aucun changement d’identité de block entity n’est concerné par cette limite ; les changements AGE restent valides.
- Compilation finale : `gradlew.bat clean build --console=plain` — **BUILD SUCCESSFUL**.
  Aucun avertissement Java de dépréciation dans cette compilation finale.
- **45 tests**, 0 échec, 0 erreur, 0 ignoré (règles pures). Quatorze tests ajoutés pour durées, remboursements,
  comparaison atomique, plafond, débordements, format humain et bornes de configuration.
- JAR : `build/libs/temporal-0.2.2-dev.jar` (**63 059 octets**).
  SHA-256 : `af45fcd137cb48fd3f0b4efcb3e6a8267a48f563006a7abe0440837783c22f7f`.
  Métadonnées 0.2.2-dev, nouvelles classes et 22 JSON vérifiés dans l’archive.
- Aucun essai en jeu ou serveur dédié effectué. Le rendu, les transitions de dimension, les remboursements
  sur mort/déconnexion et les instantanés multijoueurs restent à vérifier selon TESTS_MANUELS section 1b.
  Un crash peut perdre le temps restant d’un effet non sauvegardé.

## 0.2.1-dev — réserve unique par personnage (historique, facturation remplacée en 0.2.2)

- Solde déplacé dans un attachment NeoForge sérialisé `temporal:time_account`, conservé à la mort.
- Un seul gain par personnage portant au moins un objet : inventaire/barre rapide (36 slots) ou main secondaire.
  Le gain ne dépend plus du nombre d’objets ; aucun gain sans objet porté, hors ligne ou pendant un gel.
- Plus de solde ou de cache autoritaire sur l’objet ; échange d’objet sans transfert de temps.
  Les composants des anciens objets 0.2.0 sont ignorés, pas importés.
- Toutes les cibles d’un personnage débitent le même compte et sont contrôlables avec n’importe lequel de ses objets.
  Retirer un objet conserve les effets si un autre est porté ; épuiser le compte révoque toutes ses cibles.
- Synchronisation réservée au propriétaire, regroupée après les dépenses au plus une fois par tick de dimension.
- Infobulle fondée sur le compte du personnage qui consulte l’objet ; surcharge vanilla dépréciée supprimée.
- Huit tests purs ajoutés : cadence, absence d’objet, reprise, débit partagé, indépendance des comptes,
  capacité/débordement, regroupement de synchronisation et rechargement sans gain hors ligne.
- Ressources : **22 JSON valides**, traductions FR/EN identiques à celles du générateur.
- `gradlew.bat clean build --console=plain` sous Java 25 : **BUILD SUCCESSFUL**.
- **31 tests**, 0 échec, 0 erreur, 0 ignoré (règles pures uniquement).
- JAR : `build/libs/temporal-0.2.1-dev.jar` (**50 075 octets**).
- SHA-256 : `c5f99d860dac4df38f47cbb15cb0b80d8879ff6ea4c084a865e02a6aa011ff6d`.
- Relecture statique terminée : aucun défaut actionnable confirmé. Avis consultatif uniquement.
  Les sources NeoForge de la version ciblée ont aussi été inspectées : copie par sérialisation/désérialisation
  pour `copyOnDeath`, synchronisation explicite disponible pour les attachments mutables.
- Aucun test en jeu ni serveur dédié effectué pour cette version. Sauvegarde/rechargement réel de l’attachment,
  mort/clone, changement de dimension, réseau limité au propriétaire et éligibilité inventaire/main secondaire
  restent à vérifier par intégration (TESTS_MANUELS section 1b).

## 0.2.0-dev — première implémentation du réservoir (historique, stockage remplacé en 0.2.1)

- Objet, recette, texture et traductions FR/EN ajoutés.
- Réserve persistante via `minecraft:custom_data`, calcul 32 bits borné sans débordement.
- Cibles et paliers indépendants, effets limités à la session, propriétaire et exemplaire d’objet contrôlés.
- Facturation des appels réellement effectués au-delà de la couverture gratuite des blocs ; budgets partagés.
- Contrôles : clic droit avant l’interface de bloc, action « S’accroupir » + clic droit pour arrêter.
  Aucune touche Maj en dur ; l’infobulle utilise `Component.keybind("key.sneak")`.
- Choix provisoires documentés dans README/SPEC ; scénarios d’intégration dans TESTS_MANUELS section 1b.
- Première compilation : ancien appel `displayClientMessage` absent en 26.1.2, remplacé par `sendOverlayMessage`.
- Relecture statique : deux cas de révocation tardive détectés ; nettoyage indépendant des budgets et
  événements de cycle de vie ajoutés. Limite du retrait/retour de l’objet entre sondages documentée.
- Contrôle des ressources : **22 JSON valides**, paramètre de touche d’accroupissement présent en FR/EN,
  structure et CRC du PNG de l’objet valides.
- Deuxième correction d’API : `ChunkPos` est un record, accès via `x()` / `z()` dans le gestionnaire de déchargement.
- Relecture ciblée des corrections de cycle de vie terminée : aucun nouveau défaut actionnable identifié.
  Avis statique uniquement, ne remplace ni la compilation ni les essais en jeu.
- `gradlew.bat build --no-daemon --console=plain` : **BUILD SUCCESSFUL**.
- **23 tests**, 0 échec et 0 erreur (règles pures, pas intégration Minecraft).
- Avertissement : surcharge vanilla `appendHoverText` dépréciée, encore disponible sur cette cible.
- JAR : `build/libs/temporal-0.2.0-dev.jar` (47 811 octets).
- SHA-256 : `05022d9652eb8899a405c1a908319b02354ec3c00b6cc4704547a8054def9c13`.
- Aucun essai en jeu de cette version effectué ; suivre TESTS_MANUELS section 1b,
  notamment réaffectation de l’action d’accroupissement et serveur dédié.

## 0.1.2-dev — pourcentages, rayons et capacité 32 bits

- Vitesses de blocs en pourcentages totaux ; cumul additif, plafond par défaut 32 000 %, absolu 64 000 %.
- Pourcentages non multiples de 100 : répartition déterministe des ticks machines sur 100 ticks de jeu ;
  fréquence moyenne des cultures ajustée dans les mêmes unités.
- Rayon 1..16, cube maximal 33×33×33 ; budget de scan par défaut porté à 65 536 positions.
- Capacité du réservoir : réglage `IntValue`, défaut **51 840 000 ticks** (30 jours), borne supérieure
  **2 147 483 647 ticks**. Un mois est uniquement la capacité maximale par défaut, pas la borne du réglage.
- Paliers du futur objet limités aux puissances de deux de 2 à 1 024, plafond configuré 256 par défaut.
- Coût futur fixe 1:1 par tick supplémentaire exécuté ; ancien réglage de coût supprimé.
- Migration des anciennes clés et conservation des valeurs valides existantes documentées dans le README.

- `gradlew.bat build --no-daemon --console=plain` : **BUILD SUCCESSFUL**.
- **19 tests**, 0 échec et 0 erreur ; calcul fractionnaire, fréquences cultures, plafonds absolus,
  débordements, paliers et constantes de capacité couverts.
- JAR : `build/libs/temporal-0.1.2-dev.jar` (33 153 octets).
- SHA-256 : `d3294216aa798cc2ec430ab5688cbf93362e3ee2aac928158622f729bfc49bf6`.
- Relecture statique terminée : aucun défaut actionnable identifié. Pourcentages fractionnaires,
  plafonds, rayons, capacité 32 bits et validation des paliers cohérents avec les règles confirmées.
  Le chargement/correction TOML reste à vérifier en jeu : les tests actuels portent sur les règles pures.
Pas de nouvelle validation en jeu. L’objet réservoir reste non implémenté.
Voir [TESTS_MANUELS.md](TESTS_MANUELS.md), sections 3, 5 et 6.

## 0.1.1-dev — historique du cumul additif

### Changement demandé

Les multiplicateurs totaux des blocs couvrant une même cible s’additionnent :
×2 + ×2 = ×4, ×8 + ×8 = ×16, ×2 + ×4 = ×6. Le tick vanilla est compté une seule fois.
Le réglage provisoire `overlapPolicy` est supprimé. Le nouveau plafond
`safety.maxCombinedMultiplier` vaut 1 024 par défaut et s’applique aussi à un bloc seul.
Les budgets globaux restent actifs ; sous saturation du scan, certaines contributions peuvent manquer à un tick donné.

### Validation automatique et relecture

- `gradlew.bat build --no-daemon --console=plain` : **BUILD SUCCESSFUL**.
- **15 tests**, 0 échec et 0 erreur.
- JAR : `build/libs/temporal-0.1.1-dev.jar` (31 823 octets).
- SHA-256 : `eb373ada1c4f83473acfb7158958c1a2f00f92e524b065865b98252505b0d2c6`.
- Relecture statique terminée : aucun bug actionnable identifié. Tick normal unique, plafond sur
  bloc seul et cumul, protection contre le débordement et multiplicateur commun machines/cultures confirmés
  par inspection. Aucun lancement en jeu effectué lors de cette relecture.

Les nouveaux tests couvrent les trois exemples demandés, le démarrage à zéro,
le tick normal unique, les cultures, les plafonds, les budgets, le débordement entier
et l’indépendance à l’ordre/regroupement des sources.

### Vérification en jeu à refaire

Le nouveau cumul n’a pas encore été testé en jeu. Suivre surtout les sections 5 et 6 de
[TESTS_MANUELS.md](TESTS_MANUELS.md). Remplacer l’ancien JAR, ne pas charger les deux versions ensemble.

## 0.1.0-dev — historique de la première implémentation

- Compilation finale : **BUILD SUCCESSFUL**, 11 tests, 0 échec et 0 erreur.
- Commande : `gradlew.bat build --no-daemon --console=plain`.
- 19 fichiers JSON parsés ; présence des ressources requises pour les trois tiers contrôlée.
- Structure PNG et CRC des trois textures contrôlés.
- Classes des blocs/moteur, métadonnées et textures retrouvées dans le JAR.
- Une relecture avait détecté l’arrêt prématuré sur changement d’âge/propriété de bloc. Corrigé :
  comparaison du bloc, maintien de l’identité de block entity et relecture de l’état/ticker à chaque appel.
- L’utilisateur a déclaré les tests en jeu concluants, sans avoir testé avec les autres mods.
  Le détail des scénarios, le type de serveur et les comptages n’ont pas été précisés.
- La règle historique « effet le plus fort uniquement » est remplacée en 0.1.1-dev.

## Portée et limitations

- Les tests unitaires portent sur les règles pures, pas sur l’intégration complète du moteur dans Minecraft.
- La relecture statique est consultative et ne remplace pas un lancement en jeu.
- Compatibilité des machines tierces non testée ; un ticker peut dépendre d’un planificateur externe,
  charger des chunks ou prendre un temps arbitraire.
- Budgets partagés : vitesse nominale non garantie sous saturation du scan ou des appels supplémentaires.
- Les appels directs aux tickers ne passent pas par l’instrumentation/profilage vanilla des block entities.
- Les cultures prises en charge dérivent de `CropBlock` ; autres familles de plantes non prises en charge à cette étape.
- Réserve personnelle implémentée en 0.2.1-dev, non encore validée en jeu ; effets/paliers temporaires non sauvegardés.
- Affichages client avancés (particules/zones) non implémentés ; infobulle et messages du réservoir disponibles.
