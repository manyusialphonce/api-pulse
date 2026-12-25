FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 appuser
COPY --from=build /workspace/target/api-pulse-0.1.0.jar app.jar
USER appuser
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["sh","-c","exec java ${JAVA_OPTS:-} -XX:ActiveProcessorCount=1 -XX:+UseSerialGC -XX:MaxRAMPercentage=60.0 -Djava.security.egd=file:/dev/./urandom -jar /app/app.jar"]
