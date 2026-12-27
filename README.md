# REST API учёта студентов

Java-бэкенд с аутентификацией JWT, доступом по ролям, миграциями Flyway, логированием, Docker, Swagger UI и тестами. Основа проекта — [fun-student](https://github.com/dorzhogun/fun-student).

## Запуск в Docker и Swagger

Нужен Docker Desktop либо Docker Engine с Docker Compose. JDK и Maven на компьютере для этого способа не требуются: приложение собирается внутри Docker.

Из корня проекта:

```bash
docker compose up --build -d --wait
```

Запускаются два контейнера: PostgreSQL и Java-приложение. Приложение ждёт готовности базы, Flyway создаёт схему и таблицы. Проверка здоровья приложения обращается к документации API.

- Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html).
- OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs).

В Swagger откройте `POST /api/v1/auth/login`, нажмите **Try it out** и отправьте:

```json
{"email": "admin@example.com", "password": "admin"}
```

Скопируйте значение `token` из ответа, нажмите **Authorize**, вставьте токен и подтвердите вход. После этого можно выполнять запросы к студентам. Для управления пользователями войдите как `superadmin@example.com` с паролем `superAdmin`. Документация открыта без входа, права доступа к самим API проверяются по JWT и ролям.

```bash
docker compose ps
docker compose logs -f app
docker compose down
```

Данные PostgreSQL и файлы журнала хранятся в именованных томах. Остановка через `down` сохраняет их. Файл журнала внутри контейнера: `/app/logs/student.log`.

Порты доступны на локальном компьютере. Если 8080 или 5432 заняты, скопируйте `.env.example` в `.env` и измените `APP_PORT` или `POSTGRES_PORT`. При изменении `APP_PORT` используйте новый порт в ссылке на Swagger. `DB_PASSWORD` задаёт пароль PostgreSQL при первом создании тома; изменение этой переменной не меняет пароль уже существующей базы.

## Логирование

Приложение использует SLF4J и Logback. События выводятся в консоль и файл `logs/student.log`.

| Уровень | События |
| --- | --- |
| `INFO` | Успешный вход, создание и изменение записей, завершение удаления, HTTP-запросы с кодами ниже 400 |
| `DEBUG` | Чтение карточек и получение списков |
| `WARN` | Ошибки входа, отклонённые JWT, отсутствие записи, дубликат email и HTTP-ответы 4xx |
| `ERROR` | HTTP-ответы 5xx и необработанные исключения в цепочке HTTP-фильтров |

`RequestLoggingFilter` обрабатывает запросы `/api/` до фильтров Spring Security. Для каждого запроса генерируется `requestId`. Он возвращается в заголовке `X-Request-ID` и добавляется в строки журнала через MDC. После обработки контекст очищается, а при вложенном вызове восстанавливается предыдущий идентификатор.

В записи `http_request` указаны метод, путь, статус ответа и длительность в миллисекундах. В событиях операций используются ID записей. Тела запросов, пароли, JWT, заголовки авторизации и query-параметры в прикладные записи журнала не включаются. Для ошибки записывается её тип. Операции сервиса журналируются после выполнения операции репозитория внутри текущей транзакции.

Пример настоящего вывода сохранён в [docs/logging-example.txt](docs/logging-example.txt).

### Настройки

Настройки находятся в `src/main/resources/application.yml`. По умолчанию включён уровень `INFO`. Файлы архивируются по дням и при достижении размера 10 МБ. Архивы хранятся в `logs/archive`, срок хранения составляет 7 дней, общий размер ограничен 100 МБ.

Для включения подробных прикладных записей при запуске собранного приложения

```bash
java -jar target/student-0.0.1-SNAPSHOT.jar --logging.level.com.example.student=DEBUG
```

Просмотр журнала на macOS и Linux

```bash
tail -f logs/student.log
```

Просмотр журнала в PowerShell

```powershell
Get-Content logs/student.log -Wait
```

## Миграции и автоматическое развёртывание базы

Структуру базы создаёт Flyway. Hibernate работает в режиме `validate` и проверяет соответствие таблиц Java-моделям. Настройки находятся в `src/main/resources/application.yml`.

| Миграция | Результат |
| --- | --- |
| `V1__create_users_and_roles.sql` | Таблицы `users` и `user_roles`, ключи и ограничения ролей |
| `V2__create_students.sql` | Таблица `students` и последовательность `students_seq` |

Файлы находятся в `src/main/resources/db/migration`. Flyway создаёт схему `students_schema` и таблицу истории `flyway_schema_history`, затем выполняет миграции по порядку. После этого `AppInitializer` создаёт начальные аккаунты и записи студентов.

При повторном запуске Flyway проверяет контрольные суммы и применяет только новые версии. Для следующего изменения структуры нужно добавить файл с новым номером, например `V3__add_student_field.sql`.

### Локальный запуск Java-приложения

Для запуска без контейнера приложения требуются JDK 21 и PostgreSQL. Только базу можно поднять через Compose:

```bash
docker compose up -d --wait postgres
bash mvnw spring-boot:run
```

На Windows:

```powershell
docker compose up -d --wait postgres
.\mvnw.cmd spring-boot:run
```

Для этого способа контейнер `app` должен быть остановлен, чтобы порт 8080 оставался свободным. Схема и таблицы создаются автоматически. API и Swagger доступны по тем же адресам.

### Подключение к установленному PostgreSQL

Можно использовать существующий сервер с базой `students_db`. Параметры подключения задаются переменными окружения.

| Переменная | Значение по умолчанию |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/students_db` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | `postgres` |

При первом подключении к существующей схеме предыдущей версии Flyway создаёт базовую отметку `0` и выполняет миграции `V1` и `V2`. Использование `IF NOT EXISTS` сохраняет существующие таблицы и последовательность ID. Режим `validate` проверяет совместимость структуры с сущностями приложения.

### Начальные учётные записи

| Email | Пароль | Роль |
| --- | --- | --- |
| `teacher@example.com` | `teacher` | `TEACHER` |
| `admin@example.com` | `admin` | `ADMIN` |
| `superadmin@example.com` | `superAdmin` | `SUPER_ADMIN` |

## Тесты и JaCoCo

Тесты используют JUnit 5, Spring Boot, MockMvc и H2 в памяти. Структура тестовой базы тоже создаётся SQL-миграциями Flyway. Запросы проходят через контроллеры и фильтры Spring Security. Изменения данных в интеграционных тестах откатываются. Для запуска тестов достаточно JDK 21 и Maven Wrapper.

macOS и Linux

```bash
bash mvnw clean verify
```

Windows PowerShell

```powershell
.\mvnw.cmd clean verify
```

JaCoCo проверяет порог **71%** по строкам, инструкциям и ветвям для всего бэкенда. HTML-отчёт находится в `target/site/jacoco/index.html`, отчёты JUnit находятся в `target/surefire-reports/`. Во время тестов журнал записывается в `target/test-logs/student.log`.

### Результаты

Прошли **45 тестов**. Покрытие всего бэкенда по строкам **96,42%**, по инструкциям **96,63%**, по ветвям **78,26%**.

| Класс тестов | Количество | Сценарии |
| --- | ---: | --- |
| `AuthControllerTest` | 10 | Вход, валидация email и обязательных полей, неверные данные входа и отклонение некорректного JWT |
| `StudentControllerTest` | 6 | Чтение, создание, изменение, удаление, ошибки 400 и 404, права ролей |
| `UserControllerTest` | 4 | Учётные записи, изменение ролей, неизвестная роль и отказ в доступе |
| `ApplicationDataTest` | 4 | Инициализация, хеширование пароля, отсутствие email и дубликат email |
| `LoggingIntegrationTest` | 7 | Записи входа, операций и ошибок, связь через requestId, отсутствие секретов в прикладных логах |
| `RequestLoggingFilterTest` | 8 | Уровни INFO/WARN/ERROR, исключения, очистка и восстановление MDC, пропуск запросов за пределами API |
| `OpenApiIntegrationTest` | 3 | Swagger UI, ресурсы интерфейса, все операции OpenAPI, схема JWT и сохранение защиты API |
| `MigrationIntegrationTest` | 3 | Создание таблиц, повторный запуск, переход со старой схемы с сохранением записей и последовательности ID |

Все три контроллера и `RequestLoggingFilter` покрыты по строкам на **100%**. Исключения классов из расчёта покрытия не используются.

Результаты дополнительной проверки на PostgreSQL приведены в [docs/migration-check.txt](docs/migration-check.txt). Пример вывода Flyway находится в [docs/migrations-example.txt](docs/migrations-example.txt).

## Проверка запуска

Результаты текущей проверки находятся в [docs/docker-swagger-check.txt](docs/docker-swagger-check.txt): 45 тестов, JaCoCo, проверка конфигурации Compose и запуск JAR на чистой PostgreSQL с проверкой Swagger и повторного старта. Запуск контейнеров нужно проверить в среде с работающим Docker Engine.

## Файлы версии

[Исходный код, отчёт JaCoCo и результаты проверки](https://github.com/VarvaraMoya/fun-student-backend-tests/releases/tag/docker-swagger-v1).
