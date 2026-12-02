actuator "red_led" pin 12
actuator "buzzer" pin 11
sensor "button" pin 10

state "ready" means red_led becomes low and buzzer becomes low
state "buzz" means red_led becomes low and buzzer becomes high
state "led" means red_led becomes high and buzzer becomes low

initial "ready"

from "ready" to "buzz" when becomes("button", high)
from "buzz" to "led" when becomes("button", high)
from "led" to "ready" when becomes("button", high)

export "RedButton"
