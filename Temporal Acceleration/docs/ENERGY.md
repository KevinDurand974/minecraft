# RF / NeoForge Energy — 0.11.1-dev

## Contrôleur

- Réserve : **10 000 000 RF**. Entrée seule, **1 000 000 RF/t au total**, toutes les faces et tous les appels confondus.
- Coût par tick simulé avec au moins une cible compatible, chargée, simulée et réglée au-dessus de 100 %. Aucune consommation si le contrôleur n'a pas de travail admissible ou si les budgets d'accélération sont désactivés.
- Défaut : `10 000 × (1 + 0,25 × expansions + 0,15 × extensions de portée) × 2^boosters`.
- Booster créatif : multiplicateur **32 à la place** des boosters normaux, pas une source d'énergie gratuite. Sa désactivation serveur rétablit le multiplicateur normal.
- Module d’efficacité (`temporal:efficiency_upgrade`) : **5 maximum au total**, même répartis entre slots. Chaque item retranche **5 points de pourcentage** du coût final ; cinq donnent **−25 %**, pas cinq réductions multiplicatives successives. Le coût final est arrondi vers le haut au RF entier. Aux valeurs par défaut avec cinq : **7 500 RF/t** de base, **252 000 RF/t** tout équipé normal, **504 000 RF/t** créatif. Même panneau d’upgrades et sauvegarde ; remplacer les boosters normaux par le créatif libère un emplacement sans perdre de plafond créatif.
- Coûts de référence sans efficacité : base **10 000 RF/t**, quatre boosters **160 000 RF/t**, toutes extensions normales **336 000 RF/t**, mêmes extensions avec créatif **672 000 RF/t**.
- Paiement intégral avant admission des sources ; un seul paiement par contrôleur et tick, pas par slot/cible/tick supplémentaire. Énergie insuffisante : aucun effet de ce contrôleur, aucun débit partiel, aucun sceau ni réglage perdu. Les budgets, protections et blacklists restent appliqués.
- Jauge à gauche de l'inventaire joueur. Survol : réserve/capacité, consommation, besoin avec les upgrades et état (veille/alimenté/énergie insuffisante).
- La réserve est sauvegardée, mais n'est pas conservée dans l'objet lorsque la machine est cassée.

## Fuel Generator

- Bloc craftable : fer autour d'un four et d'une redstone. Style acier/laiton, aérations orange.
- **80 RF/t produits et 80 RF/t de sortie maximum**, réserve **100 000 RF**, sortie automatique sur six faces (priorité tournante), aucune entrée énergétique.
- Un slot accepte les combustibles de four via l'API de combustion Minecraft/NeoForge ; la durée reste celle du four, pas une cuisson d'objet. Charbon : **1 600 ticks**, donc **128 000 RF** au total ; lave : **20 000 ticks**, seau vide conservé.
- Pas de place pour un tick entier de production : pause avant consommation du combustible ou du temps de combustion. Aucun gaspillage lorsque la réserve est pleine.
- Un seul pas de production/combustion par tick simulé du monde : les appels temporels supplémentaires ne créent pas de boucle de production énergétique.
- Les hoppers peuvent insérer le combustible et retirer les restes non combustibles. L'interface contient le slot, la combustion restante et la jauge RF.
- Réserve et progression sauvegardées ; casser le bloc restitue son inventaire, pas son RF ni le combustible déjà brûlé.
- C'est une source de démarrage : **125 générateurs** à pleine production pour le contrôleur de base, avant transport/pertes éventuelles d'autres mods.

## Compatibilité et configuration

- API de cette version : **`Capabilities.Energy.BLOCK` / `EnergyHandler`**, transactions NeoForge, et non l'ancien `IEnergyStorage` déprécié. RF est le libellé d'interface ; interopérabilité avec les réseaux FE/RF qui exposent cette API NeoForge 26.
- Les simulations et transactions annulées restaurent l'énergie **et** les quotas de transfert ; aucun chargement forcé de chunk pour trouver un voisin.
- Section `energy` de `temporal-server.toml` : base, pénalités d'expansion/portée, multiplicateurs normal/créatif et RF/t du générateur. Réserves et entrée du contrôleur fixes aux valeurs validées.
- La compilation, les tests unitaires et les GameTests ne remplacent pas la vérification du rendu et des réseaux d'énergie de mods tiers sur client.
