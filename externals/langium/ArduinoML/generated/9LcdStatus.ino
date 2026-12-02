
//Wiring code generated from an ArduinoML model
// Application name: LcdStatus

#include <LiquidCrystal.h>

long debounce = 200;
enum STATE {ready, lit, watch};

STATE currentState = ready;
LiquidCrystal screen(2, 3, 4, 5, 6, 7, 8); // bus 1

bool buttonBounceGuard = false;
long buttonLastDebounceTime = 0;

            

	void setup(){
		pinMode(10, INPUT); // button [Sensor]
		pinMode(11, OUTPUT); // led [Actuator]
		screen.begin(16, 2); // screen [LCD]
	}
	void loop() {
			switch(currentState){

				case ready:
					digitalWrite(11,LOW);
					screen.setCursor(0, 0);
					screen.print("Press the button");
					screen.setCursor(0, 1);
					screen.print("                ");
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(10) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = lit;
					}
		
				break;
				case lit:
					digitalWrite(11,HIGH);
					screen.setCursor(0, 0);
					screen.print(digitalRead(11) == HIGH ? "led := ON       " : "led := OFF      ");
					screen.setCursor(0, 1);
					screen.print("                ");
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(10) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = watch;
					}
		
				break;
				case watch:
					digitalWrite(11,LOW);
					screen.setCursor(0, 0);
					screen.print(digitalRead(10) == HIGH ? "button := ON    " : "button := OFF   ");
					screen.setCursor(0, 1);
					screen.print("                ");
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(10) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = ready;
					}
		
				break;
		}
	}
	
