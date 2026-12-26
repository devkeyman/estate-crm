# 계획서 9.3: gradle:8-jdk21로 빌드 → eclipse-temurin:21-jre-alpine로 실행
FROM gradle:8-jdk21 AS build
WORKDIR /app
# 빌드 설정만 먼저 복사해 의존성 레이어를 캐시한다(소스만 바뀌면 이 단계는 재사용).
COPY build.gradle.kts settings.gradle.kts ./
RUN gradle dependencies --no-daemon --configuration runtimeClasspath > /dev/null
COPY src ./src
# 테스트는 Testcontainers(Docker)가 필요하므로 이미지 빌드에서는 건너뛴다. 로컬에서 ./gradlew test로 확인한다.
RUN gradle bootJar --no-daemon -x test

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /app/build/libs/app.jar app.jar
USER app
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -Duser.timezone=Asia/Seoul"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
