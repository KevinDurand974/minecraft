# Friendly Enchanting Library — design

Date : 2026-12-01 · Cible : Minecraft 26.1.2, NeoForge 26.1.2.126 (Java 25)

## Intention

Un bloc de rangement « confort » pour les livres enchantés. On y dépose tous ses
livres (bonus comme malédictions), ils sont fondus en une réserve de points par
enchantement, et on peut recomposer à tout moment un livre portant plusieurs
enchantements, gratuitement. Le nom dit l'esprit : aucune friction, aucun coût,
mais aucune triche non plus — le mod respecte les règles du jeu (niveau max,
incompatibilités) telles que le jeu *et les autres mods* les définissent.

## Objectifs

- Stocker n'importe quel enchantement présent dans le registre (vanilla, Overenchant,
  autres mods, datapacks), malédictions comprises.
- Stocker en **points** : niveau N vaut `2^(N-1)` points (I=1, II=2, III=4, IV=8, V=16…),
  la règle de l'enclume (deux II = un III).
- Composer un livre multi-enchantements depuis la réserve et le récupérer.
- Respecter les restrictions du jeu **sans rien coder en dur** (voir Contraintes).

## Non-objectifs

- Pas de coût (ni XP, ni livre vierge, ni lapis).
- Pas d'enchantement direct d'outils/armures : la sortie est toujours un livre.
- Pas de dépassement du niveau max de l'enchantement.
- Pas d'extraction automatique (l'entrée automatique est autorisée, voir plus bas).

## Anti-objectifs (échec même si « ça marche »)

- Duplication de points ou de livres (multijoueur, désynchronisation, casse du bloc).
- Perte de la réserve (casse du bloc, explosion, mod d'enchantement retiré).
- Une règle d'incompatibilité ou un niveau max codé en dur qui contredit un mod/datapack.

## Contraintes

- **Niveau max** = `enchantment.value().getMaxLevel()` lu sur l'enchantement enregistré.
  Si un mod pousse Sharpness à VIII, la librairie autorise VIII.
- **Compatibilité** = méthode vanilla `Enchantment.areCompatible(Holder, Holder)` (lit les
  `exclusive_set` data-driven ; suit aussi tout mod qui la modifie par mixin). Un
  enchantement est sélectionnable seulement s'il est compatible avec *chacun* des
  enchantements déjà sur le livre en cours.
- Conventions du repo : nouveau dossier `Friendly Enchanting Library/` calqué sur
  `Temporal Acceleration/` (ModDevGradle 2.0.148, même gradle.properties, lang
  `en_us` + `fr_fr`, README, tests unitaires + gameTests).
- Mod id proposé : `friendly_enchanting_library`, package `dev.friendlylibrary`.

## Approches considérées

- **A — Tout côté serveur + paquets dédiés (retenue).** Réserve dans la BlockEntity,
  sélection en cours dans le Menu côté serveur, chaque clic = paquet C2S désignant
  l'enchantement **par son id** ; le serveur valide et recalcule le livre de sortie ;
  la réserve est envoyée au client par paquet S2C. Même schéma que
  `Temporal Acceleration/.../network/ControllerPackets.java`. Sûr en multijoueur,
  pas de duplication.
- **B — `clickMenuButton` vanilla.** Moins de réseau, mais un clic n'est qu'un index :
  la liste peut se décaler si un autre joueur dépose pendant ce temps. La réserve
  doit de toute façon passer par un paquet. Gain faible, rejetée.
- **C — Sélection uniquement côté client, « fabriquer » à la fin.** Aperçu de sortie
  faux ou exploitable. Rejetée.

## Comportement décidé (avec l'utilisateur)

### Recette
Shaped, 8 `minecraft:bookshelf` autour d'1 `minecraft:netherite_ingot` → 1 librairie.

### Dépôt
- Un slot d'entrée. Tout item portant un composant `stored_enchantments` non vide
  (livre enchanté) est accepté ; il est **décomposé** (chaque enchantement crédite
  `2^(N-1)` points sur sa ligne) puis consommé. Ex. Sharpness III + Unbreaking II →
  +4 Sharpness, +2 Unbreaking.
- Tout autre item est refusé par le slot.

### Composition (sélection en cours)
1. Clic gauche sur une ligne : ajoute l'enchantement au livre en cours au niveau I,
   ou monte son niveau de 1.
2. Clic droit : baisse de 1 ; à 0 l'enchantement est retiré du livre.
3. Un niveau N n'est atteignable que si `2^(N-1) ≤ points` de la ligne **et**
   `N ≤ niveau max` de l'enchantement.
4. Les lignes incompatibles avec un enchantement déjà sur le livre sont grisées et
   non cliquables.
5. Dès qu'au moins un enchantement est choisi, le slot de sortie montre un livre
   enchanté portant exactement la sélection. **Aucun livre vierge requis.**
6. Rien n'est débité tant que le livre n'est pas pris.
7. **Prise du livre** (clic ou shift-clic) : débit des points (`2^(N-1)` par
   enchantement), sélection vidée.

### Pénalité d'enclume des livres produits
Pénalité fixe, calculée à partir des enchantements du livre (pas d'historique stocké) :
comme si le livre avait été assemblé de façon optimale à l'enclume depuis des livres
niveau I. Avec `P` = somme des points du livre (`Σ 2^(N-1)`) et
`d = ceil(log2(P))` passages d'enclume, `repair_cost = 2^d - 1` (progression vanilla
0, 1, 3, 7, 15, 31…).
Ex. : Mending I → P=1 → 0 · Sharpness III → P=4 → 3 · Sharpness V → P=16 → 15 ·
Sharpness V + Unbreaking III + Mending → P=21 → 31.

### Automatisation
Entrée automatique autorisée : hoppers/tuyaux peuvent insérer des livres enchantés
(capability item handler exposée sur le seul slot de dépôt, insertion seule, même
règle d'acceptation que le slot). Aucune extraction automatique.

### Interface (esquisse validée)
```
┌───────────────────────────────────────────┐
│ [Dépôt]   Sharpness   37 pts  [ IV ]  ▲   │
│           Unbreaking   6 pts  [ II ]      │
│           Silk Touch   2 pts  (grisé)     │
│           Curse of B.  1 pt   [ -  ]  ▼   │
│              ──►  [ Résultat ]            │
│  inventaire joueur                        │
└───────────────────────────────────────────┘
```
Chaque ligne : icône/nom de l'enchantement, points en réserve, niveau sélectionné.
Infobulle : niveau max atteignable avec la réserve.

### Persistance
- La réserve est sauvegardée dans la BlockEntity.
- Casser le bloc le fait tomber **avec sa réserve** (comme une shulker box), via un
  composant de données sur l'item ; reposé, la réserve revient.

## Choix laissés / faits par le builder (marqués « mon choix »)

- *Mon choix* — Réserve stockée en `long` par enchantement, addition saturante.
  Niveau sélectionnable plafonné à 63 en plus du max (au-delà, `2^(N-1)` déborde).
- *Mon choix* — Ordre de la liste : enchantements normaux par nom traduit, puis
  malédictions. Lignes à 0 point masquées.
- *Mon choix* — Enchantement inconnu au chargement (mod retiré) : la ligne est
  conservée par id dans la sauvegarde, masquée de l'interface, et réapparaît si le
  mod revient.
- *Mon choix* — Multijoueur : sélection propre à chaque joueur (dans son Menu). Si
  la réserve baisse sous une sélection (un autre joueur a pris un livre), la
  sélection est réduite au niveau encore payable ; à la prise, le serveur
  revérifie et refuse si ce n'est plus payable.
- *Mon choix* — Bloc : se mine à la hache comme une bibliothèque, dureté ~5,
  résistance aux explosions 1200 (comme la netherite) pour protéger la réserve.
  Infobulle de l'item : nombre d'enchantements et total de points stockés.
- **Décidé (utilisateur)** — Forme : celle de la table d'enchantement (socle 12/16
  de haut, aux couleurs de la netherite au lieu de l'obsidienne), surmontée d'une
  **mini bibliothèque fixe** (~6×6×6 px, texture d'étagère) à la place du livre animé.
  V1 = modèle JSON statique ; une version animée (flotte/tourne, BlockEntityRenderer)
  est une amélioration possible plus tard. Bloc non plein (`noOcclusion`, hitbox
  12/16 comme la table). Textures dérivées des textures vanilla (comme Metalmorph),
  item model 26.1 (`assets/<ns>/items/<name>.json`).
- Au builder : layout précis de l'écran, défilement, taille de la liste, son au dépôt.

## Tests attendus

- Unitaires : conversion niveau ↔ points, niveau max payable, débit, saturation,
  pénalité d'enclume.
- GameTests : dépôt par hopper, dépôt d'un livre multi-enchantements, refus d'incompatibles via le
  registre réel, prise du livre et débit, casse/repose conservant la réserve.
