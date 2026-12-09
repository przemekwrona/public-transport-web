#!/bin/sh
set -e

exec java $JAVA_OPTS -jar \
  -Dspring.profiles.active="$PROFILE" \
  -Dspring.datasource.username="$SPRING_DATASOURCE_USERNAME" \
  -Dspring.datasource.password="$SPRING_DATASOURCE_PASSWORD" \
  -Dgeoapify.client.key="$GEOAPIFY_KEY" \
  public-transport-web-server.jar
