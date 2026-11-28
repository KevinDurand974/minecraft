# Mod d’accélération temporelle — spécification

## Statut et plateforme

Nom technique provisoire : Temporal Acceleration (`temporal`). Première cible : Minecraft Java **26.1.2**, NeoForge **26.1.2.126**.
Objectif ultérieur : versions 26.x pertinentes, avec des builds distincts si les API l’exigent ; aucun JAR universel garanti.
Inspirations fonctionnelles : Torcherino et Time in a Bottle ; code et ressources originaux.

Cinq modules sur face (Tier 1 à Tier 5), une clé de réglage et le moteur serveur sont implémentés. L’utilisateur a déclaré les premiers essais de 0.1.0-dev concluants,
sans autres mods. Les modifications ultérieures restent à tester en jeu : [procédure](TESTS_MANUELS.md).
**0.2.1-dev : réserve persistante unique par personnage, objets d’accès interchangeables et effets temporaires implémentés, à tester en jeu.**

## Protections anti-accélération

- Visuels validés : module-bouclier à cadran barré centré, épaisseur d’un pixel ; protecteur sur socle
  avec deux boucliers identiques en orbite opposée. Rotation sur 160 ticks avec interpolation par image,
  sans ticker serveur ni collision pour les boucliers. Socle seul cliquable/solide, sans occlusion du cube entier.
  Forme en inventaire : même socle et deux boucliers en pose fixe.

- Module passif fixé sur une face : protection du seul bloc porteur, zéro case supplémentaire.
  Une seule attache par bloc ; retrait propriétaire via accroupissement + clic droit à la wrench.
- Bloc protecteur avec Block Entity sans ticker : rayons indépendants X/Z et Y **1..16**,
  initialement 1/1 (3×3×3), maximum 16/16 (33×33×33), comme la limite technique des modules. Pas de vitesse à régler.
  Éditeur partagé avec les modules : saisie, sliders, autosave et zone locale immédiate.
- Protection prioritaire sur toutes les sources Temporal, normales et créatives ; activation Clock Ticker refusée,
  effets actifs annulés avec remboursement du temps restant. Les ticks normaux continuent inchangés.
- Persistance commune par dimension, propriétaire et UUID, nettoyage/retrait à la clé, pistons bloqués.
  Index de protection par chunks : au plus 256 sources × 9 références, sans expansion en positions.
  Recalculé au plus une fois par tick sauf modification ; bornes exactes et porteur vivant vérifiés à chaque résultat.
  Chunks absents jamais chargés pour déterminer la protection.
- Bloc récupérable avec pioche en pierre minimum ; retrait instantané propriétaire à la clé accroupi.
  La table de loot du bloc et le retour des modules sont distincts pour éviter les doublons.
- Recettes provisoires fer/redstone ; aucun changement aux recettes des accélérateurs ni aux objets créatifs.

## Variantes créatives

- Objets distincts, sans recette : `temporal:creative_clock_ticker`, `temporal:creative_accelerator`.
- Disponibles dans l’onglet créatif ; pas de restriction de mode pour un objet donné par un administrateur.
- Clock créative : coût nul, temps gratuit jamais remboursable, mêmes durées, multiplicateurs, cibles et protections.
  Un changement depuis une clock normale rembourse uniquement le reliquat réellement payé.
  Revenir au normal exige le paiement normal ; l’échec laisse l’effet précédent intact.
- Module créatif : variante interne 5, distincte des cinq tiers numérotés (0–4), sauvegardée et récupérée comme telle.
  Plafonds techniques rayon 16 / vitesse 128000 %, valeurs à la pose **0 / 100 %**.
- `[creative] clockEnabled` et `modulesEnabled`, défaut `true`, indépendants ; les options globales restent prioritaires.
  Désactiver annule les effets de la variante concernée, sans supprimer les modules ou objets sauvegardés.
- Infobulle « Désactivé » pour les objets concernés, rouge atténué `#BD7777`, configuration serveur synchronisée.
- Protocole réseau 5 : client et serveur doivent utiliser cette version du mod.

## Activation serveur

- `blocks.enabled` et `clock.enabled` : activation indépendante des modules et du Clock Ticker, défaut `true`.
- Pas de désactivation par tier : la chaîne de recettes des cinq tiers reste inchangée.
- Modules désactivés : pose, configuration et accélération bloquées ; sauvegarde et récupération à la clé conservées.
- Clock Ticker désactivé : utilisation, accumulation et crédit initial bloqués ; effets actifs annulés avec remboursement
  du temps restant. Solde existant conservé. La désactivation s’applique aussi aux effets déjà actifs.
- Objets et recettes restent enregistrés, sans suppression de contenu des mondes.

## Ressources visuelles

- Sept modèles d’objets en véritables éléments 3D, avec atlas originaux 64×64 et transformations GUI,
  main principale/secondaire, sol et cadre. Aucune modification des identifiants ou recettes.
- Clock Ticker : fiole arrondie cyan, bouchon, col doré et petit cadran suspendu ; profondeur totale
  de 2 pixels de modèle, échelle réduite de 25 % en inventaire, au sol, en cadre et dans les deux mains.
  Wrench inchangée :
  mâchoires métalliques, poignée nervurée et insert cyan. Modules : sabliers à repères de tier centrés,
  épaisseur totale d’un pixel de modèle (1/16), taille sur bloc entier d’environ 4,5×4,5 pixels de bloc.
  Tous les modules (Tier 1–5 et créatif) sont réduits de 25 %, posés comme dans les contextes d’objet.
- Les modules fixés affichent leur modèle d’objet sur la face choisie, dos aligné à la surface, géométrie
  proportionnellement réduite pour les faces étroites. Même ressource en inventaire et en monde ;
  pas de rendu de modèle dans la logique serveur. Réextraction des modèles après rechargement des ressources.
- La planche `tools/art-preview.png` est un aperçu logiciel, pas une preuve de rendu en jeu.

## Modules accélérateurs — règles retenues

- Remplacent la pose de nouveaux blocs dédiés : attachés à une face du bloc porteur, sans occuper de case supplémentaire.
- Le bloc porteur conserve son type, son Block Entity et son inventaire ; un module par bloc, au plus 256 par dimension.
- Clé : clic droit pour l’interface ; accroupissement + clic droit retire immédiatement le module avec restitution.
- Sliders et champs de saisie précise synchronisés ; enregistrement automatique des valeurs valides après
  4 ticks client sans modification. Saisie invalide ignorée ; fermeture par croix/Échap transmet la dernière
  valeur valide en attente. Aucun bouton Appliquer/Retirer ; bordure du tier conservée.
- Afficher/Masquer la zone agit immédiatement, sans fermer l’interface ; transmet aussi les réglages valides en attente.
- Réglages modifiables par le propriétaire uniquement ; serveur vérifie identité, portée, outil, permissions et plafonds.
- Sauvegarde par dimension ; suppression du porteur invalide l’attache, minage restitue le module ; piston bloqué.
  Limite : suppression sans drops puis remplacement par le même type entre deux contrôles peut conserver l’attache.
- Cinq tiers numérotés avec couleurs orange, bleu, vert, violet, or et indication T1…T5.
- Anciens accélérateurs intégralement supprimés, y compris alias : rupture volontaire avec leurs installations/piles.
- Tier 1 : recette inchangée. Chaque tier suivant demande quatre modules du tier précédent, quatre matériaux
  de son tier (fer/or/diamant/netherite) et une redstone au centre.

- Gratuits et continus ; aucune dépense de réserve de l’objet.
- Vitesse en **pourcentage total entier** : 100 % = ×1, 150 % = ×1,5 ; pas un pourcentage de bonus.
- Sources couvrant la même cible additionnées : 200 + 200 = 400 %, 800 + 800 = 1600 %, 200 + 400 = 600 %.
  Le tick normal est compté une seule fois, après le cumul. Une source à 0…100 % n’ajoute aucun tick :
  elle ne gèle pas et ne ralentit pas le tick vanilla.
- Plafond serveur `safety.maxCombinedSpeedPercent` : **128 000 % par défaut**, de 100 à **128 000 %**.
  Il s’applique aussi à une source seule. **128 000 % est la limite absolue codée en dur**, indépendante du nombre de sources.
- Rayons indépendants **Horizontal H (X/Z)** et **Vertical V (Y)**, chacun de **0 à 16**, bornés par tier.
  Zone centrée sur le porteur : `(2H+1) × (2V+1) × (2H+1)` ; 0/0 = **1×1×1**, 16/16 = **33×33×33**.
- Plafonds Tier 1 à Tier 5 H/V/vitesse : 1/1/400 %, 2/2/1800 %, 3/3/4200 %, 5/5/10240 %, 8/8/32000 %.
  Clés `blocks.tierN.horizontalRadius` et `verticalRadius`. Copier manuellement l’ancien `radius` personnalisé
  vers les deux clés avant mise à jour ; les modules sauvegardés migrent automatiquement leur ancien rayon vers H et V.
  Protocole réseau 5 : client et serveur de même version requis.
- À la pose : **vitesse 100 % pour tous les tiers**, bornée au plafond s’il est inférieur ; **rayons H=0 et V=0 pour tous les tiers** (bloc porteur uniquement).
  Vitesses sélectionnables de 0 au plafond. Les modules déjà posés conservent leur réglage, borné aux plafonds.
- Sections serveur `[blocks.tier1]` à `[blocks.tier5]` ; vitesses individuelles modifiables par pourcentage entier.
- Zone affichée par le bouton de la clé, uniquement sur le client demandeur, couleur du tier ; masquable.
  Contour et six parois translucides (~9 % d’opacité), visibles des deux côtés, test de profondeur conservé.
- Cibles actuelles : block entities avec ticker serveur et cultures dérivées de `CropBlock`.
- Les modules ne sont pas des blocs à ticker ; le porteur reste accélérable. Exclusions par identifiant de bloc configurables.
- Aucun chargement volontaire de chunk, aucune accélération hors ligne, des entités ou des scheduled ticks.
- Remplacement/retrait d’une cible : arrêt ; changements ordinaires de propriétés d’un même bloc : poursuite avec l’état courant.
- Machines : les pourcentages fractionnaires sont répartis sur 100 ticks de jeu sans arrondi au multiplicateur entier.
- Cultures : fréquence moyenne des appels ajoutés `(speedPercent - 100) / 100 × random_tick_speed / 4096`,
  sans prétendre reproduire la distribution binomiale exacte. Règle à zéro respectée.

## Clock Ticker — règles retenues

Nom affiché FR/EN : **Clock Ticker**, identifiant **`temporal:clock_ticker`**.
L’ancien ID `temporal:time_reservoir` devient un alias de migration ; le compte du personnage reste inchangé.

- **Une réserve par personnage**, commune à tous ses objets. Aucun temps stocké sur les objets : fabriquer,
  dupliquer ou recevoir un réservoir ne crédite rien. Un objet donné utilise le compte du destinataire.
  La progression appartient à **chaque cible**, pas globalement à l’objet.
- Compte non négatif en **entier signé 32 bits** ; limite technique **2 147 483 647 ticks**.
- `clock.capacityTicks` : **51 840 000 ticks par défaut**, soit **30 jours** à 20 TPS.
  La capacité est configurable de 1 à la limite technique 32 bits : un mois n’est **pas** la borne supérieure du réglage.
- `clock.initialBalanceTicks` : **0 par défaut**, de 0 à 2 147 483 647, borné à la capacité.
  Crédit de départ unique par personnage au premier login, sans exiger l’objet ; librement dépensable jusqu’à zéro.
  Marqueur persistant `initial_credit_applied`, y compris pour un crédit de 0 ; aucun nouveau crédit après
  reconnexion, mort, changement de dimension, réception d’objet ou changement ultérieur de configuration.
  Migration d’un ancien compte sans marqueur : compléter une seule fois jusqu’au montant initial, pas l’ajouter.
- Gain initial proposé conservé : 20 ticks stockés par 20 ticks de jeu éligibles. Une seconde normale = 20 ticks.
- Paliers : ×2, ×4, ×8, ×16, ×32, ×64, ×128, ×256, ×512, ×1024.
- `minMultiplier = 2`, `maxMultiplier = 256` par défaut ; seuls ces paliers sont valides ; maximum absolu **×1024**.
  Un couple inversé est ramené à un maximum effectif égal au minimum.
- **Paiement anticipé durée × multiplicateur total** : 30 secondes d’effet à ×2 coûtent 60 secondes stockées.
  Changer de vitesse remet la durée à 30 secondes et crédite `ancienne durée restante × ancien multiplicateur`.
  Seule la différence avec le nouveau prix est prélevée (ou remboursée si négative), sans dépasser la capacité.
  Si le solde + crédit est insuffisant, ni le compte ni l’ancien effet ne sont modifiés.
  Au plafond de vitesse, un clic supplémentaire ne remet pas la durée à zéro et ne facture rien.
- La capacité, le gain, les bornes de progression et `effectDurationSeconds` (30 par défaut, 1..3600) sont configurables.
- L’objet `temporal:clock_ticker` n’est pas empilable ; infobulle : uniquement temps sauvegardé en s / min / h.
  Le multiplicateur est affiché sur les six faces de la cible, orientation fixe, jamais flottant au-dessus
  ni dans la barre d’action. Pour les modèles non cubiques, les faces suivent la boîte englobante de la forme de sélection.
- Accumulation uniquement si au moins un réservoir se trouve dans les **36 emplacements d’inventaire/barre rapide
  ou en main secondaire**, sur un joueur vivant connecté non spectateur. Un seul gain par personnage, quel que soit
  le nombre d’exemplaires, toutes les 20 ticks de jeu éligibles consécutifs. Aucune accumulation hors ligne,
  dans un coffre, au sol ou pendant un gel. Sans objet porté, le solde est conservé mais ne monte pas.
  L’accumulation fonctionne dans toutes les dimensions, sans condition liée à l’Overworld.
- **S’accroupir + clic droit** : démarrer/doubler cette cible, sans commande d’arrêt. Action Minecraft reconfigurable,
  jamais une touche Maj codée en dur. Un personnage propriétaire par cible, contrôlable avec n’importe lequel de ses objets.
- Effets limités à 30 secondes de ticks simulés par défaut. Un compte vidé par le paiement n’arrête pas un effet prépayé.
  Retrait du dernier objet, déconnexion, mort, changement de dimension, remplacement/déchargement de la cible :
  arrêt anticipé et remboursement du temps non consommé, plafonné à la capacité.
  La réserve personnelle survit aux sauvegardes et à la mort, pas les effets ni les paliers des cibles.
  Attachment NeoForge `temporal:time_account`, synchronisé uniquement vers son propriétaire, au plus une fois
  par tick de dimension après les dépenses. Un crash peut perdre le reste d’un effet prépayé non sauvegardé.
- Les soldes des objets 0.2.0 ne sont pas importés, afin d’éviter le cumul/crédit multiple ; anciens composants ignorés.
- Blocs + objet : vitesse la plus forte ; le prix prépayé reste durée × multiplicateur, sans réduction liée aux blocs.
  Machine inactive, culture mûre, gamerule ou budget limitant les appels : la durée prépayée continue à s’écouler.
  Le plafond de vitesse des blocs ne limite pas le plafond propre à l’objet.
- Limite technique : 256 cibles actives d’objet par dimension. Ces positions consomment le budget de scan en premier.
  Nettoyage indépendant des budgets, au plus 256 contrôles par dimension avant un tick simulé, en plus du scan de zones.
  Événements de déconnexion, changement de dimension, remplacement du joueur et déchargement de chunk : révocation.
  Le retrait de l’objet est constaté par sondage : un aller-retour entièrement entre deux contrôles n’est pas détecté.
- Une culture replantée à l’identique entre deux passages ne peut pas être distinguée par le contrôle d’identité actuel.
- Recette et contrôles détaillés dans le README. Ces choix provisoires complètent les questions ouvertes,
  sans constituer une validation utilisateur de leur équilibrage.

## Configuration et sécurité

Configuration native TOML NeoForge, validée ; serveur propriétaire des règles, y compris en solo.
`temporal-server.toml` : SERVER synchronisé ; `temporal-client.toml` : CLIENT, préférences visuelles locales.
Indications de cible et contours locaux de zone implémentés ; préférence `showZones` respectée.
`particles` contrôle une aura locale client autour des porteurs de modules >100 % (couleur du tier)
et des cibles Clock Ticker non expirées (cyan). Indépendante des zones et des multiplicateurs affichés.
Rayon de visibilité 32 blocs, au plus 48 particules toutes les 4 ticks client ; rotation entre sources proches,
limiteur vanilla respecté, aucune émission en pause/gel ni pour une fonctionnalité désactivée.
Pas de balayage de la zone accélérée, pas de paquets de particules serveur ; les particules déjà émises finissent naturellement.

Budgets partagés par dimension et tick de jeu :
- ticks supplémentaires exécutés : **20 480 par défaut**, configurable de 0 à 65 536 ;
- positions de zones examinées : **131 072 par défaut**, configurable de 0 à 262 144.

Le budget de scan par défaut couvre une zone de rayon maximal (35 937 positions), pas nécessairement plusieurs.
Sous saturation, parcours progressif et contributions partielles ; vitesse nominale non garantie.
Ces limites réduisent le risque de surcharge mais ne bornent pas le coût d’un ticker tiers individuel.
Aucune facturation pour du travail refusé par les budgets ; un budget nul désactive le travail concerné.

Les anciennes clés de vitesse sont remplacées par `speedPercent` et `maxCombinedSpeedPercent`.
La migration est décrite dans le README ; les anciennes valeurs valides de capacité et de budgets sont conservées,
même si les valeurs par défaut ont changé. Les anciens coûts configurables et la règle « effet le plus fort » sont supprimés.

## Questions encore ouvertes

- Nom et identifiant définitifs ; équilibrage des tiers, recettes et visuels.
- Validation ou ajustement des choix provisoires : durée continue,
  effets non persistants, règle de vitesse la plus forte entre objet et blocs, propriété d’une cible.
- Prise en charge de plantes hors `CropBlock` et compatibilité des machines tierces.

## Vérification

Compiler et tester les règles pures ; vérifier en jeu machines/cultures, serveur dédié, changements de configuration,
limites de zone, cumul, plafonds, exclusions et absence de boucles. Mesurer le coût de zones multiples et de machines tierces.
Les résultats et limites des vérifications sont consignés dans [VERIFICATION.md](VERIFICATION.md).
