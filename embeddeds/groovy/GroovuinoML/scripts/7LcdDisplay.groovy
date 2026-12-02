actuator "red_led" pin 11
sensor "button" pin 10
lcd "screen" bus 1

state "off" means red_led becomes low and screen shows "Hello, World!"
state "on" means red_led becomes high and screen shows "red light := ON push to turn off"

initial "off"

from "off" to "on" when becomes("button", high)
from "on" to "off" when becomes("button", high)

export "LcdDisplay"
