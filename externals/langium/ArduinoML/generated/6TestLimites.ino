
//Wiring code generated from an ArduinoML model
// Application name: RedButton

long debounce = 200;
enum STATE {off, on};

STATE currentState = off;

bool button1BounceGuard = false;
long button1LastDebounceTime = 0;

            

bool button2BounceGuard = false;
long button2LastDebounceTime = 0;

            

	void setup(){
		pinMode(12, OUTPUT); // buzzer [Actuator]
		pinMode(10, INPUT); // button1 [Sensor]
		pinMode(11, INPUT); // button2 [Sensor]
	}
	void loop() {
			switch(currentState){

				case off:
					digitalWrite(12,LOW);
		 			button1BounceGuard = millis() - button1LastDebounceTime > debounce;
		 			button2BounceGuard = millis() - button2LastDebounceTime > debounce;
					if( ((!(((!(((digitalRead(10) == HIGH || !(digitalRead(10) == LOW)))) || !(((!(digitalRead(11) == LOW) && ((digitalRead(11) == HIGH || !(digitalRead(10) == HIGH))))))))) && !(!(!(((!(digitalRead(10) == HIGH) || digitalRead(11) == LOW))))))) && button1BounceGuard && button2BounceGuard) {
						button1LastDebounceTime = millis();
						button2LastDebounceTime = millis();
						currentState = on;
					}
		
				break;
				case on:
					digitalWrite(12,HIGH);
		 			button1BounceGuard = millis() - button1LastDebounceTime > debounce;
		 			button2BounceGuard = millis() - button2LastDebounceTime > debounce;
					if( (((digitalRead(10) == LOW) || (digitalRead(11) == LOW))) && button1BounceGuard && button2BounceGuard) {
						button1LastDebounceTime = millis();
						button2LastDebounceTime = millis();
						currentState = off;
					}
		
				break;
		}
	}
	
