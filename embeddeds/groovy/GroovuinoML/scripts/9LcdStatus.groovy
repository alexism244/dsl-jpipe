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
