#!/usr/bin/env bash
# Starts every service in the REQUIRED order (needs Maven + JDK 21).
# First build once:  mvn clean install -DskipTests
set -e
run() { (cd "$1" && mvn -q spring-boot:run > "../logs/$1.log" 2>&1 &) ; echo "started $1"; }
mkdir -p logs
run discovery-server; sleep 25
run config-server;    sleep 20
run auth-service; run doctor-service; run patient-service; run pharmacy-service
sleep 30
run api-gateway
echo "All started. Eureka dashboard: http://localhost:8761   Gateway: http://localhost:8080"
