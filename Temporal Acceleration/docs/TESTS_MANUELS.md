# Tests manuels — Temporal 0.6.2-dev

### Visuels protecteurs et animation

- Module : bouclier bien lisible, petit cadran barré centré, profondeur de modèle d’un pixel.
- Protecteur posé : socle seul solide/cliquable, deux boucliers opposés en orbite, sans borne centrale.
- Vérifier rotation fluide à plusieurs FPS, pause solo, frontière du cycle de 8 secondes à 20 TPS,
  retour de chunk/dimension, suppression du bloc et rechargement des ressources.
- Inventaire, deux mains, cadre et sol : socle avec deux boucliers en pose fixe, aucune texture manquante.
- Vérifier qu’un bloc adjacent ne perd pas de face derrière l’espace vide au-dessus du socle.


## Protection anti-accélération

1. Poser le module de protection sur un four : ni les zones accélératrices ni les Clock Ticker normales/créatives
   ne doivent accélérer ce four. Vérifier qu’il continue à fonctionner à vitesse normale.
2. Protéger un four déjà sous effet payé : annulation et remboursement du reliquat, aucun débit à une tentative refusée.
3. Retirer avec la wrench accroupi : exactement un module rendu, effet protecteur retiré ; refus pour un autre joueur.
4. Poser le protecteur bloc : zone initiale 3×3×3 ; configurer séparément X/Z et Y de 1 à 16, maximum 33×33×33.
   Vérifier les coins ±16 protégés, ±17 non protégés, y compris à cheval sur les coordonnées négatives/chunks.
   Vérifier autosave, saisie invalide/paquets forgés (0 ou 3 refusés), sliders, fermeture E/Échap/croix et aperçu de zone.
5. Tester les limites inclusives de la zone, chevauchements et retrait d’une seule protection parmi plusieurs.
6. Casser le bloc à la main ou à la pioche en bois : aucun objet rendu ; pioche en pierre/fer/diamant : un bloc.
   Wrench accroupi propriétaire : retrait immédiat et un seul bloc ; vérifier inventaire plein et mode créatif.
7. Redémarrer et changer de dimension : protections et propriétaires conservés ; chunks déchargés jamais forcés.
   Tester la casse créative, les explosions, /setblock, les pistons et la limite commune de 256 sources.
8. Désactiver modules/Clock Ticker dans la config : les protections ne doivent pas se transformer en accélérateurs.
   Le protecteur ne doit jamais recevoir de ticks supplémentaires ou accélérer les autres mods.

## Rayons indépendants X/Z et Y

- Poser chacun des six modules : H=0 / V=0 / vitesse 100 %.
- Régler H=2 / V=0 sur un tier adapté : zone **5×1×5**, aucun bloc au-dessus/dessous accéléré.
- Régler H=0 / V=3 : zone **1×7×1**, aucun voisin horizontal accéléré.
- Régler H=2 / V=1 : zone **5×3×5** ; contour et parois coïncident avec les cibles accélérées.
- Sliders, champs numériques, autosave et bouton de zone doivent respecter chaque axe indépendamment.
- Configurer plafonds H=1 / V=3 : le client et le serveur refusent H=2 sans limiter V à 1.
- Charger un monde précédent : ancien rayon 3 repris sur les deux axes, limité aux plafonds du tier.
  Les anciennes valeurs de config personnalisées doivent être copiées vers les deux nouvelles clés avant chargement.
- Vérifier les requêtes périmées/forgées et budgets de scan, sans chargement de chunks.


## Objets créatifs et désactivation

- Récupérer `temporal:creative_clock_ticker` et `temporal:creative_accelerator` dans l’onglet créatif.
  Aucune recette pour ces deux objets. Vérifier leurs noms en français et anglais et leurs modèles.
- Compte vide : la clock créative active plusieurs cibles, augmente leur vitesse et ne modifie pas le solde.
  Retirer l’objet, mourir, se déconnecter, changer de dimension ou décharger le chunk : aucun temps gratuit remboursé.
  Passer d’un effet payé à gratuit rembourse seulement le reliquat payé ; revenir au normal nécessite un paiement.
- Poser le module créatif : rayon 0 et vitesse 100 %. Ouvrir à la clé : plafonds 16 et 128000 %.
  Régler, fermer, rouvrir et redémarrer le serveur ; valeurs et identité créative conservées.
  Casser le porteur ou retirer le module : restitution du module créatif, jamais d’un Tier 5.
- Désactiver séparément `[creative] clockEnabled` et `modulesEnabled` : usage/pose/configuration/accélération
  concernés bloqués, variantes normales toujours fonctionnelles ; récupération des modules désactivés conservée.
  Tester aussi désactivation pendant un effet existant, puis réactivation. Les effets gratuits annulés ne créditent rien.
- Désactiver les interrupteurs globaux : aucune variante ne doit les contourner, même en mode créatif.
  Tous les objets concernés affichent « Désactivé » en rouge atténué, côté client connecté au serveur.
- Tester budgets de scan/ticks, blacklist, cibles désactivées et chunks déchargés : toujours respectés.


## Modèles et textures chrono-tech

- Examiner les neuf objets dans l’inventaire, au sol, en cadre et en première/troisième personne,
  mains principale et secondaire : fiole du Clock Ticker (2 pixels de modèle de profondeur, échelle réduite de 25 %), cadran suspendu,
  clé et sabliers des cinq tiers.
- Poser chaque tier sur chacune des six faces : modèle orienté vers l’extérieur, sans miroir ni
  enfoncement dans le bloc. Tester aussi les blocs non cubiques autorisés (dalle, coffre, four, culture).
- Vérifier l’identité entre objet et module posé : couleur, repères de tier centrés et sablier.
  Épaisseur d’un pixel de modèle ; taille d’environ 4,5×4,5 pixels de bloc sur une face entière (−25 %),
  réduite sur les faces étroites, sans masquer tout le bloc ni occuper une nouvelle case.
- Tester les six faces avec un bloc voisin, lumière faible/forte, changement de dimension et rechargement
  des ressources (F3+T) : pas de scintillement, texture manquante ou modèle périmé.
- Vérifier que l’aura, les parois translucides et les labels du Clock Ticker fonctionnent toujours.
- Comparer `tools/art-preview.png` (aperçu logiciel hors jeu) avec le rendu réel, notamment l’éclairage,
  les textures UV et les rotations dans les deux mains. L’aperçu seul ne valide pas le rendu Minecraft.


## Blacklist par défaut

- Avec une configuration serveur neuve, `targets.blacklist` contient `minecraft:dirt` et `minecraft:grass_block`.
  Vérifier qu’aucun de ces blocs n’est accéléré par un module ou le Clock Ticker.
- Dans une ancienne configuration, renommer `targets.excludedBlocks` en `targets.blacklist` en gardant
  les entrées personnalisées. Ajouter les deux identifiants manuellement si souhaité.
- Tester une liste mixte : bloc précis, `#minecraft:logs` et `examplemod:*`. Pour les tags et mods, choisir
  également une machine ou culture réellement accélérable : aucun tick supplémentaire, ni activation payante.
  Les blocs hors blacklist restent accélérables. La correspondance de mod ne doit pas inclure un namespace voisin.
- Créer un tag de blocs de datapack contenant une culture admissible ; la bloquer par `#namespace:tag`, puis
  modifier les membres et `/reload` : vérifier la nouvelle appartenance sans redémarrage.
- Tag/mod absent, doublons et liste vide ne doivent pas provoquer d’erreur. Les jokers partiels et tags mal formés
  doivent être refusés par la validation de configuration.


## Interface personnalisée

- Ouvrir chaque tier : cadre technique sombre, accents de sa couleur ; aucun bouton, slider ou fond de champ vanilla.
- Vérifier survol et focus au clavier, activation des boutons via clavier, fermeture via croix et Échap.
- Fermer avec E, puis réassigner la touche d’inventaire (par exemple I) et vérifier que seule la nouvelle touche
  ferme l’éditeur. Répéter avec un champ sélectionné et après modification : enregistrement valide conservé.
  Si la touche réassignée est une entrée consommée par le champ/slider, la saisie/navigation garde priorité.
- Aucun contour autour des sliders au survol/focus ; seul leur curseur est mis en évidence.
  La croix de fermeture est centrée horizontalement et verticalement, y compris aux différentes échelles GUI.
- Déplacer chaque slider à la souris puis au clavier ; curseur et valeur précise doivent rester synchronisés.
- Cliquer partout dans un champ (y compris bord/padding), saisir/sélectionner/copier-coller ; curseur de texte
  centré et contenu dans le cadre. Tester 0, maximum, champ vide et dépassement : invalide en rouge, non envoyé.
- Redimensionner l’écran, fermer immédiatement après saisie et rouvrir : valeurs valides conservées.
- Le bouton zone change immédiatement d’état visuel et conserve les règles de `showZones`.
- Vérifier que le slider au plafond 0 est inactif et visuellement atténué. Tester différentes échelles GUI.


## Aura de particules

- Avec `particles = true`, module à 100 % : aucune aura ; passer au-dessus : aura couleur du tier
  autour du bloc porteur, pas autour de toute sa zone. Vérifier les cinq couleurs.
- Activer le Clock Ticker : aura cyan ; expiration/retrait de l’effet : arrêt des nouvelles émissions.
- `particles = false` arrête les émissions ; les anciennes particules finissent naturellement.
  `showZones = false` et `showTargetSpeed = false` ne doivent pas couper les auras.
- Vérifier distance >32 blocs, pause, `/tick freeze`, désactivation serveur de chaque fonctionnalité,
  destruction du porteur, changement de dimension/déconnexion : aucune émission obsolète.
- Grouper de nombreux modules/cibles : budget partagé, alternance des sources et réglages de particules
  vanilla respectés ; aucune multiplication par la taille de zone. Vérifier le rendu sur blocs non cubiques.


## Activation globale

- Vérifier `blocks.enabled = true` et `clock.enabled = true` par défaut ; aucun `enabled` par tier.
- Avec `blocks.enabled = false`, tenter pose de chaque tier, ouverture de l’interface et envoi de réglages
  depuis une interface déjà ouverte : aucune pose/configuration/accélération. Les modules existants restent
  présents et récupérables avec accroupissement + clic droit à la clé. Clock Ticker indépendant.
- Avec `clock.enabled = false`, vérifier absence de gain, de crédit initial et d’activation du Clock Ticker.
  Solde précédent conservé. Basculer pendant un effet prépayé : annulation et remboursement du temps restant,
  disparition des labels ; refaire sous `/tick freeze`. Modules indépendants.
- Réactiver : modules et soldes précédents réutilisables ; aucun effet Clock Ticker annulé ne doit reprendre.
- Recettes et objets restent disponibles quel que soit le réglage ; chaîne des tiers inchangée.
- Configuration neuve : section `[clock]`. Configuration existante : renommer `[reservoir]` en `[clock]`
  avant lancement et vérifier conservation des valeurs personnalisées et du solde du personnage.


Minecraft **26.1.2**, NeoForge **26.1.2.126**. Utiliser `build/libs/temporal-0.6.2-dev.jar` après compilation,
retirer l’ancien JAR et sauvegarder les mondes. Client et serveur doivent avoir la même version.
Ces essais sont à effectuer en jeu ; les tests automatisés ne valident pas le rendu ni les interactions réelles.

## Modules : cinq tiers et aucune case supplémentaire

1. Obtenir `temporal:tier_1_accelerator` à `temporal:tier_5_accelerator` et `temporal:wrench`.
2. Vérifier les noms **Tier 1…Tier 5** en FR/EN, sans basic/advanced/elite, les icônes et recettes.
   Couleurs : orange, bleu, vert, violet, or ; chaque plaque indique également T1…T5.
3. Poser un module sur chacune des six faces d’un four dans des essais séparés.
   Le four doit rester un four ; son inventaire doit être conservé et aucune case adjacente occupée.
4. Vérifier la plaque sur la face choisie, y compris avec un bloc au-dessus du four.
   Vérifier face supérieure/inférieure, dalle, petite forme et face masquée par un voisin : pas de rendu à travers le voisin.
5. Refuser un second module sur le même bloc. Tester les mains principale/secondaire, survie/créatif,
   spectateur et mode aventure : aucune pose gratuite ou permission contournée.
6. Tester 256 modules par dimension ; la pose suivante doit être refusée sans consommer l’objet.

## Clé et réglages

1. Clic droit avec la clé sur le porteur : ouvrir l’interface sans ouvrir le four ni consommer la clé.
2. Régler rayon **0** : seul le four porteur doit accélérer, pas ses voisins.
3. Régler chaque rayon H et V jusqu’à son plafond du tier. La zone centrée mesure `(2H+1)×(2V+1)×(2H+1)`.
4. Vérifier plafonds par défaut : T1 1/400 %, T2 2/1800 %, T3 3/4200 %, T4 5/10240 %, T5 8/32000 %.
   Tout module nouvellement posé démarre à **H=0, V=0 et 100 %**, quel que soit le tier,
   sans accélération ; plafond serveur inférieur respecté. Les modules déjà posés conservent leurs réglages.
5. Tester sliders et saisie directe synchronisés dans les deux sens, champs vides, valeurs hors limites,
   enregistrement automatique après 4 ticks sans modification, sans fermeture de l’interface.
   Fermer par la croix/Échap immédiatement après une modification valide : réouvrir et vérifier sa sauvegarde.
   Vérifier bordure colorée et absence des boutons Appliquer/Retirer. Une saisie vide/hors limite n’est jamais
   appliquée ; la dernière valeur valide est conservée. Redimensionner pendant la saisie conserve les textes.
   Déplacer continuellement un slider : les envois sont regroupés ; arrêter envoie le réglage final.
6. Vérifier sélection de 0 % et sauvegarde/rechargement : aucune accélération, mais le four tourne normalement.
   100 % = désactivé ; 150 % = moyenne ×1,5 ; vitesse en pourcentage total, pas bonus.
7. Vérifier cumul de deux sources : 200 % + 400 % = 600 %, sous plafond et budgets partagés.
8. Modifier les plafonds serveur après arrêt : réglages existants bornés aux nouveaux plafonds.
9. Un autre joueur ne peut ni modifier ni retirer le module. S’éloigner avec l’interface ouverte,
   retirer la clé, casser/remplacer le porteur ou poser un autre module avant application : refuser les requêtes périmées.

## Affichage de zone local

1. Cliquer **Afficher la zone** : effet immédiat sans validation ni fermeture requise. Cliquer pendant un réglage
   de rayon en attente : la dernière valeur valide doit aussi être transmise. Fermer l’interface : contour et six parois très translucides de la couleur du tier
   autour de la zone réelle. Vérifier la visibilité depuis l’intérieur et l’extérieur, sans masquer les blocs.
2. Rayon 0 = 1×1×1 ; rayon 16 = **33×33×33**, pas 32×32×32.
3. Un second joueur ne doit pas voir la zone activée par le premier.
4. **Masquer la zone** retire le contour et les parois. Retrait du module, changement de dimension et déconnexion nettoient l’affichage.
5. `showZones = false` désactive les contours et parois. Vérifier lisibilité et occlusion des arêtes en jeu.

## Persistance, retrait et migration

1. Quitter/recharger le monde : modules, propriétaires, faces et réglages conservés, sans dupliquer les objets.
2. Décharger/recharger le chunk sans le forcer : pas de travail hors simulation, module retrouvé au retour.
3. **Accroupissement + clic droit avec la clé** : retirer immédiatement sans ouvrir l’interface, rendre un seul
   objet du bon tier, conserver le porteur et son inventaire. Tester deux mains, inventaire plein, spam clic,
   autre propriétaire et spectateur. Aucun bouton de retrait ne doit apparaître dans l’interface.
4. Casser le porteur en survie : rendre le module une seule fois ; tester explosion/remplacement et `/setblock`.
5. Tester pistons normaux/collants et porteurs voisins : déplacement d’un porteur équipé bloqué sans duplication.
6. Vérifier absence des anciens accélérateurs dans registres, recettes et ressources : leurs installations/piles
   ne sont volontairement pas migrées. Utiliser un nouveau monde de test ; aucun alias des anciens accélérateurs.
7. Vérifier les seules sections de tier `blocks.tier1` à `blocks.tier5` ; anciens réglages non lus.
8. Recettes : Tier 1 inchangé ; Tier 2…5 = quatre modules du tier précédent, quatre matériaux du tier et une redstone.
9. Limite connue à documenter : suppression sans drops puis remplacement par le même type dans le même tick
   peut conserver le module ; ne pas considérer cette séquence comme validée.

## Clock Ticker — non-régression

1. Obtenir `temporal:clock_ticker` : nom **Clock Ticker** en FR/EN. Vérifier que l’ancien ID
   `temporal:time_reservoir` se résout vers le nouvel objet et que les anciennes piles sont migrées au rechargement.
2. Infobulle : uniquement temps disponible, affiché en s/min/h. Même compte avec plusieurs objets.
3. Gain uniquement dans inventaire/barre rapide/main secondaire, vivant, connecté, non spectateur.
   Aucun gain coffre/sol/hors ligne ; gain identique Overworld/Nether/End et dimensions de mods.
4. Accroupissement configurable + clic droit sur four/culture : ×2 puis doublement jusqu’au plafond.
   Clic droit sans accroupissement ne démarre rien ; aucune commande d’arrêt.
5. Défaut 30 secondes ; ×2 coûte 60 secondes stockées. Après 10 secondes, passer à ×4 coûte
   `30×4 − 20×2 = 80 secondes` supplémentaires et remet la durée à 30 secondes.
6. Solde insuffisant : aucun débit ni changement d’effet. Au plafond : aucun débit ni reset de durée.
7. Vérifier expiration, retrait du dernier objet, déconnexion, mort, changement de dimension,
   remplacement/déchargement de cible : remboursement du reste une seule fois, plafonné à la capacité.
8. Multiplicateur sur les faces du porteur, jamais au-dessus ni en barre d’action. Vérifier lisibilité avec la plaque du module.
9. `clock.initialBalanceTicks = 1200` sur nouveau personnage : 1 minute une fois au premier login,
   même sans objet ; entièrement dépensable, jamais recréditée après reconnexion/mort/autre objet.
   Défaut zéro et migration d’un compte ancien non marqué : compléter une fois, ne pas additionner.
10. Sources gratuites + Clock Ticker : vitesse la plus forte, pas addition ; paiement prépayé inchangé.

## Sécurité, charge et rapport

- Serveur dédié : vérifier absence de chargement de classes client côté serveur et connexions à deux joueurs.
- Défauts safety : 20480 extra ticks, 131072 scans, 128000 % combinés. Vérifier sur configuration neuve ;
  une configuration existante doit être modifiée manuellement pour adopter ces valeurs.
- Quatre sources T5 à 32000 % atteignent 128000 % nominal sous réserve des budgets et de la simulation.
- Chunk non chargé, `/tick freeze`, `random_tick_speed = 0`, budgets de scan/travail zéro et saturation multi-zones.
- Machines vanilla d’abord, puis machines tierces : mesurer TPS/coût, aucun résultat automatique garanti.
- Vérifier exclusions de blocs, cultures mûres, retrait/replantation, absence d’accélération des entités/scheduled ticks.
- Conserver `logs/latest.log`, crash-reports éventuels, configuration, position, tier et étapes reproductibles.
