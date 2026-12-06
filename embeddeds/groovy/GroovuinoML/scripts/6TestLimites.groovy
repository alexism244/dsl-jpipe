actuator "buzzer" pin 12
sensor "button1" pin 10
sensor "button2" pin 11

state "off" means buzzer becomes low
state "on" means buzzer becomes high

initial "off"

from "off" to "on" when becomes("button1", high).or(becomes("button1", low).not()).not().or(becomes("button2", low).not().and(becomes("button2", high).or(becomes("button1", high).not())).not()).not().and(becomes("button1", high).not().or(becomes("button2", low)).not().not().not())

from "on" to "off" when becomes("button1", low).or(becomes("button2", low))

export "RedButton"
