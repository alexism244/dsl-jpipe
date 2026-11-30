grammar ArduinoMl

entry App:
	'app' name=ID 'initial' 'state' initial=[State:ID]
	'{'
		'bricks'
		bricks+=Brick
		(bricks+=Brick)* 
		
		'states'
		states+=State
		( states+=State)* 		
	'}';

Brick :
	(Actuator | Sensor);

Actuator :
	DigitalActuator | LCD;

DigitalActuator :
	'Actuator' name=ID ':' outputPin=INT;

LCD :
	'LCD' name=ID ':' 'bus' bus=INT;

Sensor :
	{infer Sensor}
	'Sensor'  name=ID ':' inputPin=INT;
	
State :
	name=ID '{'
		actions+=Action
		(actions+=Action)* 
		transition=Transition
	'}';

Action :
	ActuatorAction | DisplayAction;

ActuatorAction :
	actuator=[DigitalActuator:ID] '<=' value=Signal;

DisplayAction :
	lcd=[LCD:ID] '<=' text=STRING ('+' brick=[Brick:ID])?;

Transition :
	condition=AbstractCondition '=>' next=[State:ID];

AbstractCondition :
	OneCondition | NotCondition | BinaryCondition ;

BinaryCondition :
	'(' left=AbstractCondition operator=('and' | 'or') right=AbstractCondition ')';

NotCondition :
	'not' condition=AbstractCondition;

OneCondition :
	sensor=[Sensor:ID] 'is' value=Signal;

Signal:
    value=(HIGH | LOW);
terminal HIGH : 'HIGH';
terminal LOW : 'LOW';

hidden terminal WS: /\s+/;
terminal ID: /[_a-zA-Z][\w_]*/;
terminal INT returns number: /[0-9]+/;
terminal STRING: /"[^"]*"|'[^']*'/;

hidden terminal ML_COMMENT: /\/\*[\s\S]*?\*\//;
hidden terminal SL_COMMENT: /\/\/[^\n\r]*/;
