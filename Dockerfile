FROM node:20.18.0-bookworm-slim@sha256:28fbbb764069c698ead61d6a739a7615e8f0e07a4b8fe1473ceca70c1c3d6aaa AS web-build
WORKDIR /app/web
COPY web/package.json web/package-lock.json ./
RUN npm ci
COPY web/ ./
COPY tests/web/ /app/tests/web/
RUN npm test
RUN npm run build

FROM eclipse-temurin:21-jdk@sha256:c861c938f5ca89b5f2c22ac53d1dc270a1b029bace4fbccb6aa7966d569656d0 AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
COPY tests/java/ tests/java/
COPY --from=web-build /app/web/dist/ src/main/resources/static/
RUN chmod +x mvnw && ./mvnw -B -ntp verify

FROM eclipse-temurin:21-jre@sha256:6685f53f44eb3e4878625c6995e05384066e9d400df2eb18fcc7888740492ec7
WORKDIR /app
COPY --from=build /app/target/callguard-engine-1.0.0.jar /app/app.jar
COPY scripts/container-entrypoint.sh /app/container-entrypoint.sh
RUN chmod 0555 /app/container-entrypoint.sh
EXPOSE 8080
ENV PORT=8080
ENTRYPOINT ["/app/container-entrypoint.sh"]
