actuator "buzzer" pin 12
sensor "button1" pin 10
sensor "button2" pin 11

state "off" means buzzer becomes low
state "on" means buzzer becomes high

initial "off"

from "off" to "on" when becomes("button1", low).not().not().and(becomes("button2", high)).not()
from "on" to "off" when becomes("button1", low).or(becomes("button2", low))

export "RedButton"
