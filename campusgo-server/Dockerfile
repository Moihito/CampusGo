FROM eclipse-temurin:17-jdk-jammy AS build

WORKDIR /workspace

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -DskipTests dependency:go-offline

COPY src src
RUN ./mvnw -DskipTests package && \
    JAR_FILE="$(find target -maxdepth 1 -name '*.jar' ! -name '*sources.jar' ! -name '*javadoc.jar' | head -n 1)" && \
    cp "$JAR_FILE" /workspace/app.jar

FROM eclipse-temurin:17-jre-alpine

RUN apk add --no-cache curl && \
    addgroup -S campusgo && \
    adduser -S campusgo -G campusgo

WORKDIR /app

ENV SPRING_PROFILES_ACTIVE=docker

COPY --from=build /workspace/app.jar /app/app.jar

USER campusgo

EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=40s --retries=10 \
  CMD curl --fail --silent http://localhost:8080/api/health > /dev/null || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
