# ---- Build ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests
# ---- Run ----
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd -r -u 1001 cilove && mkdir -p /data/photos && chown -R cilove /data
COPY --from=build /app/target/cilove-1.0.0.jar app.jar
USER cilove
EXPOSE 8080
ENTRYPOINT ["java","-Djava.awt.headless=true","-XX:MaxRAMPercentage=75","-jar","app.jar"]
