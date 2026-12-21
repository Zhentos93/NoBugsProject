# Локальный стенд NBank

Все команды выполняйте из корня NoBugsProject в одной оболочке. Для полного стенда нужны Docker Compose с поддержкой
`up --wait`, Bash, jq и curl. На ARM64 включите поддержку образов `linux/amd64`. Для тестов нужны JDK 21 и Maven.

## Прогон Senior API и UI в Docker

[Единый скрипт](../../run-tests-with-docker-compose.sh) заменяет `run-tests.sh`. Запускайте его из корня проекта. Для
полного прогона нужны Docker Compose с поддержкой `up --wait`, Bash, jq и curl. Maven и JDK 21 уже есть в образе.
Настройки браузера и версии API берутся из `src/main/resources/config.properties`. Учётные данные администратора можно
передать через `ADMIN_USERNAME` и `ADMIN_PASSWORD`. По умолчанию скрипт читает их из того же файла.

| Команда                                  | Что происходит                                                |
|------------------------------------------|---------------------------------------------------------------|
| `./run-tests-with-docker-compose.sh`     | Поднимает стенд, запускает API и UI, останавливает свой стенд |
| `./run-tests-with-docker-compose.sh api` | Запускает практики 8.1 и 8.2 на готовом стенде                |
| `./run-tests-with-docker-compose.sh ui`  | Запускает практики 15.1 и 15.2 на готовом стенде              |

Полный прогон использует тег `with_deletion` и отдельный проект Compose `nbank-full-tests`.
[Скрипт подготовки](restart_docker.sh) загружает образы, запускает пять сервисов и проверяет их готовность. При
работающем `nobugsproject`, занятой сети или оставшихся контейнерах `nbank-full-tests` запуск прерывается. Остановленные
контейнеры локального стенда остаются на месте. Существующая свободная сеть подключается как внешняя. Во время полного
прогона не перезапускайте стенд вручную.

Скрипт собирает [образ тестов](../test_image/Dockerfile) один раз с контекстом из корня проекта. Для каждого профиля
отдельный контейнер с `--rm` выполняет [команды Maven](../test_image/container-tests.sh). После ошибки API-тестов
запускается UI. При завершении, ошибке или Ctrl+C скрипт останавливает свой стенд. Ненулевой код означает ошибку
подготовки, тестов или очистки. В консоли видны коды профилей и пути к результатам.
[Публикация образа](../test_image/push-tests.sh) выполняется отдельно.

В сети `nbank-network` адрес `localhost` ведёт в сам контейнер. Полный прогон использует имена сервисов. Одиночные
режимы сохраняют адреса Docker Desktop и допускают переопределение через переменные окружения.

| Переменная        | Полный прогон             | Одиночный запуск по умолчанию      |
|-------------------|---------------------------|------------------------------------|
| `APIBASEURL`      | `http://backend:4111`     | `http://host.docker.internal:4111` |
| `UIBASEURL`       | `http://nginx:80`         | `http://host.docker.internal:3000` |
| `SELENOID_URL`    | `http://selenoid:4444`    | `http://host.docker.internal:4444` |
| `SELENOID_UI_URL` | `http://selenoid-ui:8080` | `http://host.docker.internal:8080` |

Для Selenide скрипт добавляет к `SELENOID_URL` путь `/wd/hub`. В одиночном режиме можно задать `UIREMOTE` явно.

### Результаты

В `test-output/full/<запуск>/` лежат папки `api` и `ui`. Для одиночных запусков используются
`test-output/api/<запуск>/` и `test-output/ui/<запуск>/`. В каждой папке профиля сохраняются
`logs/run.log`, результаты Surefire в `results/` и отчёт `report/surefire.html`.

Каждый режим хранит 20 последних завершённых запусков, включая неуспешные. После 21-го удаляется самый старый каталог с
меткой `.completed` в этом режиме. Прерванные запуски без метки, старые отчёты в корне `test-output/`, логи Selenoid и
кэш Docker очищаются отдельно вручную.

## Как выбрать стенд

| Практика                                               | `BACKEND_VERSION`                    | Конфигурация                                                                       |
|--------------------------------------------------------|--------------------------------------|------------------------------------------------------------------------------------|
| 8 и 15                                                 | `with_deletion`                      | [Основной файл](docker-compose.yml), пять сервисов                                 |
| 21                                                     | `with_database_with_fix`             | Основной файл и [дополнение для PostgreSQL](docker-compose.db.yml), шесть сервисов |
| 21, воспроизведение ошибки чтения вложенных транзакций | `with_database`                      | Те же два файла с исходным образом                                                 |
| 22                                                     | `with_fraud_check_with_transfer_fix` | Основной файл, PostgreSQL и [настройки антифрода](docker-compose.fraud.yml)        |

Чтобы переключить стенд и запустить тесты из IDEA, выполните только первую команду из блока нужной практики и дождитесь
сообщения «Стенд готов». Значение `BACKEND_VERSION` действует только для этого запуска скрипта. В режиме `auto` JUnit
определит версию локального стенда через Docker.

[Скрипт запуска](restart_docker.sh) выбирает файлы по тегу. Без переменной он запускает `with_deletion`. Скрипт
проверяет порты и образ, загружает сервисы и браузеры, пересоздаёт контейнеры выбранного режима и проверяет готовность.
Перезапуск прерывает активные браузерные сессии. Логи Selenoid остаются в `infra/docker_compose/logs/`.

## Практика 22 с WireMock

```bash
BACKEND_VERSION=with_fraud_check_with_transfer_fix bash infra/docker_compose/restart_docker.sh
mvn -Dtest=TransferWithFraudCheckTest test
```

Запускайте Maven на хосте Docker. JUnit поднимает WireMock на порту 8089 на время теста. Для PostgreSQL используется
отдельный том `fraud_data`. Не запускайте два процесса с одним портом WireMock.

В API-тесте `@UserSession(value = 2, uiAuth = false)` создаёт двух пользователей без браузера.
`@AccountSession({1, 1})` создаёт по счёту каждому. `@BalanceSession(user = 1, account = 1)`
пополняет первый счёт отправителя. Нумерация начинается с единицы. Если указан только пользователь, пополняются все его
счета. В UI сохранены вход через браузер и пополнение всех счетов по умолчанию. Расширения регистрируются в порядке
пользователей, счетов и балансов. После теста расширение удаляет созданных пользователей со счетами даже при сбое
подготовки.

### Проверки перевода с антифродом

В [TransferWithFraudCheckTest](../../src/test/java/automated_testing/practice_22_homework_MockTesting/TransferWithFraudCheckTest.java)
каждый вариант проверяет единственный POST к антифроду, данные операции, ответ NBank и балансы обоих счетов.

| Ответ WireMock                                                | Ожидание от NBank               |
|---------------------------------------------------------------|---------------------------------|
| `APPROVED` без флагов                                         | Перевод выполнен сразу          |
| `BLOCKED`                                                     | Перевод заблокирован            |
| `REVIEW_REQUIRED`, флаг ручной проверки или оба условия       | Статус `MANUAL_REVIEW_REQUIRED` |
| `VERIFICATION_REQUIRED`, флаг верификации или оба условия     | Статус `VERIFICATION_REQUIRED`  |
| Тайм-аут чтения, обрыв соединения, HTTP 201, 400, 500 или 503 | Статус `MANUAL_REVIEW_REQUIRED` |

Для проверки флага отдельно антифрод возвращает `APPROVED` и один включённый флаг. Только безусловное одобрение должно
менять балансы. На образе `with_fraud_check_with_transfer_fix`
при `APPROVED` и `additionalVerificationRequired=true` банк проводит перевод. Тест сохраняет ожидание из задания.

В [конфигурации антифрода](docker-compose.fraud.yml) лимит чтения по умолчанию для HTTP-клиента JDK в контейнере NBank
составляет 3000 мс. WireMock задерживает одобрение на 6500 мс. После изменения настройки пересоздайте контейнер backend.
При запуске без лимита банк может дождаться ответа и выполнить перевод.

## Практика 21 с PostgreSQL

Используйте выделенную учебную БД. После теста удаляются созданные пользователи, их счета и связанные операции.

```bash
BACKEND_VERSION=with_database_with_fix bash infra/docker_compose/restart_docker.sh
mvn test-compile
mvn '-Dtest=automated_testing.practice_21_homework_DatabaseTesting.*Test' test
```

Если нужны только API и БД, вместо скрипта выполните команды ниже. Они не останавливают другие сервисы. После запуска
дождитесь HTTP 401 при запросе списка пользователей без авторизации, затем запустите Maven.

```bash
export BACKEND_VERSION=with_database_with_fix
docker compose -f infra/docker_compose/docker-compose.yml -f infra/docker_compose/docker-compose.db.yml up -d --wait backend
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:4111/api/v1/admin/users
```

При ручном запуске указывайте оба файла. Основной файл всегда использует `with_deletion`. Дополнение задаёт тег из
`BACKEND_VERSION` с запасным значением `with_database_with_fix`, передаёт настройки Spring и ждёт готовности PostgreSQL
по `pg_isready`. При переходе с другой практики заново выполните `export`.

## Практики 8 и 15

```bash
BACKEND_VERSION=with_deletion bash infra/docker_compose/restart_docker.sh
mvn test-compile
mvn '-Dtest=automated_testing.practice_8_1_practice_ApiTestsSenior.*Test,automated_testing.practice_8_2_homework_ApiTestsSenior.*Test' test
mvn '-Dtest=automated_testing.practice_15_1_practice_UiTestsSenior.*Test,automated_testing.practice_15_2_homework_UiTestsSenior.*Test' test
```

Пакеты в командах разделяют одноимённые классы API и UI. При переключении на основной режим ранее запущенный PostgreSQL
может продолжить работу.

## Адреса и настройки

| Назначение                       | Адрес                                    |
|----------------------------------|------------------------------------------|
| Nginx и веб-интерфейс            | http://localhost:3000                    |
| NBank API                        | http://localhost:4111/api/v1/            |
| WebDriver                        | http://localhost:4444/wd/hub             |
| Selenoid UI                      | http://localhost:8080                    |
| PostgreSQL из IDEA и Maven       | `jdbc:postgresql://localhost:5433/nbank` |
| PostgreSQL из контейнера backend | `jdbc:postgresql://postgres:5432/nbank`  |

Порты должны быть свободны или принадлежать этому Compose-проекту. Порт 3000 публикует Nginx. Запускать локальный
`npm start` для этого стенда не требуется.

Для запуска из IDEA и Maven на localhost оставьте `backend.version.source=auto`. JUnit один раз за запуск читает
`docker ps` в текущем Docker-контексте и ищет контейнер `nobugsme/nbank`, который публикует порт 4111/tcp на порт из
`apiBaseUrl`. Docker CLI должен быть доступен в PATH процесса IDEA или Maven. Для локального адреса в режиме auto
значения
`BACKEND_VERSION` и `-Dbackend.version` на фильтр не влияют.

При `with_deletion` выполняются Senior API и UI практик 8 и 15, при обоих DB-тегах — практика 21, при
`with_fraud_check_with_transfer_fix` — практика 22. JUnit пропускает несовместимые классы с причиной до предусловий.
Если версия неизвестна, подходящего контейнера нет или их несколько, проверка версии завершается ошибкой. Тесты без
`@APIVersion` не фильтруются. Путь `apiVersion` остаётся прежним. Для переключения
запустите [restart_docker.sh](restart_docker.sh) с нужным тегом и начните новый прогон.

## TeamCity

Если агент запускает Maven на хосте стенда с локальным Docker, достаточно режима `auto`. Убедитесь, что Docker-контекст
агента указывает на этот же хост. Не переключайте общий стенд во время сборки.

Если Maven работает в отдельном контейнере или на другом агенте, передайте доступный ему адрес API в `env.APIBASEURL`,
для практики 21 также задайте `env.DB_URL`. Для UI настройте `uiBaseUrl` и `uiRemote` на тот же стенд. Для удалённого
адреса режим auto использует переданный тег. Для туннеля через localhost явно задайте
`env.BACKEND_VERSION_SOURCE=provided`.

Тег должен поступать из шага развёртывания после проверки готовности. Например, на хосте стенда из корня проекта можно
сохранить его как артефакт сборки для агента тестов.

```bash
set -eu
image=$(docker compose -f infra/docker_compose/docker-compose.yml ps --status running --format '{{.Image}}' backend)
case "$image" in
  nobugsme/nbank:with_deletion|nobugsme/nbank:with_database|nobugsme/nbank:with_database_with_fix|nobugsme/nbank:with_fraud_check_with_transfer_fix)
    echo "${image#nobugsme/nbank:}" > backend-tag.txt ;;
  *) echo "Не удалось определить версию NBank" >&2; exit 1 ;;
esac
```

В шаге Command Line используйте файл именно от развёртывания проверяемого стенда. У агента тестов может не быть доступа
к Docker.

```bash
set -eu
export BACKEND_VERSION_SOURCE=provided
BACKEND_VERSION=$(cat backend-tag.txt)
export BACKEND_VERSION
mvn '-Dtest=automated_testing.practice_21_homework_DatabaseTesting.*Test' test
```

В режиме `provided` JUnit доверяет переданному тегу. JVM-свойство `-Dbackend.version` имеет приоритет над
`BACKEND_VERSION`. Пустой и неизвестный теги приводят к ошибке. Если выбрать только несовместимый пакет, все его тесты
будут пропущены, поэтому проверяйте число выполненных сценариев в отчёте.

Для подключения в IDEA выберите **Database → New → Data Source → PostgreSQL**. Задайте хост `localhost`, порт `5433`,
базу `nbank` и пользователя `postgres`. Пароль берите из `DB_PASSWORD` или локальной настройки `db.password`. Для нового
тома задайте пароль до первого запуска. Смена переменной не меняет пароль в существующей базе. Параметры Java для
внешнего стенда — `DB_URL`, `DB_USERNAME` и `DB_PASSWORD`. Убедитесь, что приложение и тесты обращаются к одной учебной
БД.

Схему и исходные записи создают миграции Flyway при запуске backend. PostgreSQL хранит данные в именованном томе
`postgres_data`.

## Selenoid

Версии браузеров заданы в [browsers.json](config/browsers.json). Лимит сервера — шесть одновременных сессий. Для
повторного использования уже созданных контейнеров запустите в Docker Desktop сначала `nobugsproject-selenoid-1`, затем
`nobugsproject-selenoid-ui-1`. Приложение должно быть доступно из браузерного контейнера. Для Docker Desktop адрес
стенда по умолчанию — `http://host.docker.internal:3000`. В сети `nbank-network` можно использовать
`-DuiBaseUrl=http://nginx`.

## Диагностика и остановка

Проверьте образ и список контейнеров. Команда проверки Nginx применима к полному стенду.

```bash
docker inspect --format '{{.Config.Image}}' nobugsproject-backend-1
docker ps -a --filter label=com.docker.compose.project=nobugsproject
docker compose -f infra/docker_compose/docker-compose.yml exec -T nginx nginx -t
```

Если соединение с БД установлено, а таблицы отсутствуют, проверьте миграции в логах backend. В схеме public ожидаются
customers, accounts, transactions и flyway_schema_history.

```bash
docker compose -f infra/docker_compose/docker-compose.yml -f infra/docker_compose/docker-compose.db.yml logs --tail 60 backend postgres
docker compose -f infra/docker_compose/docker-compose.yml -f infra/docker_compose/docker-compose.db.yml exec -T postgres psql -U postgres -d nbank -c '\dt'
```

После окончания тестов для остановки стенда с БД используйте команду ниже. Для основного режима опустите второй аргумент
`-f` вместе с путём к файлу. Команда сохраняет контейнеры и данные тома.

```bash
docker compose -f infra/docker_compose/docker-compose.yml -f infra/docker_compose/docker-compose.db.yml stop
```
