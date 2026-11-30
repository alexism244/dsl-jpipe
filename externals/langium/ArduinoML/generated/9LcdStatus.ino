
//Wiring code generated from an ArduinoML model
// Application name: LcdStatus

long debounce = 200;
enum STATE {ready, lit, watch};

STATE currentState = ready;

#include <LiquidCrystal.h>
LiquidCrystal screen(10, 11, 12, 13, 14, 15, 16); // bus 2

bool buttonBounceGuard = false;
long buttonLastDebounceTime = 0;

            

	void setup(){
		pinMode(8, INPUT); // button [Sensor]
		pinMode(9, OUTPUT); // led [Actuator]
		screen.begin(16, 2); // screen [LCD]
	}
	void loop() {
			switch(currentState){

				case ready:
					digitalWrite(9,LOW);
					screen.setCursor(0, 0);
					screen.print("Press the button");
					screen.setCursor(0, 1);
					screen.print("                ");
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(8) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = lit;
					}
		
				break;
				case lit:
					digitalWrite(9,HIGH);
					screen.setCursor(0, 0);
					screen.print(digitalRead(9) == HIGH ? "led := ON       " : "led := OFF      ");
					screen.setCursor(0, 1);
					screen.print("                ");
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(8) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = watch;
					}
		
				break;
				case watch:
					digitalWrite(9,LOW);
					screen.setCursor(0, 0);
					screen.print(digitalRead(8) == HIGH ? "button := ON    " : "button := OFF   ");
					screen.setCursor(0, 1);
					screen.print("                ");
		 			buttonBounceGuard = millis() - buttonLastDebounceTime > debounce;
					if( (digitalRead(8) == HIGH) && buttonBounceGuard) {
						buttonLastDebounceTime = millis();
						currentState = ready;
					}
		
				break;
		}
	}
	
