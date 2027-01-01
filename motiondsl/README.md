# MotionDSL — compilateur

DSL interne Groovy qui décrit une animation et la compile en fichier Lottie JSON, lu par [lottie-web](https://github.com/airbnb/lottie-web).

## Prérequis

- JDK 21 ou plus récent (testé avec JDK 24), avec `JAVA_HOME` qui pointe dessus.
- Rien d'autre : le wrapper `gradlew` télécharge Gradle, et Gradle télécharge Groovy 4.

## Construire et tester

```
./gradlew installDist     # produit la commande dans build/install/motion/bin/
./gradlew test            # tests automatiques
```

Sous Windows : `gradlew.bat installDist`, puis `build\install\motion\bin\motion.bat`.

## Utiliser la commande `motion`

```
motion check examples/cercle.motion.groovy           # vérifie et affiche les diagnostics
motion build examples/cercle.motion.groovy -o dist   # écrit aussi dist/cercle.json
```

Code de sortie : 0 si tout va bien, 1 en cas d'erreur dans le script, 2 si la commande est mal écrite.

Pour voir l'animation : ouvrir `../essai-lottie/index.html` avec un petit serveur (`python -m http.server 8000 --directory essai-lottie` depuis la racine du repo), puis « Ouvrir un Lottie » et choisir `dist/cercle.json`.

## Un premier script

```groovy
// examples/cercle.motion.groovy
scene width: 300, height: 200

place circle(radius: 40, fill: hex('#3B82F6')), at: center
```

Vocabulaire disponible à ce stade :

| Mot | Forme | Défauts |
|---|---|---|
| `scene` | `scene width: W, height: H [, fps: F] [, background: couleur]` | 60 fps, fond transparent |
| `place` | `place forme [, at: [x, y]]` | `at: [0, 0]` |
| `circle` | `circle(radius: R [, fill: couleur])` | pas de remplissage |
| `hex` | `hex('#RRGGBB')` | |
| `center` | le centre de la scène, `[W / 2, H / 2]` | |

Repère : origine en haut à gauche, y vers le bas ; `at` est le centre de l'élément. Le dernier élément placé est dessiné au-dessus des autres. Tant qu'aucun effet n'existe, la scène dure une seconde.

## Diagnostics

Format : `fichier:ligne[:colonne]: erreur CODE : message`. Chaque règle a un fichier d'exemple dans `examples/erreurs/` et sa sortie attendue (`.expected.txt`), vérifiée par les tests.

| Code | Phase | Cas |
|---|---|---|
| E-COMPIL-01 | compilation | le fichier n'est pas du Groovy valide |
| E-VOCAB-01 | compilation | mot inconnu (ex. `plce`) |
| E-TYPE-01 | compilation ou exécution | mot connu appelé avec de mauvais arguments ; valeur du mauvais type |
| E-ARG-01 | exécution | argument nommé inconnu ou obligatoire manquant |
| E-RANGE-01 | exécution | taille de scène hors [1, 4096], fps hors [1, 120] |
| E-COLOR-01 | exécution | couleur mal formée (6 chiffres hexadécimaux attendus) |
| E-POINT-01 | exécution | point qui n'a pas exactement 2 coordonnées |
| E-SCENE-01 | exécution | aucune scène |
| E-SCENE-02 | exécution | plusieurs scènes |
| E-SCENE-03 | exécution | `place` ou `center` avant `scene` |

## Architecture

```
src/main/groovy/motiondsl/
  model/            modèle de domaine : Scene, Visual, Circle, Color
  MotionScript      classe de base des scripts : le vocabulaire du DSL
  MotionCompiler    chaîne complète : compilation, exécution, génération
  LottieGenerator   modèle -> JSON Lottie 5.7.0
  Diagnostic        un message d'erreur positionné
  Main              la commande motion (check, build)
```

1. **Compilation** : le script est compilé comme du Groovy à typage statique (`@TypeChecked`), avec `MotionScript` comme classe de base. Un mot inconnu est refusé avant toute exécution, avec sa ligne et sa colonne.
2. **Exécution** : chaque mot du vocabulaire construit un nœud du modèle et note la ligne du script qui l'appelle (lue dans la pile d'appels avec `StackWalker`). Les règles qui portent sur des valeurs s'appliquent ici.
3. **Génération** : `LottieGenerator` traduit le modèle en JSON. C'est la seule partie qui connaît le format Lottie.
