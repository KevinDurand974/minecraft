# Wrench — interactions des machines

## Contrôleur et Fuel Generator

- **Clic droit** : rotation horizontale de **90°**, sans casser/reposer le bloc. Quatre orientations ; placement initial face au joueur, rotations/miroirs des structures pris en charge.
- **Accroupi + clic droit** : démontage du bloc Temporal. En survie, le bloc et tous ses objets sont déposés au sol, même si l’inventaire du joueur est plein. Fonctionne aussi avec la wrench en main secondaire.
- La rotation conserve la même entité de bloc : RF, inventaire, réglages, combustible en cours et identité des Target Links restent en place.
- Le démontage suit les événements de casse/loot NeoForge. Les claims peuvent annuler la casse ; dans ce cas, pas de suppression du bloc, de son inventaire ou de la protection enregistrée.
- Aucun drop manuel de l’inventaire : le callback normal du conteneur restitue les objets une seule fois, y compris les Expansion Matrices bloquées par des lignes occupées.
- **RF, progression de combustion et réglages internes ne sont pas transportés dans l’objet de bloc.** Ils sont perdus lors d’un démontage, comme à la casse normale. L’infobulle avertit pour RF/combustion.
- En créatif : comportement de casse vanilla, sans créer un objet de machine supplémentaire.

## Modules et Protecteur

- Les interactions existantes restent prioritaires : **clic droit ouvre les réglages d’un module posé**, accroupi + clic droit le retire. Cela ne démonte pas simultanément son bloc hôte.
- Pour démonter une machine avec module posé : retirer le module d’abord, puis répéter le geste sur la machine.
- Impossible de contourner la propriété d’un module en essayant de démonter son hôte.
- Le Protecteur conserve son interface de zone au clic droit (pas de rotation inutile d’un socle symétrique). Accroupi + clic droit le démonte avec **un seul** drop de protecteur et suppression de la zone enregistrée ; cette voie et le paquet de retrait passent désormais par le même contrôle de casse.
- La clé est déclarée dans le tag commun NeoForge **`c:tools/wrench`** (classification/recettes ; ce tag ne garantit pas à lui seul les interactions de chaque mod tiers).
- Les blocs vanilla et ceux d’autres mods ne sont pas démontés/rotatés arbitrairement. Les modules qu’ils portent restent configurables comme avant.
- Permissions de construction, portée, bordure, monde chargé et mode spectateur sont contrôlés côté serveur. Le travail de la wrench sur les machines reste disponible si les modules d’accélération sont désactivés.

## Vérification

Intégrée dans **0.12.0-dev**. Validation complète : **149 tests Java**, **20 tests de ressources**, **31 GameTests**. Les 29 tests précédents avaient aussi passé trois fois de suite. Rendu/gestes et vrais mods de claims à vérifier sur client.

`src/gameTest/java/dev/temporal/tests/WrenchGameTests.java` : rotation, état/identité conservés, inventaire complet de 31 slots, main secondaire et seau, inventaire joueur plein, répétition sans duplication, priorité des modules/propriétaire, annulation de casse y compris retrait réseau du protecteur, portée/permission/spectateur/créatif.

`tools/test_resources.py` : quatre variantes de blockstate pour chaque machine directionnelle et infobulles FR/EN. Cela ne remplace pas une vérification sur client des gestes et du rendu.

Cette évolution du comportement est indépendante des previews d’apparence : les nouveaux dessins restent soumis à validation avant remplacement des ressources graphiques.
