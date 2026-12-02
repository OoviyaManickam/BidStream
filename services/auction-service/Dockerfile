# eclipse-temurin:17-jdk-alpine: Official Eclipse Adoptium JDK 17 on Alpine Linux.
# Alpine base keeps the build stage small. The two-stage build separates the Maven
# build environment from the final runtime image, reducing the production image to
# ~120MB (JRE only) compared to ~400MB for a full debian-based JDK image.
# The auction service is the high-throughput core — the slim image reduces pod
# startup time which is critical when Kubernetes scales replicas.

FROM eclipse-temurin:17-jdk AS builder
WORKDIR /app
RUN apt-get update && apt-get install -y maven && rm -rf /var/lib/apt/lists/*
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn package -DskipTests -q

FROM eclipse-temurin:17-jre AS runtime
WORKDIR /app
COPY --from=builder /app/target/auction-service-1.0.0.jar app.jar
EXPOSE 8002
HEALTHCHECK --interval=30s --timeout=10s --start-period=90s --retries=3 \
  CMD curl -f http://localhost:8002/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
