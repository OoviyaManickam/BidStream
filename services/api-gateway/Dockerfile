# eclipse-temurin:17-jdk-alpine: Official Eclipse Adoptium JDK 17 on Alpine Linux.
# Spring Cloud Gateway uses the reactive (WebFlux) stack — not MVC. Alpine JRE is
# sufficient at runtime; the final image is ~110MB, well-suited for a gateway pod
# that proxies requests and does not perform CPU-intensive work.

FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /app
RUN apk add --no-cache maven
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn package -DskipTests -q

FROM eclipse-temurin:17-jre-alpine AS runtime
WORKDIR /app
COPY --from=builder /app/target/api-gateway-1.0.0.jar app.jar
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
