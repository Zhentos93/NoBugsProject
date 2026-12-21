# NBank · Senior API и UI

Образ содержит две итерации Senior API и Senior UI. Для воспроизводимого запуска выберите `1.0.0`. Тег `latest` указывает на актуальную сборку.

## Стенд

Используйте отдельный учебный стенд. Тесты создают и удаляют пользователей, открывают счета и выполняют переводы. Backend должен быть `nobugsme/nbank:with_deletion`. Для UI нужны также frontend, Selenoid и Chrome 128.0. Сервисы стенда запускаются отдельно.

Пример для Docker Desktop и Bash. Образ собран для Linux ARM64. На x86-64 понадобится эмуляция ARM64. Для первого запуска нужен доступ к Maven Central.

```bash
image=zhentos93/nbank-tests:1.0.0
docker pull --platform linux/arm64 "$image"
```

## Запуск

Выполните команды в том же терминале. Укажите учётные данные администратора учебного стенда. Токен Docker Hub для скачивания и запуска не нужен.

```bash
export ADMIN_USERNAME=admin
read -rs -p "Пароль администратора NBank: " ADMIN_PASSWORD
echo
export ADMIN_PASSWORD

run_nbank_tests() {
  local output
  output=$(mktemp -d "$PWD/nbank-$1-XXXXXX") || return 1
  mkdir -p "$output"/{logs,results,report} || return 1
  echo "Результаты: $output"
  docker run --rm --platform linux/arm64 \
    -e TEST_PROFILE="$1" -e ADMIN_USERNAME -e ADMIN_PASSWORD \
    -e APIBASEURL=http://host.docker.internal:4111 \
    -e UIBASEURL=http://host.docker.internal:3000 \
    -e UIREMOTE=http://host.docker.internal:4444/wd/hub \
    -v "$output/logs:/app/logs" \
    -v "$output/results:/app/target/surefire-reports" \
    -v "$output/report:/app/target/reports" "$image"
}
run_nbank_tests api
run_nbank_tests ui
unset ADMIN_PASSWORD
```

Для другого стенда замените адреса в команде. API и Selenoid должны быть доступны из контейнера с тестами, а UI — из браузера Selenoid. На Linux с Docker Engine настройте доступ к хосту для обоих контейнеров.

Каждый запуск создаёт каталог с логом `logs/run.log`, результатами Surefire в `results/` и отчётом `report/surefire.html`. Ненулевой код завершения означает ошибку. Логи и отчёты могут содержать данные запросов, храните их локально.
