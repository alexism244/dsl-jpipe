sensor "button" pin 10
actuator "red_led" pin 11
lcd "screen" bus 1

state "off" means red_led becomes low and screen shows "red light := ", red_led
state "on" means screen shows "push button := ", button and red_led becomes high

initial "off"

from "off" to "on" when becomes("button", high)
from "on" to "off" when becomes("button", high)

export "LcdBrickState"
