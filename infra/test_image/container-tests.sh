#!/usr/bin/env bash
set -eu

case "$TEST_PROFILE" in
  api|ui) ;;
  *) echo "Укажите профиль api или ui" >&2; exit 2 ;;
esac

mkdir -p logs
exec >logs/run.log 2>&1
echo "Профиль: $TEST_PROFILE"
status=0
mvn -B -ntp test -P "$TEST_PROFILE" -DfailIfNoTests=true || status=$?

# Формируем отчёт даже при падении тестов и сохраняем исходный код ошибки.
mvn -B -ntp surefire-report:report-only || { if (( status == 0 )); then exit 1; fi; }
exit "$status"
