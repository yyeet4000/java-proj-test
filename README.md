# Candidate Service

Микросервис для хранения кандидатов CV-Scan. Сервис принимает результаты разбора резюме из Kafka, предоставляет REST API для HR-интерфейса и публикует события об изменении статуса кандидата.

## Стек

- Java 17
- Spring Boot 3.5
- Spring Web, Data JPA, Validation
- PostgreSQL 16
- Apache Kafka
- Flyway
- Gradle
- JUnit 5, Mockito, Testcontainers
- Springdoc OpenAPI

## Возможности

- CRUD кандидатов по контракту `contract/openapi.yaml`;
- фильтрация, поиск, пагинация и сортировка;
- контролируемые переходы между статусами;
- история изменений статуса;
- импорт кандидатов из `cv.parsed`;
- идемпотентная обработка по паре `candidateId + parsedAt`;
- публикация `candidate.status.changed` через transactional outbox;
- retry с увеличивающейся задержкой и состояние `DEAD` после исчерпания попыток;
- DLT для некорректных входящих Kafka-сообщений;
- correlation ID в HTTP-ответах и логах;
- метрики и health check для outbox.

## Архитектура

Код разделён на четыре части:

- `api` — HTTP-контроллер, DTO, маппинг и обработка ошибок;
- `application` — сценарии работы с кандидатами и порты;
- `domain` — кандидат, статусы и правила переходов;
- `infrastructure` — JPA, PostgreSQL, Kafka и outbox.

Контроллеры зависят от входных use case-интерфейсов. Application-сервисы работают с выходными портами, не обращаясь напрямую к Spring Data или Kafka. Реализации хранения и отправки сообщений находятся в `infrastructure`.

## Запуск инфраструктуры

Требуются Docker и Java 17 или новее.

```bash
docker compose up -d
```

Команда запускает PostgreSQL, Kafka и создаёт необходимые топики. Контейнер приложения по умолчанию не запускается, так как он находится в профиле `full`.

После запуска инфраструктуры:

```bash
./gradlew bootRun
```

Для Windows:

```bat
gradlew.bat bootRun
```

Полный запуск в Docker:

```bash
docker compose --profile full up --build
```

## Настройки

Основные значения имеют локальные значения по умолчанию. При необходимости их можно переопределить переменными окружения из `.env.example`.

| Переменная | Значение по умолчанию |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/testv1_db` |
| `DB_USERNAME` | `app_user` |
| `DB_PASSWORD` | `app_password` |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` |
| `KAFKA_CV_PARSED_TOPIC` | `cv.parsed` |
| `KAFKA_CV_PARSED_DLT_TOPIC` | `cv.parsed.DLT` |
| `KAFKA_STATUS_CHANGED_TOPIC` | `candidate.status.changed` |

Swagger UI после запуска:

```text
http://localhost:8080/swagger-ui.html
```

Health endpoint:

```text
http://localhost:8080/actuator/health
```

## Миграции

Flyway запускается при старте приложения. Hibernate работает в режиме `validate` и не создаёт схему самостоятельно.

Миграции:

1. `V1__create_candidates.sql` — кандидаты и индексы;
2. `V2__create_status_history.sql` — история статусов;
3. `V3__seed_data.sql` — начальные кандидаты;
4. `V4__create_processed_cv_events.sql` — идемпотентность Kafka consumer;
5. `V5__create_outbox_events.sql` — transactional outbox.

Поле `totalExp` остаётся строкой, как указано в OpenAPI. Для корректной числовой сортировки в БД отдельно хранится нормализованное количество месяцев. Это внутреннее поле и в REST-контракт не попадает.

## Статусы кандидата

Разрешены только следующие переходы:

```text
NEW -> IN_REVIEW
IN_REVIEW -> INVITED
IN_REVIEW -> REJECTED
INVITED -> APPROVED
INVITED -> REJECTED
```

Недопустимый переход возвращает `422` с кодом `INVALID_STATUS_TRANSITION`.

Смена статуса, запись истории и создание outbox-события выполняются в одной транзакции PostgreSQL. Для конкурентных изменений кандидат читается с `PESSIMISTIC_WRITE`.

## Kafka consumer

Сервис читает события из `cv.parsed`. Перед обработкой событие проходит Bean Validation.

Идемпотентность обеспечивается первичным ключом таблицы `processed_cv_events`:

```text
(candidate_id, parsed_at)
```

Регистрация обработанного события и создание кандидата находятся в одной транзакции. Если сохранение кандидата завершается ошибкой, запись об обработке также откатывается.

Некорректные и необрабатываемые сообщения после настройки retry отправляются в `cv.parsed.DLT`.

Пример ручной отправки:

```bash
kcat -P -b localhost:9092 -t cv.parsed -l test-events/cv-parsed-bulk.ndjson
```

## Transactional outbox

При смене статуса приложение не отправляет сообщение в Kafka внутри HTTP-транзакции. Вместо этого событие сохраняется в `outbox_events` вместе с кандидатом и историей статусов.

Publisher обрабатывает записи по состояниям:

```text
PENDING -> PROCESSING -> PUBLISHED
                       -> PENDING
                       -> DEAD
```

Основные детали реализации:

- записи выбираются через `FOR UPDATE SKIP LOCKED`;
- каждый захват получает отдельный `claim_token`;
- завершить или вернуть событие в retry может только владелец текущего token;
- зависшие записи `PROCESSING` повторно захватываются после `lock-timeout`;
- при ошибке Kafka рассчитывается exponential backoff;
- после достижения `max-attempts` событие переводится в `DEAD`;
- опубликованные записи удаляются отдельной задачей после истечения retention;
- Kafka key равен `candidateId`.

Гарантия доставки — **at-least-once**. Если Kafka подтвердила отправку, а приложение не успело сохранить `PUBLISHED`, событие будет отправлено повторно после восстановления stale lock. Получатель должен учитывать возможные дубли по `eventId`.

## Тесты

Для интеграционных тестов нужен работающий Docker. PostgreSQL и Kafka поднимаются через Testcontainers.

```bash
./gradlew clean test
```

Полная сборка:

```bash
./gradlew clean build
```

В тестах проверяются:

- допустимые и недопустимые переходы статусов;
- отсутствие частичной мутации доменного объекта при ошибке;
- идемпотентность consumer;
- фильтры, пагинация и числовая сортировка опыта;
- конфликт email без учёта регистра;
- CRUD и неизменность статуса при `PUT`;
- сохранение истории и outbox в одной транзакции;
- rollback при ошибке записи истории;
- конкурентная смена статуса;
- импорт из реального Kafka;
- DLT для невалидного JSON и события;
- retry при временной ошибке БД;
- публикация статуса из outbox;
- retry, `DEAD`, stale claim и потеря `claim_token` в outbox publisher.

Отчёт JaCoCo создаётся в:

```text
build/reports/jacoco/test/html/index.html
```

## Ограничения локальной конфигурации

Авторизация не реализована, поскольку она не входит в задание. Docker Compose использует один Kafka broker и предназначен только для локального запуска. Для production потребуются отдельное управление секретами, несколько broker-ов, внешние алерты и политика ручного разбора записей `DEAD`.
