#!/bin/sh
ASPECTJ=$(find /app/libs -name "aspectjweaver-*.jar" | head -1)

java \
  -javaagent:"${ASPECTJ}" \
  -cp "/app/libs/*:/app" \
  -Dallure.results.directory=/app/allure-results \
  -Dgithub.token="${GITHUB_TOKEN}" \
  -Dgithub.username="${GITHUB_USERNAME}" \
  -Dbase.url="${BASE_URL}" \
  org.testng.TestNG /app/testsuites/testng.xml

if [ "${JENKINS_MODE}" = "false" ]; then
  allure generate /app/allure-results --output /app/allure-report --clean
  echo "Report ready → http://localhost:4040"
  cd /app/allure-report && python3 -m http.server 4040
fi


