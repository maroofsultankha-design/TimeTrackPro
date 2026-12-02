#!/usr/bin/env bash
# Builds target/timetrack.war WITHOUT Maven.
# Usage:  ./build-war.sh /path/to/tomcat/lib/servlet-api.jar
# Needs a JDK 17+ and the MySQL connector jar in lib/. Tomcat 9 (javax.servlet) is required.
set -euo pipefail
SERVLET_API="${1:?Usage: build-war.sh PATH_TO_TOMCAT_LIB_SERVLET_API_JAR}"
cd "$(dirname "$0")"
rm -rf target/war target/classes
mkdir -p target/classes target/war/WEB-INF/classes target/war/WEB-INF/lib
javac --release 17 -encoding UTF-8 -cp "$SERVLET_API" -d target/classes $(find src/main/java -name '*.java')
cp -r target/classes/. target/war/WEB-INF/classes/
cp -r src/main/webapp/. target/war/
[ -d src/main/resources ] && cp -r src/main/resources/. target/war/WEB-INF/classes/ || true
cp lib/*.jar target/war/WEB-INF/lib/ 2>/dev/null || echo "WARNING: no jar found in lib/ - the WAR will have no MySQL driver"
(cd target/war && jar cf ../timetrack.war .)
echo "Built target/timetrack.war  - copy it to Tomcat's webapps/ folder"
