FROM eclipse-temurin:25-jdk

WORKDIR /app

COPY /target/ledger-service-1.0-SNAPSHOT.jar /app/app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]

