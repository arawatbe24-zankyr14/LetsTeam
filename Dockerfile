# =====================================================================
# LetsTeam - demo container
#
# The mandatory stack stays exactly as required: Java 21, Jakarta
# Servlets/JSP, JDBC, MySQL-compatible database, Apache Tomcat 10.1,
# Maven. Hosting provides no MySQL server, so this image runs MariaDB
# inside the same container and loads db/schema.sql + db/seed.sql on the
# first start. MariaDB speaks the MySQL protocol, so the application
# still talks to it through the MySQL JDBC driver.
#
# For a normal deployment you do not need this file: build the WAR with
# Maven and drop it into your own Tomcat 10.1 next to your own MySQL.
# =====================================================================

# ---------- stage 1: build the WAR with Maven ----------
FROM maven:3.9-eclipse-temurin-21-alpine AS build

WORKDIR /build
COPY pom.xml ./
RUN mvn -B -q -DskipTests dependency:go-offline || true
COPY src ./src
RUN mvn -B -q -DskipTests package

# ---------- stage 2: fetch Apache Tomcat 10.1 ----------
FROM alpine:3 AS tomcat

RUN apk add --no-cache curl

ARG TOMCAT_VERSION=10.1.62
RUN set -eux; \
    mkdir -p /opt/tomcat; \
    base="tomcat/tomcat-10/v${TOMCAT_VERSION}/bin/apache-tomcat-${TOMCAT_VERSION}.tar.gz"; \
    if ! curl -fsSL -o /tmp/tomcat.tgz "https://dlcdn.apache.org/${base}"; then \
        curl -fsSL -o /tmp/tomcat.tgz "https://archive.apache.org/dist/${base}"; \
    fi; \
    tar -xzf /tmp/tomcat.tgz -C /opt/tomcat --strip-components=1; \
    rm -rf /opt/tomcat/webapps/* /opt/tomcat/bin/*.bat /tmp/tomcat.tgz

# ---------- stage 3: runtime (Alpine, non-root) ----------
FROM eclipse-temurin:21-jre-alpine

RUN echo "os-refresh 2026-11-30" && apk upgrade --no-cache

# mariadb = the database server, mariadb-client = mariadb / mariadb-admin
# / mariadb-install-db used by the entrypoint script.
RUN apk add --no-cache mariadb mariadb-client tzdata

ENV CATALINA_HOME=/opt/tomcat \
    CATALINA_BASE=/opt/tomcat \
    CATALINA_OPTS="-Xms64m -Xmx320m -XX:MaxMetaspaceSize=192m" \
    PORT=8080

# Database settings come from src/main/resources/db.properties
# (jdbc:mysql://127.0.0.1:3306/letsteam, user letsteam) which already matches
# the database the entrypoint creates. LETSTEAM_DB_URL / LETSTEAM_DB_USER /
# LETSTEAM_DB_PASSWORD can still override them at runtime.

COPY --from=tomcat /opt/tomcat /opt/tomcat
COPY --from=build /build/target/LetsTeam.war /opt/tomcat/webapps/ROOT.war
COPY db /opt/letsteam/db
COPY docker/entrypoint.sh /usr/local/bin/entrypoint.sh

RUN addgroup -g 1001 -S app \
 && adduser -u 1001 -S -G app -h /home/app app \
 && mkdir -p /home/app/mysql-data /opt/tomcat/temp /opt/tomcat/logs /opt/tomcat/work \
 && chown -R app:app /opt/tomcat /opt/letsteam /home/app \
 && chmod +x /usr/local/bin/entrypoint.sh

USER app
WORKDIR /home/app

EXPOSE 8080

ENTRYPOINT ["/usr/local/bin/entrypoint.sh"]
