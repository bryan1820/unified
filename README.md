# Universal Ore Unifier

Mod NeoForge pour **Minecraft 26.1.2** / **NeoForge 26.1.2.130**.

Il unifie les ressources identiques ajoutées par plusieurs mods (minerais, lingots, pépites, poudres, plaques, etc.) à partir des **tags**, pas des noms d'items. Les variantes d'un même mod (minerai de pierre, deepslate, nether) restent distinctes : l'unification ne commence que lorsqu'au moins deux namespaces partagent la même catégorie et le même matériau.

## Prérequis

- Java 25
- Gradle wrapper fourni (`./gradlew`)

## Compilation

```bash
./gradlew build
```

Le jar est produit dans `build/libs/`.

Lancement de développement :

```bash
./gradlew runClient
./gradlew runServer
```

Les runs de développement chargent aussi le mod fixture `dupemod` (`src/fixture`), qui ajoute un second namespace cuivre. Il n'est pas inclus dans le jar publié. Create, Mekanism et Thermal n'ont pas de version officielle NeoForge 26.1.2 vérifiée ici.

## Configuration

Les fichiers sont créés sous `config/universalunifier/` :

- `general.toml`
- `priorities.toml`
- `resources.toml`
- `blacklist.toml`
- `whitelist.toml`
- `categories.toml`

Le FileWatcher recharge les TOML. Les recettes, tags, loot et worldgen déjà chargés nécessitent `/unifier reload` ou `/reload`.

## Commandes (OP / gamemaster)

- `/unifier reload`
- `/unifier scan`
- `/unifier report`
- `/unifier list`
- `/unifier list <ressource>`
- `/unifier simulate`
- `/unifier debug`

## Sélection canonique

1. item explicitement choisi
2. priorité par item
3. mod préféré de la ressource, puis priorité numérique de la ressource
4. priorité du mod (`minecraft=100`, `create=90`, `mekanism=80`, `thermal=70`, autres `50`)
5. priorité du tag
6. défaut : Minecraft, puis ordre lexicographique de l'identifiant

Le scan des tags s'exécute avant le chargement des recettes, y compris au premier démarrage du serveur dédié.

## Limites

Voir le rapport d'analyse du projet. En résumé : les références Java en dur dans d'autres mods, les recettes non data-driven, et les features de worldgen mixtes ne peuvent pas être réécrites de façon sûre avec les API publiques de NeoForge 26.1.2.
