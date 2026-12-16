# Service Registry

Netflix Eureka service discovery server for the E-commerce microservices system.

## Overview

This service acts as the central registry where all microservices register
themselves and discover each other. It is the **first service that must be
started** before any other microservice.

## Tech Stack

- Java 17
- Spring Boot 3.4.3
- Spring Cloud 2024.0.1
- Netflix Eureka Server
- Gradle 8.x

## Port

| Service | Port |
|---|---|
| Service Registry | **8761** |

## Running the Service

### Prerequisites

- Java 17 JDK
- Gradle 8.x

### Start the Registry

```bash
cd service-registry
./gradlew bootRun
