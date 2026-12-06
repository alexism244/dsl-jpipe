# Rapport Lab 1 — Domain Specific Language : ArduinoML

**Université Côte d'Azur — SI5-M2 (2026–2027)**  
**Cours :** Domain Specific Language (Julien Deantoni)  
**Équipe :** Alexis Martini, Corentin Veillard, Virgile Lassagne  
**Code source :** [https://github.com/alexism244/dsl-jpipe](https://github.com/alexism244/dsl-jpipe)

---

## 1. Objectif & Architecture générale

L'objectif de ce projet est d'étendre le noyau **ArduinoML** afin de supporter l'ensemble des 4 *Basic Scenarios* (incluant des transitions booléennes composées) ainsi que l'extension **« Supporting the LCD screen »**, à travers deux implémentations équivalentes du même langage :
1. **External DSL** en **Langium** (TypeScript / Node.js — `externals/langium/ArduinoML`).
2. **Internal DSL** en **Groovy** (sur le noyau Java `kernels/jvm` — `embeddeds/groovy/GroovuinoML`, exécutable via **Docker**).

Les deux implémentations partagent le même modèle conceptuel, les mêmes règles de validation statique liées au shield *Electronic Bricks*, et génèrent un code Arduino (`.ino`) directement compilable et téléversable sur **Arduino Uno**.

---

## 2. Description des langages développés

### 2.1 Modèle de domaine (Syntaxe abstraite)

![Diagramme de classes UML d'ArduinoML](./uml.png)

Le modèle de domaine repose sur une machine à états de Moore déterministe : une `App` possède `1..*` `Brick`, `1..*` `State` et référence `1` état `initial` ; chaque `State` contient `1..*` `Action` et `1` `Transition` pointant vers `1` état `next`. Plusieurs choix de modélisation structurent cet AST :
* **Séparation `Actuator` → `DigitalActuator` | `LCD` :** un `LCD` est conceptuellement une sortie, mais il se connecte sur un `bus` (`1` ou `2`) au lieu d'un `outputPin` et ne reçoit pas de `Signal` (`HIGH`/`LOW`). Cette spécialisation évite les attributs nuls et empêche par typage d'affecter un signal binaire à un écran (`screen <= HIGH`).
* **Spécialisation `Action` → `ActuatorAction` | `DisplayAction` :** `ActuatorAction` cible uniquement un `DigitalActuator` et un `Signal`, tandis que `DisplayAction` cible un `LCD` (`1`), un `text` et **optionnellement une `Brick` (`0..1`)**. Référencer la classe mère `Brick` permet d'afficher indifféremment l'état d'un `Sensor` ou d'un `DigitalActuator` (le seul cas invalide — afficher un `LCD` — étant filtré par le validateur).
* **Pattern *Composite* pour `AbstractCondition` :** pour dépasser la transition mono-capteur d'origine et supporter le *Dual-check alarm* ainsi que des expressions booléennes arbitraires, les conditions forment un arbre récursif : `OneCondition` (feuille `sensor is Signal`), `NotCondition` (nœud unaire `not`) et `BinaryCondition` (nœud binaire `left`, `right`, `operator` `and`|`or`). Cette structure se traduit directement par un parcours récursif en C++.

*Note d'implémentation (`kernels/jvm` / Groovy) :* afin de préserver la rétrocompatibilité avec les scripts existants du noyau Java (`Switch.groovy`, `SwitchTemporal.groovy`), trois adaptations mineures ont été conservées côté JVM : `LCD` hérite directement de `Brick`, `Action` reste la classe concrète des actionneurs digitaux (`DisplayAction extends Action`), et `ConditionTransition` spécialise `Transition` en portant une `Condition`.

---

### 2.2 Syntaxe concrète

#### External DSL — Forme eBNF (Langium)
```ebnf
App               ::= 'app' ID 'initial' 'state' ID '{'
                          'bricks' Brick+
                          'states' State+
                      '}' ;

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
Le parenthésage obligatoire de `BinaryCondition` rend la grammaire strictement **LL(1)** (sans ambiguïté de priorité entre `and` et `or`), tout en permettant l'imbrication arbitraire de `not`, `and` et `or`.

#### Internal DSL — Syntaxe embarquée (Groovy)
La syntaxe Groovy exploite les *command chains* et *closures* pour les déclarations et actions, et un *builder* chaîné (`becomes(...).and(...).or(...).not()`) pour les conditions composées :
```groovy
sensor "button" pin 10
actuator "led" pin 11
lcd "screen" bus 1

state "lit" means led becomes high and screen shows "led := ", led
initial "lit"

from "lit" to "off" when becomes("button", high)
export "AppName"
```

---

### 2.3 Validation statique (commune aux deux implémentations)

Implémentée dans `arduino-ml-validator.ts` (Langium) et `ModelValidator.groovy` (Groovy), la validation vérifie la réalisabilité du modèle sur la plateforme Arduino Uno + shield *Electronic Bricks* :

| Règle | Sévérité | Comportement |
|---|---|---|
| Unicité des noms de briques et d'états | `error` | Bloque la génération `.ino` |
| Pins digitaux dans `D8..D12` et sans doublon | `error` | Bloque la génération `.ino` |
| Bus LCD valide (`1` ou `2`) et unique | `error` | Bloque la génération `.ino` |
| Conflit de pins avec le bus LCD (`BUS 1`: `8,9` ; `BUS 2`: `10..12`) | `error` | Bloque la génération `.ino` |
| Message LCD `<= 32` caractères (incluant `+3` pour `ON`/`OFF`) | `error` | Bloque la génération `.ino` |
| Interdiction d'afficher l'état d'un `LCD` | `error` | Bloque la génération `.ino` |
| États inatteignables depuis `initial` & auto-transitions bloquantes | `warning` | Alerte l'utilisateur sans bloquer |
| Majuscule initiale sur le nom de l'application | `warning` | Convention de nommage |

En cas d'`error`, la génération est interrompue (code de sortie `1` dans la CLI Langium, `IllegalStateException` dans Groovy).

---

## 3. Extension « Supporting the LCD screen » et implémentation

L'extension cible l'écran **LCD 1602** (`16×2` caractères, contrôleur HD44780) branché via la nappe 10 broches sur les ports `BUS 1` ou `BUS 2` du shield *Electronic Bricks*.

### 3.1 Contraintes matérielles & Validation
* **Allocation des bus :** `BUS 1` utilise `D2..D8` (et réserve physiquement `D8, D9` sur le shield, laissant `D10..D12` et `A1..A5` libres — configuration privilégiée) ; `BUS 2` utilise `D10..D13` et `A0..A2` (bloquant `D10..D12`). Le validateur enregistre d'abord les pins réservés par chaque `LCD`, puis rejette toute brique digitale entrant en conflit.
* **Vérification statique de longueur :** un `DisplayAction` contenant un texte constant et une brique optionnelle a une longueur maximale statique de `text.length + 3` (`"OFF"` étant le pire cas sur 3 caractères). Tout message dépassant `32` caractères (`16×2`) est rejeté avant génération.

### 3.2 Génération du code Arduino (`.ino`)
* **Initialisation :** ajout conditionnel de `#include <LiquidCrystal.h>` en tête de fichier, déclaration `LiquidCrystal <name>(<pins>);` selon le bus, et `<name>.begin(16, 2);` dans `setup()`.
* **Affichage sans scintillement :** au lieu d'appeler `lcd.clear()` à chaque itération de `loop()`, le générateur pré-calcule les deux écrans complets de 32 caractères (`ON` et `OFF`), complétés par des espaces, puis émet un `setCursor(0, row)` / `print(...)` par ligne.
* **Non-coupure de `ON`/`OFF` :** si l'état `ON`/`OFF` chevauche la limite des 16 caractères entre la ligne 0 et la ligne 1, le générateur complète la ligne 0 par des espaces et place l'état en début de ligne 1.
* **Lecture unifiée capteur/actionneur :** l'état affiché est évalué par `digitalRead(pin) == HIGH ? lineOn : lineOff`, ce qui fonctionne à la fois pour un `Sensor` (`INPUT`) et pour un `DigitalActuator` (`OUTPUT`, la lecture d'un pin en sortie sur ATmega328 renvoyant le dernier niveau écrit).
* **Anti-rebond et négation (`not`) :** dans les transitions composées, les `BounceGuard` (200 ms) sont évalués **hors** de l'expression booléenne (`if ((<condition>) && guard1 && guard2)`) afin qu'une négation `!(...)` n'inverse jamais l'anti-rebond.

---

## 4. Scénarios implémentés & Validation matérielle

Les **9 scénarios** suivants ont été implémentés dans les deux langages (`.aml` dans `externals/langium/ArduinoML/demo/` et `.groovy` dans `embeddeds/groovy/GroovuinoML/scripts/`), générés en `.ino`, et **tous testés physiquement** sur la carte Arduino Uno équipée du shield *Electronic Bricks*, de LEDs, d'un buzzer, de boutons et de l'écran LCD 1602 :

| Scénario | Objectif couvert |
|---|---|
| `1SimpleAlarm` | Basic 1 : bouton maintenu → LED + buzzer ON, relâché → OFF |
| `2DualCheckAlarm` | Basic 2 : 2 boutons simultanés (`and`) → buzzer ON, 1 relâché (`or`) → OFF |
| `3StateAlarm` | Basic 3 : bascule d'état ON/OFF à chaque appui |
| `4MultiStateAlarm` | Basic 4 : cycle à 3 états (`ready` → `buzz` → `led` → `ready`) |
| `5Not`, `6TestLimites` | Validation de l'imbrication complexe de `not`, `and`, `or` |
| `7LcdDisplay` | LCD : messages constants multi-lignes (jusqu'à 32 caractères) |
| `8LcdBrickState` | LCD : état dynamique d'une LED et d'un bouton + gestion du retour à la ligne |
| `9LcdStatus` | **Scénario d'acceptation LCD** : texte fixe + état `led` + état `button` sur 3 états |

### Exemple comparatif — Scénario d'acceptation LCD (`9LcdStatus`)

**Langium (`9LcdStatus.aml`) :**
```text
app LcdStatus initial state ready {
    bricks
        Sensor button : 10
        Actuator led : 11
        LCD screen : bus 1
    states
        ready { led <= LOW   screen <= "Press the button"   button is HIGH => lit }
        lit   { led <= HIGH  screen <= "led := " + led      button is HIGH => watch }
        watch { led <= LOW   screen <= "button := " + button button is HIGH => ready }
}
```

**Groovy (`9LcdStatus.groovy`) :**
```groovy
sensor "button" pin 10
actuator "led" pin 11
lcd "screen" bus 1

state "ready" means led becomes low and screen shows "Press the button"
state "lit" means led becomes high and screen shows "led := ", led
state "watch" means led becomes low and screen shows "button := ", button
initial "ready"

from "ready" to "lit" when becomes("button", high)
from "lit" to "watch" when becomes("button", high)
from "watch" to "ready" when becomes("button", high)
export "LcdStatus"
```

**Extrait du code Arduino généré (identique fonctionnellement dans les deux DSL) :**
```cpp
#include <LiquidCrystal.h>
...
LiquidCrystal screen(2, 3, 4, 5, 6, 7, 8); // bus 1
...
case lit:
    digitalWrite(11, HIGH);
    screen.setCursor(0, 0);
    screen.print(digitalRead(11) == HIGH ? "led := ON       " : "led := OFF      ");
    screen.setCursor(0, 1);
    screen.print("                ");
    buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
    if ((digitalRead(10) == HIGH) && buttonBounceGuard) {
        buttonLastDebounceTime = millis();
        currentState = watch;
    }
break;
```

---

## 5. Analyse critique & Retour d'expérience

### 5.1 Pertinence d'un DSL pour ArduinoML
* **Apports :** Un DSL est particulièrement adapté au domaine ArduinoML : un modèle de 15 lignes génère 50 à 70 lignes de C++ répétitif (gestion d'`enum`, `pinMode`, anti-rebond `millis()`, formatage 2×16 du LCD). Surtout, la **validation statique** capture des erreurs matérielles critiques (conflit de pin entre le bus LCD et un capteur, texte tronqué à l'écran, pin hors `D8..D12`) bien avant le téléversement.
* **Limites :** L'abstraction atteint vite ses bornes si l'utilisateur veut sortir du cadre prévu (transitions multiples par état, briques analogiques, gestion fine de la mémoire ou d'interruptions). Chaque nouveau besoin matériel impose d'étendre à la fois la syntaxe, le validateur et le générateur.

### 5.2 Choix technologiques et retour d'expérience

#### External DSL : Langium
* **Pourquoi ce choix :** Un membre de l'équipe connaissant déjà **Lex/Yacc**, nous avons écarté cette piste trop bas niveau en C (AST manuel, gestion mémoire, pas d'outillage éditeur). **Xtext** (stack Java/Eclipse) était plus lourd à déployer et **MPS** (projectionnel) moins naturel pour du versioning Git classique. **Langium** combine une grammaire eBNF déclarative avec un écosystème TypeScript moderne générant automatiquement parseur, AST typé, cross-références (`[Brick:ID]`, `[State:ID]`) et serveur de langage (**LSP**) dans VS Code.
* **Retour d'expérience :** Très productif pour la validation statique et la maintenance grâce au typage TypeScript. La principale difficulté rencontrée a été la conception d'une grammaire **LL(1)** sans ambiguïté pour `and`/`or`/`not` : imposer les parenthèses sur `BinaryCondition` a fortement simplifié l'AST, l'UML et le générateur.

#### Internal DSL : Groovy
* **Pourquoi ce choix :** Nous voulions une syntaxe déclarative proche d'un langage externe grâce aux *command chains* et *closures* (plus expressifs qu'une *Fluent API* Java/TS ou que l'indentation Python), tout en nous appuyant sur `GroovuinoML`/`kernels/jvm` et en profitant du projet pour **découvrir un nouveau langage** et sa métaprogrammation.
* **Retour d'expérience :** La syntaxe est très lisible pour les briques et les actions (`led becomes high and screen shows "led := ", led`). Deux limites ont toutefois émergé :
  1. **Expressions booléennes imbriquées :** les *command chains* Groovy deviennent fragiles avec des parenthèses et négations imbriquées, ce qui a conduit à un style chaîné plus verbeux (`becomes("button1", high).and(...)`) moins naturel que notre syntaxe Langium.
  2. **Outillage et validation :** la dépendance du projet de base à **Groovy 2.3 / JDK 8** a posé des problèmes de portabilité résolus par une image **Docker** (`maven:3.9.9-eclipse-temurin-8`). De plus, la validation ne s'exécute qu'au lancement du script (`export`), sans feedback temps réel dans l'éditeur contrairement au LSP de Langium.

| Critère | Langium (External) | Groovy (Internal) |
|---|---|---|
| Liberté syntaxique | Totale (eBNF dédiée) | Contrainte par le langage hôte |
| Support éditeur & validation | Temps réel (LSP VS Code) | À l'exécution du script (`export`) |
| Coût de mise en place | Faible (Node.js / TS) | Moyen (JDK 8 / Maven → Docker) |
| Maintenabilité de la sémantique | Très bonne (AST TS fortement typé) | Bonne (`kernels/jvm` + Visitor Java) |

---

## 6. Répartition des responsabilités

* **Travail collectif (Alexis, Corentin, Virgile) :** réflexion initiale sur le langage, conception et réalisation du modèle de domaine (diagramme de classes UML), définition des fonctionnalités de l'extension LCD et choix technologiques (Langium + Groovy).
* **Alexis Martini :** extension des conditions booléennes dans Langium (`and`/`or`/`not`, refonte `AbstractCondition`/`BinaryCondition`), implémentation du validateur Langium (`arduino-ml-validator.ts`, dont les conflits de pins BUS), tests matériels sur Arduino Uno, rédaction du rapport.
* **Virgile Lassagne :** conception et implémentation de l'extension LCD dans Langium (`DigitalActuator | LCD`, `DisplayAction` texte constant et état dynamique `ON`/`OFF`, validation longueur `<= 32` et bus, générateur `LiquidCrystal` 2×16 sans scintillement, scénarios `7LcdDisplay`, `8LcdBrickState`, `9LcdStatus`).
* **Corentin Veillard :** mise en place initiale des premiers scénarios (`exo1`), implémentation complète de l'Internal DSL **Groovy** (`kernels/jvm`, `GroovuinoMLBasescript.groovy`, `ModelValidator.groovy`, `ToWiring.java`), portage des 9 scénarios `.groovy`, et conteneurisation **Docker** (JDK 8 + Maven) pour la génération reproductible des `.ino`.
