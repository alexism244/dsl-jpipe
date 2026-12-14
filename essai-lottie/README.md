# Essai de Lottie (étape 1)

But : savoir lire un petit fichier Lottie avant d'écrire le DSL qui en génère.

## Lancer

Depuis la racine du repo :

```
python -m http.server 8000 --directory essai-lottie
```

Puis ouvrir http://localhost:8000. Un serveur est nécessaire : le navigateur refuse de charger un `.json` voisin quand la page est ouverte en `file://`.

La page affiche l'animation à gauche et son JSON à droite. On peut :
- choisir un des deux exemples ;
- ouvrir n'importe quel Lottie (par exemple un fichier téléchargé sur lottiefiles.com) ;
- modifier le JSON puis cliquer sur « Rejouer » pour voir l'effet. Une erreur de syntaxe JSON s'affiche en rouge.

`lottie-web` (le lecteur d'Airbnb, version 5.12.2) est chargé depuis le CDN cdnjs.

## Les exemples

- `cercle-apparait.json` : un cercle bleu qui grandit de 0 à 100 % et passe d'invisible à opaque en 1 s, puis reste affiché 1 s.
- `cercle-bouge.json` : un cercle à contour orange qui fait un aller-retour horizontal en 3 s, avec un départ et une arrivée en douceur.
- `deux-calques.json` : le cercle bleu devant, et derrière une copie de `cercle-bouge` deux fois plus petite, placée en bas et qui démarre à 0,5 s.

## Comment se lit un fichier Lottie

Un fichier Lottie est une description, en JSON, de calques qui contiennent des formes et dont les propriétés varient dans le temps. Les clés font une ou deux lettres.

### 1. L'en-tête : la scène et le temps

| Clé | Sens | Dans `cercle-apparait` |
|---|---|---|
| `v` | version du format | `"5.7.0"` |
| `w`, `h` | taille de la scène en pixels | 400 × 400 |
| `fr` | images par seconde | 30 |
| `ip`, `op` | première et dernière image (*in point*, *out point*) | 0 à 60, donc 2 s |
| `assets` | ressources partagées (images, précompositions) | aucune |
| `layers` | les calques | un seul |

Le temps se compte **en images**, pas en secondes : 1 s = `fr` images.

### 2. Un calque

| Clé | Sens |
|---|---|
| `ty` | type de calque : `4` = calque de formes (2 = image, 0 = précomposition) |
| `ind` | numéro du calque, sert à le désigner comme parent d'un autre |
| `nm` | nom libre |
| `ip`, `op`, `st` | quand le calque existe, et son décalage de départ |
| `ks` | la transformation du calque (voir 3) |
| `shapes` | le dessin (voir 4) |

Les calques sont listés du premier plan vers l'arrière-plan.

### 3. La transformation et les keyframes

`ks` contient : `p` position, `a` point d'ancrage (le pivot), `s` échelle en %, `r` rotation en degrés, `o` opacité de 0 à 100.

Chaque propriété a la même forme :
- **fixe** : `{ "a": 0, "k": valeur }` ;
- **animée** : `{ "a": 1, "k": [ keyframes ] }`.

Une keyframe :

```json
{ "t": 0, "s": [0], "o": { "x": [0.33], "y": [0] }, "i": { "x": [0.67], "y": [1] } }
```

- `t` : numéro d'image ;
- `s` : valeur à cet instant ;
- `o` et `i` : l'**easing** vers la keyframe suivante, sous forme de courbe de Bézier. C'est l'équivalent de `cubic-bezier(o.x, o.y, i.x, i.y)` en CSS. Dans `cercle-bouge`, `0.42, 0, 0.58, 1` est exactement le `ease-in-out` de CSS.

La dernière keyframe n'a que `t` et `s`. Une valeur de dimension 1 (opacité) s'écrit quand même dans un tableau : `[0]`.

### 4. Les formes

`shapes` contient un groupe `gr` dont la liste `it` se lit dans l'ordre :

1. la géométrie : `el` ellipse (centre `p`, taille `s`), `rc` rectangle, `sh` tracé libre ;
2. la peinture, qui s'applique à la géométrie listée au-dessus : `fl` remplissage, `st` contour (`w` = épaisseur) ;
3. toujours en dernier, `tr` : la transformation propre au groupe.

Les couleurs sont en **RGBA de 0 à 1** : `[0.2, 0.5, 1, 1]` correspond à `rgb(51, 128, 255)`.

Les coordonnées des formes sont relatives au point d'ancrage du calque. Le cercle est donc dessiné en `[0, 0]` et c'est la position du calque, `[200, 200]`, qui le met au centre de la scène.

### 5. Plusieurs calques, et un Lottie dans un autre

Exemple : `deux-calques.json`.

- **Plusieurs calques** : `layers` est une liste, sans limite. Le premier de la liste est dessiné **devant**. Chaque calque a sa propre transformation et son propre temps.
- **Un Lottie dans un autre** : on copie la liste `layers` d'un autre Lottie dans `assets`, avec un `id`. C'est une **précomposition**. Un calque de type `0` l'affiche avec `"refId": "<id>"`, une taille `w`/`h` et sa propre transformation. On peut afficher la même précomposition plusieurs fois, chacune avec sa position, sa taille et son départ.
- `st` décale le départ : avec `"st": 15`, la précomposition commence à l'image 15 de la scène et n'est pas affichée avant.
- On ne peut **pas** pointer vers un autre fichier `.json` : il faut recopier ses calques. Si ce Lottie a lui-même des `assets`, il faut aussi les recopier dans les `assets` de la scène, sans conflit d'`id`.
- Un calque peut aussi suivre les mouvements d'un autre avec `"parent": <ind>`.

## Ce qui est pénible à écrire à la main

C'est ce que le DSL devra nous éviter :
- le temps en images au lieu de secondes ;
- les couleurs de 0 à 1 au lieu de `#3380ff` ;
- l'easing en coefficients de Bézier au lieu de noms comme `ease-in-out` ;
- beaucoup de champs obligatoires qui ne changent jamais (le `tr` complet d'un groupe, `ddd`, `sr`, `bm`…) ;
- les tableaux à 1 ou 3 valeurs selon la propriété (`[0]` pour l'opacité, `[0, 0, 100]` pour l'échelle) ;
- aucun message d'erreur. Testé sur `cercle-apparait` : sans le `tr` du groupe, sans le `ks` du calque, ou avec `"ty": "fil"` au lieu de `"fl"`, la scène reste vide ; avec une couleur en 0-255 (`[51, 128, 255, 1]`), le cercle s'affiche dans une mauvaise couleur. Dans les quatre cas, `lottie-web` ne signale rien ;
- le vocabulaire est celui de l'outil (keyframes, calques) et non celui de l'intention (« apparaître », « faire un aller-retour »).
