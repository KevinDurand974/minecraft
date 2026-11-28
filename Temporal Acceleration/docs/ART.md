# Direction artistique validée — 0.12.0-dev

## Source de vérité

`tools/art/approved-0.12.json` fige les pixels et la géométrie approuvés. `tools/approved_art.py`, appelé en fin de `tools/generate_resources.py`, produit les ressources du mod sans dépendance graphique externe ni accès aux fichiers scratch Orca.

`tools/freeze_approved_art.py` sert uniquement à reprendre les brouillons validés ; il n'est pas nécessaire pour un build ou une régénération ordinaire. Ne pas le relancer après modification d'un brouillon sans nouvelle validation.

- Tier 1–5 + Creative : dernière proposition **30**, sans pieds, boîtier et cœur centrés, intérieur en miroir pixel par pixel. Repères colorés conservés.
- Target Link et Advanced Target Link : sceaux plats de la proposition machines v2.
- Upgrades : sprites `upgrade-polished`, y compris les pieds du Creative Speed Booster raccourcis d'un pixel. La suppression des pieds demandée ensuite concerne les six modules temporels, pas les upgrades.
- Temporal Controller : cube plein à circuits cyan peints, sans gros relief ajouté.
- Fuel Generator : cube de four classique, ouvertures sombres et foyer orange ; faces latérales et dessus distincts.
- Module de protection : bouclier à sablier **13**, pas l'ancienne horloge barrée.
- Protecteur : émetteur statique **25**, vraie base octogonale inclinée, bordure fine et quatre relais. Relief du bouclier divisé par deux, comme dans le dernier aperçu approuvé. Aucune orbite.
- Clocks et dessin de la wrench : conservés. Les nouvelles fonctions de la wrench sont indépendantes de son dessin.

## Export

Les sprites deviennent des spans horizontaux de cuboïdes fins (0,5 pixel Minecraft d'épaisseur) échantillonnant leur vraie texture RGBA. Les textures restent en 64×64, agrandies sans interpolation depuis les grilles approuvées 16×16 ou 32×32. Les échelles d'affichage existantes sont conservées.

Les deux machines utilisent un cube unique et six faces texturées. Leur propriété horizontale `facing` reste compatible avec la rotation par wrench.

Le protecteur emploie le loader OBJ fourni par **NeoForge 26.1.2.126** : `temporal_protector.obj` + `.mtl` + palette PNG. Cela conserve les vrais pans inclinés de l'aperçu, sans les remplacer par des escaliers. Pas de bibliothèque ajoutée. Les n-gones sont triangulés, normales explicites, coordonnées dans le bloc, faces non émissives. L'objet d'inventaire hérite du même modèle statique.

Le `facing` du protecteur pointe vers l'extérieur de la face cliquée : sol, mur ou plafond. Les anciens états sans propriété reviennent à `up`. Sélection/collision de 1,3 pixel sur l'axe de pose ; plafond et murs ont la même épaisseur que le sol. Propriétaire, zone et réglages de protection ne changent pas.

## Vérification visuelle sur client

- Inventaire et mains : vérifier lisibilité, transparence, couleurs et centrage des six modules et des cinq upgrades.
- Poser les machines dans quatre orientations et les tourner à la wrench : texture frontale stable, BE/RF/inventaire inchangés.
- Poser le protecteur sur les six faces : bonne orientation du sablier, pas de textures manquantes ni de faces inversées ; rayon de protection et retrait par wrench inchangés.
- Vérifier le protecteur de profil et dans l'inventaire : base très basse et bouclier statique, aucun ancien bouclier en orbite.
- Vérifier les trois clocks/wrench d'origine, en particulier leurs tailles d'affichage.

Les contrôles statiques et serveur ne constituent pas une capture du rendu réel Minecraft : valider éclairage, GUI scale et loader OBJ sur client avant une release stable.
