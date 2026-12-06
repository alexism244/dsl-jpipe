# Rapport Lab 1 — ArduinoML

**Université Côte d'Azur — SI5-M2 (2026–2027)** · Domain Specific Language (Julien Deantoni)  
**Équipe :** Alexis Martini, Corentin Veillard, Virgile Lassagne · **Code :** [github.com/alexism244/dsl-jpipe](https://github.com/alexism244/dsl-jpipe)

---

## 1. Objectif

Étendre ArduinoML pour couvrir les 4 *Basic Scenarios* (dont les transitions booléennes composées) et l'extension **« Supporting the LCD screen »**, dans deux implémentations :

- **DSL externe — Langium** (`externals/langium/ArduinoML`) ;
- **DSL interne — Groovy** sur le noyau `kernels/jvm` (`embeddeds/groovy/GroovuinoML`, exécuté via Docker).

Les deux valident le modèle pour l'Arduino Uno équipé du shield *Electronic Bricks* et génèrent un `.ino` compilable.

---

## 2. Le langage

### 2.1 Modèle de domaine

![Diagramme de classes UML d'ArduinoML](./uml.png)

Machine à états de Moore : une `App` contient des `Brick` et des `State` ; chaque état exécute ses `Action`, puis évalue son unique `Transition`.

- **`Actuator → DigitalActuator | LCD`** : un LCD est une sortie, mais il se branche sur un bus et reçoit du texte.
- **`Action → ActuatorAction | DisplayAction`** : chaque action ne référence que la brique qu'elle sait piloter, donc `screen <= HIGH` et `led <= "Hello"` sont rejetés par le linker, sans code de validation.
- **`AbstractCondition → OneCondition | NotCondition | BinaryCondition`** (pattern *Composite*) : des expressions booléennes imbriquées, traduites en C++ par un parcours récursif. À la génération, les `BounceGuard` (200 ms) sont évalués hors de l'expression booléenne (`if ((<cond>) && guard...)`) afin qu'un `not` n'inverse jamais l'anti-rebond.

### 2.2 Syntaxe concrète

**DSL externe (eBNF Langium)**

```ebnf
App               ::= 'app' ID 'initial' 'state' ID '{' 'bricks' Brick+ 'states' State+ '}' ;
Brick             ::= Actuator | Sensor ;
Actuator          ::= DigitalActuator | LCD ;
DigitalActuator   ::= 'Actuator' ID ':' INT ;
LCD               ::= 'LCD' ID ':' 'bus' INT ;
Sensor            ::= 'Sensor' ID ':' INT ;
State             ::= ID '{' Action+ Transition '}' ;
Action            ::= ActuatorAction | DisplayAction ;
ActuatorAction    ::= ID '<=' Signal ;
DisplayAction     ::= ID '<=' STRING ( '+' ID )? ;
Transition        ::= AbstractCondition '=>' ID ;
AbstractCondition ::= OneCondition | NotCondition | BinaryCondition ;
BinaryCondition   ::= '(' AbstractCondition ( 'and' | 'or' ) AbstractCondition ')' ;
NotCondition      ::= 'not' AbstractCondition ;
OneCondition      ::= ID 'is' Signal ;
Signal            ::= 'HIGH' | 'LOW' ;
```

Les parenthèses obligatoires autour de `and` et `or` suppriment toute question de priorité : la grammaire est non ambiguë.

**DSL interne (Groovy)** : des *command chains* pour les briques et les actions, et un *builder* chaîné pour les conditions composées (`becomes(...).and(...).not()`).

```groovy
lcd "screen" bus 1
state "lit" means led becomes high and screen shows "led := ", led
from "lit" to "off" when becomes("button", high)
```

### 2.3 Validation statique (commune aux deux DSL)

| Règle | Sévérité |
|---|---|
| Noms de briques et d'états uniques | error |
| Pins digitaux entre D8 et D12, sans doublon | error |
| Bus LCD égal à 1 ou 2, un seul LCD par bus | error |
| Pins réservés par le bus (bus 1 : D8–D9 ; bus 2 : D10–D12) | error |
| Message de 32 caractères au plus (+3 pour `ON`/`OFF`) | error |
| Affichage de l'état d'un LCD | error |
| État inatteignable, auto-transition bloquante | warning |
| Nom d'application sans majuscule | warning |

Une `error` bloque la génération du `.ino`.

---

## 3. Extension LCD

### 3.1 Implémentation

- **Matériel** : un LCD 1602 (16×2, contrôleur HD44780) relié au shield par une nappe, sur le bus 1 (D2–D8) ou le bus 2 (D10–D13 et A0–A2).
- **Syntaxe** : `screen <= "Hello"` affiche un texte fixe ; `screen <= "led := " + led` ajoute l'état `ON`/`OFF` d'un capteur ou d'un actionneur.
- **Génération** : `#include <LiquidCrystal.h>`, puis `LiquidCrystal screen(<pins du bus>)` et `screen.begin(16, 2)`. Pour chaque `DisplayAction`, les deux écrans possibles sont calculés à la génération, et la carte choisit lequel afficher :

```cpp
screen.print(digitalRead(11) == HIGH ? "led := ON       " : "led := OFF      ");
```

### 3.2 Nos choix de conception

| Choix | Alternative écartée | Pourquoi |
|---|---|---|
| Le LCD **est un** `Actuator` (`DigitalActuator \| LCD`) | Un LCD comme brique à part | Fidèle au domaine (c'est une sortie), sans perdre le typage : `ActuatorAction` vise un `DigitalActuator`, `DisplayAction` un `LCD` |
| La valeur est **lue pendant l'exécution** | Un texte constant différent dans chaque état | Le sujet distingue les messages « constants » de ceux « built based on sensors or actuator status ». Un texte par état n'est qu'un message constant, et `temperature := 25 deg` serait impossible |
| Une brique optionnelle **après** le texte (`+ brick`) | Une liste de morceaux (`TextPart` / `BrickValuePart`) | Suffisant pour le scénario d'acceptation. La liste est l'évolution naturelle si un message doit contenir plusieurs valeurs |
| Le séparateur `+` | `screen <= "texte" led` | Sans lui, le parseur ne sait pas si `led` est la brique affichée ou le début de l'action suivante (`led <= HIGH`) |
| Les écrans `ON`/`OFF` sont **précalculés** | Concaténer une `String` sur la carte, appeler `lcd.clear()` | Aucune allocation sur les 2 Ko de RAM de l'Uno, aucun scintillement, et le passage à la ligne est réglé à la génération : `ON`/`OFF` n'est jamais coupé entre les deux lignes |
| `digitalRead` aussi pour un actionneur | Mémoriser dans une variable l'état écrit | Sur l'ATmega328, lire un pin en sortie renvoie le niveau écrit : un seul mécanisme sert au capteur et à l'actionneur |
| Pas de capteur analogique | Un `AnalogSensor` affiché avec `analogRead` | Hors du scénario d'acceptation, et le bus 2 occupe déjà A0–A2 |

---

## 4. Scénarios

Les 9 scénarios sont écrits dans les deux DSL (`demo/*.aml` et `scripts/*.groovy`), générés, puis testés sur la carte.

| Scénario | Ce qu'il couvre |
|---|---|
| `1SimpleAlarm` à `4MultiStateAlarm` | Les 4 *Basic Scenarios* (dont le *Dual-check* avec `and`/`or`) |
| `5Not`, `6TestLimites` | L'imbrication de `not`, `and` et `or` |
| `7LcdDisplay` | Messages constants sur deux lignes |
| `8LcdBrickState` | État d'une LED et d'un bouton ; `ON`/`OFF` reporté au début de la deuxième ligne |
| `9LcdStatus` | **Scénario d'acceptation** : texte fixe, état de la LED, état du bouton |

**Scénario d'acceptation (`9LcdStatus.aml`, extrait)**

```text
lit   { led <= HIGH  screen <= "led := " + led          button is HIGH => watch }
watch { led <= LOW   screen <= "button := " + button    button is HIGH => ready }
```

**Messages non affichables, refusés avant le téléversement**

```text
screen <= "123456789012345678901234567890" + led
→ line 15: Message is 33 characters long (text + 3 for ON/OFF), the LCD screen (16x2) can display 32 at most.

LCD screen : bus 2      (avec le bouton sur D10)
→ line 3: Pin 10 is reserved by LCD 'screen' on bus 2.
```

---

## 5. Analyse critique

### 5.1 Le DSL face au cas ArduinoML

**Apports.** Un modèle d'une vingtaine de lignes produit 40 à 60 lignes de C++ répétitif (enum des états, `pinMode`, anti-rebond, formatage 16×2). La validation intercepte les erreurs matérielles avant le téléversement : conflit de pins avec le bus, texte trop long.

**Limites de nos choix.**

- **Une seule transition par état** : deux boutons menant à deux états différents demandent des états intermédiaires.
- **Un validateur figé sur un shield** (pins D8–D12, tables des bus) : changer de matériel oblige à modifier le code du validateur.
- **`ON` veut dire `HIGH`** : avec un bouton câblé en pull-up, l'affichage serait inversé.
- **Un écran réécrit à chaque tour de `loop`** (32 caractères, quelques millisecondes), même quand il n'a pas changé.
- **Deux DSL qui ne sont pas strictement équivalents** : pour rester compatible avec les scripts existants du noyau Java, côté Groovy `LCD` hérite directement de `Brick` et `Action` reste concrète. Les garanties de typage diffèrent donc entre les deux.

### 5.2 Les technologies

- **Langium.** La grammaire déclarative génère le parseur, l'AST typé, les références croisées et un serveur de langage, qui valide en direct dans VS Code. Les références typées nous ont donné les contrôles de cohérence sans effort. En contrepartie, leurs messages restent techniques (« Could not resolve reference to DigitalActuator named 'screen' »), et le lookahead limité du parseur nous a imposé le `+`. Nous l'avons préféré à Lex/Yacc (AST et outillage à écrire à la main), à Xtext (pile Eclipse plus lourde) et à MPS (éditeur projectionnel, peu adapté à Git).
- **Groovy.** Les *command chains* et les *closures* donnent une syntaxe lisible pour les briques et les actions, et le projet nous a fait découvrir un nouveau langage. Mais les expressions booléennes imbriquées cassent les *command chains*, d'où le *builder* `becomes(...).and(...)`. De plus, la dépendance à Groovy 2.3 et au JDK 8 nous a obligés à passer par Docker.

| | Langium (externe) | Groovy (interne) |
|---|---|---|
| Liberté syntaxique | Totale | Contrainte par Groovy |
| Retour d'erreur | En direct dans l'éditeur | Au lancement du script |
| Mise en place | Node.js | JDK 8 + Maven, via Docker |

---

## 6. Responsabilités

- **Ensemble** : modèle de domaine (UML), choix de l'extension et des technologies.
- **Alexis Martini** : conditions booléennes dans Langium (`AbstractCondition`, `NotCondition`, `BinaryCondition`), validateur Langium (dont les conflits de bus), tests sur la carte, rédaction du rapport.
- **Virgile Lassagne** : extension LCD dans Langium (hiérarchie `Actuator`, `DisplayAction` avec texte et état `ON`/`OFF`, validation des 32 caractères et du bus, générateur `LiquidCrystal`), scénarios 7 à 9.
- **Corentin Veillard** : premiers scénarios, DSL interne Groovy (`kernels/jvm`, `GroovuinoMLBasescript`, `ModelValidator`, `ToWiring`), portage des 9 scénarios, Docker.