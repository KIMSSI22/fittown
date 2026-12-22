# 백엔드 운영 이미지. docker-compose.prod.yml 에서 빌드한다.
# API 키(application-secret.yml)는 이미지에 넣지 않고, 실행할 때 /app/config 에 연결한다.

# 1단계: jar 빌드 (테스트는 DB가 필요해서 여기서는 건너뛴다. MR 전에 로컬에서 돌린다)
FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B package -DskipTests

# 2단계: 실행 (JRE만)
FROM eclipse-temurin:17-jre
WORKDIR /app
ENV TZ=Asia/Seoul
COPY --from=build /src/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]