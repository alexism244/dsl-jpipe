
//Wiring code generated from an ArduinoML model
// Application name: RedButton

long debounce = 200;
enum STATE {ready, buzz, led};

STATE currentState = ready;

bool buttonBounceGuard = false;
long buttonLastDebounceTime = 0;

            

	void setup(){
		pinMode(12, OUTPUT); // red_led [Actuator]
		pinMode(11, OUTPUT); // buzzer [Actuator]
		pinMode(10, INPUT); // button [Sensor]
	}
	void loop() {
			switch(currentState){

				case ready:
					digitalWrite(12,LOW);
					digitalWrite(11,LOW);
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(10) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = buzz;
					}
		
				break;
				case buzz:
					digitalWrite(12,LOW);
					digitalWrite(11,HIGH);
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(10) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = led;
					}
		
				break;
				case led:
					digitalWrite(12,HIGH);
					digitalWrite(11,LOW);
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(10) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = ready;
					}
		
				break;
		}
	}
	
