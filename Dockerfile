# GaadiGo web app for Render (or any Docker host).
# Stage 1 compiles the code with the JDK and runs SelfCheck; the build fails if a check fails.
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY src ./src
RUN mkdir out \
 && javac --release 17 -Xlint:all -d out $(find src -name "*.java") \
 && java -ea -cp out com.gaadigo.SelfCheck

# Stage 2 runs the server with only the Java runtime (a smaller image).
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/out ./out
COPY webapp ./webapp
# Render sets PORT; 8080 is used if nothing sets it.
ENV PORT=8080
EXPOSE 8080
CMD ["java", "-cp", "out", "com.gaadigo.web.WebServer"]
