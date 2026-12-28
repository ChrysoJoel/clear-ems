#!/bin/bash
# Local only. Use a separate database from all deployment configurations.
set -euo pipefail
umask 077
cd "$(dirname "$0")"
if [[ "$(uname)" == Darwin ]]; then export JAVA_HOME=$(/usr/libexec/java_home -v 21); fi
export PATH="${JAVA_HOME:?Install JDK 21}/bin:$PATH"
export SERVER_ADDRESS=127.0.0.1 PORT="${PORT:-8080}" APP_DEMO_ONLY=false COOKIE_SECURE=false
export APP_ORIGIN="http://127.0.0.1:$PORT" LOCAL_OUTBOX="$PWD/data/outbox"
export DB_URL='jdbc:h2:file:./data/clear-ems-local;MODE=MySQL;DB_CLOSE_ON_EXIT=FALSE' DB_USER=sa DB_PASSWORD=''
unset SPRING_DATASOURCE_URL SPRING_DATASOURCE_PASSWORD SPRING_DATASOURCE_USERNAME SPRING_MAIL_HOST ADMIN_PASSWORD HR_PASSWORD
if [[ ! -f backend/target/clear-ems-2.0.0.jar || ${1:-} == --build ]]; then
 (cd frontend && npm ci --no-audit --no-fund && npm test && npm run build)
 (cd backend && mvn -B clean verify)
fi
mkdir -p "$LOCAL_OUTBOX"
if [[ ! -e data/clear-ems-local.mv.db ]]; then
 for role in ADMIN HR; do
   while true; do
     IFS= read -rs -p "Choose a new $role password (12–72 ASCII characters): " first
     echo
     IFS= read -rs -p "Confirm password: " second
     echo
     if [[ "$first" == "$second" && ${#first} -ge 12 && ${#first} -le 72 && "$first" =~ [^[:space:]] && "$first" != "${ADMIN_PASSWORD:-}" ]]; then break; fi
     echo "Use matching entries and different passwords for each account."
   done
   export "${role}_PASSWORD=$first"
 done
fi
echo "Open $APP_ORIGIN when Spring Boot is ready. Local activation links are in data/outbox."
exec java -jar backend/target/clear-ems-2.0.0.jar
