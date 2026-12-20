FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY shared shared
COPY services services
RUN mkdir -p /out && javac -d /out $(find shared services -name '*.java')

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /out /app/classes
COPY data/cells.csv /app/data/cells.csv
ENV CDR_STORE=/app/store/cdr.jsonl CDR_CELLS=/app/data/cells.csv
# main class is chosen per service in docker-compose.yml
ENTRYPOINT ["java", "-cp", "/app/classes"]
