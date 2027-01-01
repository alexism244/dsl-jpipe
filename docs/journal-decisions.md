# MotionDSL — Journal de décisions

Une entrée par question tranchée. Ce journal sert de base à la partie « décisions de conception » du rapport : chaque entrée donne le problème, la solution retenue, au moins une alternative et les conséquences.

Format d'une entrée :

```
## Dxx — Titre court (date, étape)
- Problème :
- Options envisagées :
- Choix :
- Pourquoi :
- Conséquences :
- Trace : (fichier, exemple, test ou vérification qui le montre)
```

---

## D01 — Cible de sortie et lecteur de référence (14/12/2026, étape 1)
- Problème : le sujet impose un fichier Lottie JSON valide. Il faut fixer le lecteur qui fait foi pour dire qu'une animation « marche ».
- Options envisagées : lottie-web (airbnb) ; dotLottie / lecteurs natifs.
- Choix : lottie-web 5.12.2, format Lottie 5.7.0.
- Pourquoi : c'est le lecteur web cité par le sujet, et le public visé est le développeur web.
- Conséquences : chaque construction est vérifiée dans lottie-web. lottie-web n'affiche aucune erreur sur un fichier mal formé (la scène reste vide) : la validation doit donc se faire dans le compilateur, avant la génération.
- Trace : `essai-lottie/` (trois animations écrites à la main, page d'aperçu, README du format).

## D02 — Noms des segments interactifs (14/12/2026, étape 1)
- Problème : les segments d'animation déclenchés par un clic ou un survol sont repérés par des marqueurs Lottie, qu'on retrouve par leur nom.
- Options envisagées : `click:x` ; `click-x`.
- Choix : `click-x` et `hover-x`.
- Pourquoi : vérifié dans lottie-web : un nom contenant « : » est lu comme une paire clé:valeur et `goToAndStop('click:check')` ne trouve pas le marqueur, alors que `click-check` fonctionne.
- Conséquences : le nom d'un élément ne doit pas contenir « : ».
- Trace : essai dans la page d'aperçu (14/12).

## D03 — Avancer par tranches verticales (14/12/2026, méthode)
- Problème : organiser le travail de trois personnes pour que tout ce qui est spécifié soit implémenté et démontré.
- Options envisagées : couche par couche (toute la syntaxe, puis tout le modèle, puis toute la génération) ; une construction à la fois, de bout en bout.
- Choix : une construction à la fois, finie seulement quand elle a sa syntaxe, son modèle, sa génération vérifiée dans lottie-web, ses erreurs, un test, un exemple et son paragraphe dans la spec. Une branche par tranche.
- Pourquoi : chaque construction fusionnée est utilisable et démontrée ; la spec ne décrit que ce qui existe.
- Conséquences : la spécification et le code avancent ensemble ; le langage grandit par versions (V1, puis V2).

## D04 — Modèle de domaine puis générateur (14/12/2026, étape 2)
- Problème : produire le JSON Lottie à partir du script utilisateur.
- Options envisagées : écrire le JSON directement pendant l'exécution du script ; construire d'abord un modèle (les classes du domaine), puis le traduire en JSON.
- Choix : un modèle, puis un générateur.
- Pourquoi : la validation travaille sur le modèle, avec les termes du DSL ; le générateur reste la seule partie qui connaît Lottie.
- Conséquences : deux représentations (modèle du domaine, JSON Lottie) ; le diagramme de classes du rapport est celui du code.

## D05 — Poser une forme sans écrire de classe (01/01/2027, étape 3)
- Problème : dans la spec v7, la scène ne contient que des composants et des images ; animer un simple cercle demande d'écrire une classe.
- Options envisagées : composant obligatoire ; forme placée directement dans la scène (`place circle(radius: 40), at: center`).
- Choix : forme placée directement. Elle est traitée comme un composant à une seule partie, placé en [0, 0] de son propre repère.
- Pourquoi : le public visé (développeur web) doit pouvoir animer une forme en une ligne ; les composants restent l'outil de la réutilisation.
- Conséquences : une règle de plus dans la grammaire (`placement`), aucune nouvelle classe dans le modèle.
- Trace : proposition « v6 (proposition) » sur le Drive.

## D06 — Cœur du langage, puis extensions (01/01/2027, organisation)
- Problème : choisir l'ordre dans lequel le langage grandit.
- Options envisagées : tout le périmètre de la spec v7 d'un coup (interactions, interfaces, import, image, timeline) ; un cœur complet d'abord, puis des extensions.
- Choix : V1 = le cœur : scène, formes, effets (apparaître, se dessiner, bouger, grossir, tourner), temps (enchaîner, en même temps, attendre, répéter), composants paramétrés, thèmes, diagnostics, CLI et aperçu. V2, dans l'ordre : image, import de fichier, clic et survol, aller-retour, timeline et aide dans l'éditeur.
- Pourquoi : le cœur porte l'intention du langage (décrire un comportement dans le temps et le réutiliser) ; chaque extension s'appuie dessus sans le changer.
- Conséquences : chaque extension est une tranche de plus ; la spec finale décrit exactement les constructions fusionnées.

## D07 — Outil de build : Gradle (01/01/2027, étape 2)
- Problème : construire le compilateur, lancer les tests et fournir une commande `motion` installable.
- Options envisagées : Maven (utilisé au lab 1) ; Gradle.
- Choix : Gradle 8.14, avec le wrapper `gradlew` versionné dans `motiondsl/`.
- Pourquoi : le plugin `application` fabrique la commande `motion` (scripts Windows et Unix) sans configuration ; Groovy est compilé sans plugin externe ; le wrapper évite toute installation. Le script de build est lui-même un DSL interne Groovy, ce qui illustre la technologie choisie.
- Conséquences : `./gradlew installDist` produit `build/install/motion/bin/motion`. Le code est compilé pour Java 21 et testé sous JDK 24.
- Trace : `motiondsl/build.gradle`, `motiondsl/README.md`.

## D08 — Validation en deux phases, avec positions dans le source (01/01/2027, étape 2)
- Problème : signaler les erreurs dans les termes du DSL, à la bonne ligne, avant de produire un JSON que lottie-web afficherait vide.
- Options envisagées : Groovy dynamique (erreurs à l'exécution seulement) ; Groovy à typage statique pour le vocabulaire, puis vérification des valeurs pendant l'exécution.
- Choix : phase 1, compilation `@TypeChecked` avec `MotionScript` comme classe de base (mot inconnu refusé avant exécution, avec ligne et colonne) ; phase 2, exécution du script, où chaque mot du vocabulaire construit un nœud du modèle et note la ligne appelante (lue avec `StackWalker`).
- Pourquoi : les fautes de vocabulaire sont détectées sans rien exécuter ; les règles sur les valeurs (plages, couleurs, points) ont besoin des valeurs calculées.
- Conséquences : les messages de Groovy sont traduits (mot inconnu : E-VOCAB-01 ; mot connu mal appelé : E-TYPE-01) ; une erreur de syntaxe Groovy pure est relayée avec sa position (E-COMPIL-01). La compilation s'arrête à la première phase en erreur.
- Trace : `MotionCompiler.groovy`, `MotionScript.groovy`, fichiers `examples/erreurs/`.

## D09 — Format des diagnostics et preuve par fichier d'erreur (01/01/2027, étape 2)
- Problème : rendre chaque règle de validation démontrable et non régressive.
- Options envisagées : messages libres vérifiés à la main ; format fixe, un fichier d'exemple et une sortie attendue par règle, vérifiés par les tests.
- Choix : `fichier:ligne[:colonne]: erreur CODE : message`, codes de la spec (E-SCENE-01…) ; pour chaque code, `examples/erreurs/CODE.motion.groovy` et `CODE.expected.txt`.
- Pourquoi : un test parcourt le dossier, donc ajouter une règle revient à ajouter deux fichiers ; les exemples servent aussi dans le rapport.
- Conséquences : 10 règles démontrées à l'étape 2 (E-COMPIL-01, E-VOCAB-01, E-TYPE-01, E-ARG-01, E-RANGE-01, E-COLOR-01, E-POINT-01, E-SCENE-01 à 03). E-COMPIL-01 est un code nouveau, à ajouter à la spec.
- Trace : `MotionCompilerTest` (15 tests).

## D10 — Traduction d'une scène fixe en Lottie (01/01/2027, étape 2)
- Problème : Lottie n'a ni couleur de fond, ni scène sans durée, et dessine ses calques dans l'ordre inverse de l'écriture.
- Choix : le fond est un calque plein (`ty: 1`) sous tous les autres ; chaque élément placé est un calque de forme (`ty: 4`) contenant un groupe (géométrie, remplissage, transformation) ; le dernier élément placé est le premier calque, donc dessiné au-dessus ; une scène sans effet dure une seconde (`op = fps`).
- Alternative : fond laissé à la page web (CSS) — écartée, l'animation doit être autonome.
- Conséquences : la durée sera calculée à partir des effets à la tranche 1.
- Trace : `LottieGenerator.groovy` ; cercle vérifié dans lottie-web 5.12.2 (centré en [150, 100], diamètre 80, couleur #3B82F6).

## En attente de décision
- Nom des éléments placés (`def check = place …`) : capture à la compilation par transformation AST (spec v7, §2), à trancher quand une tranche en a besoin.
