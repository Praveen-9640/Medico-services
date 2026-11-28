@echo off
REM Starts every service in the REQUIRED order (needs Maven + JDK 21 on PATH).
REM First build once:  mvn clean install -DskipTests
echo Starting Discovery Server (8761)...
start "discovery-server" cmd /k "cd discovery-server && mvn spring-boot:run"
timeout /t 25 >nul
echo Starting Config Server (8888)...
start "config-server" cmd /k "cd config-server && mvn spring-boot:run"
timeout /t 20 >nul
echo Starting business services...
start "auth-service" cmd /k "cd auth-service && mvn spring-boot:run"
start "doctor-service" cmd /k "cd doctor-service && mvn spring-boot:run"
start "patient-service" cmd /k "cd patient-service && mvn spring-boot:run"
start "pharmacy-service" cmd /k "cd pharmacy-service && mvn spring-boot:run"
timeout /t 30 >nul
echo Starting API Gateway (8080)...
start "api-gateway" cmd /k "cd api-gateway && mvn spring-boot:run"
