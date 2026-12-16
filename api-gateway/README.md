# API Gateway

Single entry point for all client requests into the E-commerce microservices
system, built with Spring Cloud Gateway.

## Overview

The API Gateway routes incoming HTTP requests to the appropriate backend
microservice, acting as a reverse proxy and central access point. Clients
only need to know the gateway's address—not individual service ports.

## Tech Stack

- Java 17
- Spring Boot 3.4.3
- Spring Cloud 2024.0.1
- Spring Cloud Gateway (MVC variant)
- Netflix Eureka Client (for service discovery)
- Gradle 8.x

## Port

| Service | Port |
|---|---|
| API Gateway | **8080** |

## Running the Service

### Prerequisites

- Java 17 JDK
- Gradle 8.x
- `service-registry` running on `:8761`

### Start the Gateway

```bash
cd api-gateway
./gradlew bootRun
