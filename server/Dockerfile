# Образ сервера ShopMate для розгортання (розділ 10).
# Етап 1: збірка запускного пакета командою installDist.
FROM gradle:8.14.3-jdk21 AS build
WORKDIR /src
COPY . .
RUN gradle installDist --no-daemon

# Етап 2: лише середовище виконання Java і зібраний пакет.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/build/install/shopmate-server/ /app/
EXPOSE 8080
ENV JAVA_OPTS="-Dfile.encoding=UTF-8 -Xmx512m"
CMD ["/app/bin/shopmate-server"]
