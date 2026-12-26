FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY docker-maven-settings.xml /root/.m2/settings.xml
COPY pom.xml .
RUN mvn -B -s /root/.m2/settings.xml dependency:go-offline || true
COPY src ./src
RUN mvn -B -s /root/.m2/settings.xml clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN mkdir -p /app/data
COPY --from=build /build/target/easy-data-backend-*.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
