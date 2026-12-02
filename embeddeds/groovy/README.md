# GroovuinoML 
# ArduinoML implementation using Groovy

This project is a quick and dirty implementation of the ArduinoML language using Groovy as a host language.
(Note: groovy means fashionable and exciting)

## Intentions

  * Have the easiest syntax possible, undestandable by any "domain" person (ie. knows what is a sensor, button...)
  * Mix Java and Groovy code to proove it can be used in a Java based application
  * Use method chaining and Groovy's flexible syntax
  * The code could have been shorter in a single file but it is always better to separate the different key parts of the DSL

## Limitations

  * Code completion will not be supported by default by Eclipse. But it is possible to create the associated DSL Descriptor (https://spring.io/blog/2011/05/09/better-dsl-support-in-groovy-eclipse). The DSLD file that you can find in this project works but is not complete. This is more an example than a perfect implementation.
  * The syntax could be improved by using some meta-programming capabilities of Groovy and redefining some reserved keywords like 
  `is`

## Syntax example

```Groovy
sensor "button" pin 9
actuator "led" pin 12

state "on" means led becomes high
state "off" means led becomes low

initial off

from on to off when button becomes high
from off to on when button becomes high

export "Switch!"
```

## Another example
```Groovy
sensor "button" pin 9
actuator "led1" pin 12
actuator "led2" pin 13
actuator "led3" pin 14

state "on" means led1 becomes high and led3 becomes high
state "off" means led1 becomes low and led2 becomes low and led3 becomes low

initial off

from on to off when button becomes high
from off to on when button becomes high

export "Switch!"
```

## An even better example with latest commit, to allow using "" to access values, making the syntax more homogeneous:
```Groovy
sensor "button" pin 9
actuator "led1" pin 12
actuator "led2" pin 13
actuator "led3" pin 14

state "on" means "led1" becomes "high" and "led3" becomes "high"
state "off" means "led1" becomes "low" and "led2" becomes "low" and "led3" becomes "low"

initial "off"

from "on" to "off" when "button" becomes "high"
from "off" to "on" when "button" becomes "high"

export "Switch!"
```

## Requirements

  * The project is delivered as a maven 3 artefact
  * The code relies on the [JVM kernel](https://github.com/mosser/ArduinoML-kernel/tree/master/kernels/jvm) defined in this repository 
    * `mvn install` it before compiling or running this example
  * This project uses Groovy 2.3 (`groovy-eclipse-compiler`), which **requires a JDK 8**.
    Maven must therefore be launched with JDK 8 as `JAVA_HOME` (the Groovy compiler runs in the Maven JVM).
    * On Linux, `./build.sh` auto-detects a JDK 8 (override with `JDK8_HOME=/path/to/jdk8`).
  * (The code can be compiled using `mvn clean install`)
  * Or an executable jar can be built using `mvn clean compile assembly:single`
  * Then, to run the Switch example:
    * `java -jar target\dsl-groovy-1.0-jar-with-dependencies.jar scripts\Switch.groovy`
  * ... it is also possible to use the .bat files build.bat and run.bat (Windows)
## New features (Langium-compatible)

The DSL now covers everything the Langium ArduinoML language supports
(`externals/langium/ArduinoML`): composite conditions, LCD screens and
display actions. Existing scripts keep working unchanged.

### Composite transitions

Conditions are built chained from a `becomes(sensor, signal)` builder:
`.and(...)`, `.or(...)`, `.not()`.

```Groovy
sensor "button1" pin 10
sensor "button2" pin 11
actuator "buzzer" pin 12

state "off" means buzzer becomes low
state "on" means buzzer becomes high

initial "off"

from "off" to "on" when becomes("button1", high).and(becomes("button2", high))
from "on" to "off" when becomes("button1", low).or(becomes("button2", low))

export "RedButton"
```

### LCD screens and display actions

Declare an `LCD` brick with a bus (`bus 1` or `bus 2`, matching the
Electronic Bricks chassis) and display texts inside states with
`screen shows "text"`. Append a brick to the shows call to render the
live ON/OFF state of a sensor or an actuator on the second line; only
sensors and actuators can be shown.

```Groovy
lcd "screen" bus 1
sensor "button" pin 10
actuator "red_led" pin 11

state "off" means red_led becomes low and screen shows "Hello, World!"
state "on" means red_led becomes high and screen shows "red light := ", red_led

initial "off"

from "off" to "on" when becomes("button", high)
from "on" to "off" when becomes("button", high)

export "LcdDisplay"
```

The sketch uses `<LiquidCrystal.h>` and emits
`LiquidCrystal <lcd>(<pins>);` with the pins tied to the bus, `begin(16, 2)`
in setup and per-row `setCursor(0, row)` / `print(row)` in the states —
for both static texts and brick-state ON/OFF cells. An ON/OFF that would
straddle the two rows is moved to the second row, exactly like the Langium
generator.

### Validation

`export` prints the sketch to STDOUT, but validation diagnostics go to
STDERR (same order and language as the Langium `arduino-ml-validator.ts`):
app-name capitalization (warning), duplicate brick / state names (error),
reserved pins of the LCD bus, pin range 8-12, duplicate pins (error), LCD
bus 1 or 2 (error), display length and displayed-brick-is-not-LCD
(error), unreachable states and self-transitions (warning). The sketch is
generated anyway when errors are present, so the output is always inspectable.

The examples in `scripts/` map 1-to-1 to the Langium demos:
`./run.sh scripts/2DualCheckAlarm.groovy`, `5Not.groovy`, `6TestLimites.groovy`,
`7LcdDisplay.groovy`, `8LcdBrickState.groovy`, `9LcdStatus.groovy`, and the
`1SimpleAlarm`, `4MultiStateAlarm` legacy examples (`Switch.groovy`,
`Switch2.groovy`, `SwitchTemporal.groovy`).
