# MotionDSL — Avancement, étape par étape

Ce qui a été fait à chaque étape, ce que ça démontre et où en trouver la preuve. Les choix et leurs raisons sont dans [journal-decisions.md](journal-decisions.md).

## Étape 1 — Prendre Lottie en main (14/12/2026)

- Trois animations Lottie écrites à la main, une page d'aperçu sur lottie-web 5.12.2 et un README qui explique le format : `essai-lottie/`.
- À retenir : lottie-web ne signale aucune erreur ; un fichier mal formé donne une scène vide. D'où la validation complète dans le compilateur (D01).

## Étape 2 — Squelette de bout en bout (01/01/2027)

**Résultat** : une ligne de DSL devient un fichier Lottie affiché par lottie-web.

```groovy
scene width: 300, height: 200
place circle(radius: 40, fill: hex('#3B82F6')), at: center
```

`motion build examples/cercle.motion.groovy -o dist` écrit `dist/cercle.json` : un cercle bleu de 80 px de diamètre, centré dans une scène de 300 × 200, vérifié dans la page d'aperçu.

**Ce qui a été construit** (`motiondsl/`, détails dans son README) :

| Partie | Rôle |
|---|---|
| Projet Gradle 8.14 avec wrapper | build, tests, commande `motion` installable (D07) |
| Modèle de domaine `Scene`, `Visual`, `Circle`, `Color` | la syntaxe abstraite, première version |
| `MotionScript` | classe de base des scripts ; vocabulaire `scene`, `place`, `circle`, `hex`, `center` ; forme posée sans classe (D05) |
| `MotionCompiler` | compilation à typage statique, exécution qui construit le modèle, génération (D04, D08) |
| `LottieGenerator` | modèle vers Lottie 5.7.0 : calque de forme par élément, fond en calque plein, ordre d'empilement (D10) |
| `Diagnostic` et 10 règles | format `fichier:ligne[:colonne]: erreur CODE : message`, un fichier d'erreur et sa sortie attendue par règle (D09) |
| `Main` | `motion check` et `motion build`, codes de sortie 0 / 1 / 2 |

**Preuves** :
- 15 tests automatiques, tous réussis (`./gradlew test`) : structure du JSON du cercle, calque de fond, ordre d'empilement, un test par fichier d'erreur, la commande `motion`.
- Le cercle affiché dans lottie-web à la bonne place et de la bonne couleur.
- Les messages d'erreur s'affichent avec leurs accents dans un terminal PowerShell.

**Pour la suite** : la mécanique (vocabulaire dans `MotionScript`, modèle, génération, règle d'erreur avec son fichier d'exemple et son test) est le moule de chaque tranche de l'étape 3.
