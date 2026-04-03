#!/bin/sh
ASPECTJ=$(find /home/api-docker/libs -name "aspectjweaver-*.jar" | head -1)

# Print received variables
echo "-------------------------------------------"
echo "ASPECTJ       : ${ASPECTJ}"
echo "TEST_SUITE    : ${TEST_SUITE}"
echo "TEST_ENV      : ${TEST_ENV:-qa}"
echo "JENKINS_MODE  : ${JENKINS_MODE}"
echo "THREAD_COUNT  : ${THREAD_COUNT:-3}"
echo "-------------------------------------------"


java \
  -javaagent:"${ASPECTJ}" \
  -cp "/home/api-docker/libs/*:/home/api-docker" \
  -Dallure.results.directory=/home/api-docker/allure-results \
  -Dgithub.token="${GITHUB_TOKEN}" \
  -Dgithub.username="${GITHUB_USERNAME}" \
  -Dtest.environment="${TEST_ENV:-qa}" \
  org.testng.TestNG testsuites/${TEST_SUITE} -threadcount ${THREAD_COUNT:-3}

if [ "${JENKINS_MODE}" = "false" ]; then
  allure generate /home/api-docker/allure-results --output /home/api-docker/allure-report --clean
  echo "Report ready → http://localhost:4040"
  cd /home/api-docker/allure-report && python3 -m http.server 4040
fi