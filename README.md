# Тесты REST API учёта студентов

Интеграционные тесты для бэкенда [fun-student](https://github.com/dorzhogun/fun-student). Тесты используют JUnit 5, Spring Boot, MockMvc и H2 в памяти. Запросы проходят через контроллеры и фильтры Spring Security. Изменения данных в тестах откатываются. Для запуска тестов достаточно JDK 21 и Maven Wrapper.

## Запуск

macOS и Linux

```bash
bash mvnw clean verify
```

Windows PowerShell

```powershell
.\mvnw.cmd clean verify
```

JaCoCo проверяет порог **71%** по строкам, инструкциям и ветвям для всего бэкенда. HTML-отчёт находится в `target/site/jacoco/index.html`, отчёты JUnit находятся в `target/surefire-reports/`. [Скачать готовый архив JaCoCo](https://github.com/VarvaraMoya/fun-student-backend-tests/releases/download/coverage-v1/jacoco-report.zip). После распаковки открыть `index.html` в папке `jacoco-report`.

## Результаты

Прошли **24 теста**. Покрытие всего бэкенда по строкам **95,50%**, по инструкциям **95,51%**, по ветвям **72,22%**.

| Контроллер | Тесты | Покрытие строк | Сценарии |
| --- | ---: | ---: | --- |
| `AuthController` | 10 | 100,00% | Вход, формат email, обязательные поля, неверные данные входа и отклонение некорректного JWT |
| `StudentController` | 6 | 100,00% | Список и карточка, создание, изменение и удаление, ошибки 400 и 404, права ролей |
| `UserController` | 4 | 100,00% | Список, создание и удаление пользователей, изменение ролей, неизвестная роль, отказ в доступе |

Ещё четыре теста проверяют повторную инициализацию данных, хеширование пароля при регистрации, отсутствие email и повторное использование email.
