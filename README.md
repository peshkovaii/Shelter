# Shelter — 3 аттестация

Веб-приложение приюта на Spring Boot, REST API, HTML/CSS/JavaScript и PostgreSQL.
Старые модели, JDBC-репозитории, валидаторы, сервис и SQL-миграция сохраняются.
Консольный запуск через Main.java тоже сохранён.

## Как перенести в свой проект

Рекомендуемый вариант — использовать архив Shelter-task3-changes.zip. Это только изменённые и новые файлы. Полный архив Shelter-task3.zip — отдельная копия исходного проекта из предоставленного архива с веб-версией.

1. В IntelliJ IDEA открой текущий проект. Убедись, что изменения 2 аттестации закоммичены в feature/task2 и сохранены. Файл .env не добавляй в Git.
2. Выполни git switch feature/task2, затем создай ветку от неё: git switch -c feature/task3. Если ветка уже существует, переключись на неё.
3. Распакуй архив changes.zip и скопируй **его содержимое** (папку src и остальные файлы) в корень существующего проекта рядом с pom.xml. Согласись заменить изменённые файлы, проверь diff на локальные изменения, которые могли появиться после исходного архива.
4. Не удаляй свой .env, .git и SQL-миграцию. В changes.zip миграции нет.
5. Если .env ещё нет, скопируй .env.example в .env и укажи настоящий локальный пароль. Для существующей базы сохраняй прежние учётные данные. Никогда не загружай .env в GitHub.
6. В IntelliJ IDEA открой Maven и нажми Reload All Maven Projects. Можно также запускать приложение через Docker без установленного Maven в Windows.

## Запуск

В PowerShell из корня проекта, при запущенном Docker Desktop:

    docker compose config --quiet
    docker compose up --build -d
    docker compose logs -f app

Когда в логе появится Started WebApplication, открой http://localhost:8080/.
Ctrl+C останавливает просмотр логов, а не само приложение.
После демонстрации:

    docker compose down

Не используй docker compose down -v: эта команда удалит том с данными.

Если запускаешь полную копию как новый проект, Docker Compose создаст том в рамках нового имени проекта; данные старого проекта могут быть недоступны. Одновременно запускать старый и новый Compose-проекты с одинаковыми портами и именем контейнера не надо. Для существующего проекта используй архив изменений.

При запуске Java-класса WebApplication из IDEA укажи Run → Edit Configurations → Environment variables:
DB_URL=jdbc:postgresql://localhost:5433/shelter; DB_USERNAME и DB_PASSWORD из своего .env; DB_MAX_POOL_SIZE=5.
В контейнере URL использует db:5432, а с Windows — localhost:5433.

## Архитектура

Браузер → HTTP/JSON → ShelterController → ShelterService → JDBC-репозитории → JdbcExecutor → HikariCP → PostgreSQL.
Статические файлы находятся в resources/static; Spring Boot сам выдаёт index.html на /.
Все правила приюта остаются в сервисе, а не в JavaScript и не в контроллере.
Консольное приложение использует те же сервисы через свой Main.

## Что изменилось и почему

### pom.xml
Spring Boot parent задаёт совместимые версии зависимостей и настройки сборки.
starter-web подключает Spring MVC, Jackson (JSON) и встроенный Tomcat (HTTP-сервер).
starter-test содержит JUnit, Spring Test и MockMvc.
spring-boot-maven-plugin собирает jar с зависимостями и точкой входа WebApplication.
Сохраняются JDBC PostgreSQL, HikariCP, Flyway и Testcontainers. Целевая Java — 22, как в исходном проекте.

### WebApplication.java
@SpringBootApplication запускает автоматическую настройку Spring и поиск компонентов в org.example и вложенных пакетах.
SpringApplication.run создаёт контекст приложения, находит конфигурацию и запускает встроенный Tomcat.
FlywayAutoConfiguration исключена специально: миграции выполняет существующий DatabaseMigration, повторный автоматический запуск нам не нужен.

### ShelterConfiguration.java
@Configuration — класс описывает, как собрать объекты приложения.
@Bean — объект, который создаёт Spring и хранит в контексте. По умолчанию bean один на контекст.
dataSource() создаёт пул HikariCP, применяет миграцию и возвращает пул. Если миграция выбросит исключение, пул закрывается. При штатном завершении Spring вызывает close() через destroyMethod.
shelterService(dataSource) получает уже созданный Spring объект пула; создаёт общий JdbcTransactionManager, JdbcExecutor и три репозитория и передаёт их в знакомый конструктор ShelterService.
Это практически прежнее содержимое Main, вынесенное в Spring-конфигурацию.

### ShelterController.java
@RestController сообщает Spring, что методы обрабатывают HTTP-запросы и данные возвращаются в теле ответа (JSON).
@RequestMapping("/api") — общий префикс маршрутов.
Конструктор принимает ShelterService; Spring автоматически передаёт bean по типу (constructor injection).
@GetMapping — чтение; @PostMapping — создание или команда на одобрение; @DeleteMapping — удаление.
@PathVariable("id") достаёт часть URL, например 5 из /api/animals/5.
@RequestBody преобразует JSON в Java-объект через Jackson.
record AnimalInput, AdopterInput, RequestInput — маленькие классы только для входных данных. Пользователь не может передать свой id, статус или дату как часть создания (контроллер их не использует). Конструктор Animal сам присваивает начальный статус и дату.
Integer age (не int) позволяет отличить отсутствующее поле от нулевого возраста.
Возвращаемый Animal или List<Animal> сериализуется Jackson в JSON через геттеры.
@ResponseStatus(CREATED) возвращает HTTP 201; NO_CONTENT — 204 без тела.
Пример тела POST /api/animals:
    {"name":"Барсик","species":"CAT","breed":"Сибирская","age":3}

### ApiExceptionHandler.java
@RestControllerAdvice — общая обработка исключений веб-контроллеров.
@ExceptionHandler выбирает метод по типу исключения.
IllegalArgumentException → 400 (некорректный запрос или отсутствующая запись по существующим правилам сервиса).
IllegalStateException → 409, если действие запрещено текущим состоянием. Если есть вложенная причина (например SQLException), возвращается 500 и общее сообщение без SQL и паролей.
HttpMessageNotReadableException → 400, если JSON не разбирается.
ResponseEntity позволяет явно задать HTTP-статус и тело ответа. Map.of("message", текст) превращается в {"message":"..."}.
Это учебная API-реализация; для расширенной версии можно выделить своё исключение NotFound с кодом 404.

### ShelterService и ThreadLocal
Веб-сервер выполняет запросы в разных потоках. ThreadLocal<Connection> сохраняет соединение именно текущей транзакции и не позволяет JdbcExecutor случайно взять соединение другого потока.
При approveRequest менеджер выключает autoCommit, вызывает бизнес-операцию, commit при успехе и rollback при ошибке; finally удаляет значение из ThreadLocal. Пул возвращает соединение по close().
ThreadLocal не предотвращает гонку бизнес-правил. Поэтому approveRequest, createRequest и deleteAnimal помечены synchronized — для одного экземпляра ShelterService эти операции не выполняются одновременно.
Например, нельзя параллельно одобрить две заявки на одного пса. Это простая защита для одного сервера, НЕ распределённая блокировка. При нескольких экземплярах приложения нужны ограничения/блокировки PostgreSQL и пересмотр границ транзакций.
В остальном сервис и SQL не менялись (кроме форматирования). Нет ORM и Spring Data JPA: сохраняются JDBC из второй аттестации.

### static/index.html
Три раздела: животные, усыновители, заявки. Формы и таблицы обновляются без перезагрузки.
name у полей соответствует JSON-полям. required, min, maxlength помогают вводу, но серверная валидация остаётся обязательной.
Выбрать можно только животное IN_SHELTER. Одобрить — только заявку PENDING.
Кнопка «Подробнее» отправляет отдельный GET по ID. Удаление выполняется после подтверждения.

### static/app.js
api(url, method, data) — общая функция для fetch. Указывает HTTP-метод, JSON-тело и Content-Type.
await ждёт ответа без блокирования интерфейса. response.ok проверяет код ответа, 204 не содержит JSON.
loadData() читает три списка через Promise.all, строит таблицы, обновляет выпадающие списки.
document.createElement, insertRow, insertCell, textContent создают элементы и безопасно вставляют текст вместо исполнения HTML из базы.
connectForm() привязывает обработчик submit к форме; preventDefault отменяет обычную отправку; FormData собирает значения, Object.fromEntries создаёт JS-объект, Number переводит числа из строк. JSON.stringify преобразует объект в JSON.
change() выполняет изменение, показывает результат и заново загружает таблицы. Если сервер отвечает ошибкой, catch показывает её.
JavaScript не подключается к БД и не решает, разрешено ли одобрение: это делает ShelterService.

### Docker
Dockerfile: Maven собирает исполняемый Spring Boot jar в builder, второй образ запускает java -jar app.jar. EXPOSE описывает порт 8080.
docker-compose.yml: db — PostgreSQL с постоянным томом, app — Java-приложение с опубликованным портом 8080. Зависимость service_healthy ждёт БД. Учетные данные — из .env. Веб-порт привязан к localhost, а не открыт наружу.
application.properties — имя приложения, порт, представление дат JSON.
.gitignore и .dockerignore не дают случайно отправить .env в Git или контекст сборки.

## Маршруты

| Метод | URL | Действие |
|---|---|---|
| GET | /api/animals | Список животных |
| GET | /api/animals/{id} | Информация о животном |
| POST | /api/animals | Добавить животное |
| DELETE | /api/animals/{id} | Удалить животное |
| GET | /api/adopters | Список усыновителей |
| POST | /api/adopters | Добавить усыновителя |
| GET | /api/requests | Список заявок |
| POST | /api/requests | Создать заявку |
| POST | /api/requests/{id}/approve | Одобрить заявку |

## Что показать преподавателю

1. На странице добавить кота и пса, проверить появление в таблице.
2. Добавить двух усыновителей. Создать две заявки на одного кота.
3. Одобрить первую: кот получает ADOPTED, первая заявка APPROVED, вторая REJECTED.
4. Попытаться удалить животное с заявкой — сервис должен отказать.
5. Открыть http://localhost:8080/api/animals — браузер покажет JSON.
6. Открыть DevTools → Network и посмотреть GET/POST.
7. Перезапустить docker compose, не удаляя том, и убедиться, что данные остались.
8. Запустить все тесты через src/test/java → Run All Tests (Docker Desktop должен работать). Добавлен ShelterControllerTest — тестирует маршруты MockMvc с in-memory репозиториями без HTTP-сервера и без БД. JdbcIntegrationTest проверяет реальный PostgreSQL и rollback через Testcontainers.

## Ограничения

Учебное локальное приложение без авторизации, разграничения ролей и защиты для публичного размещения. Не выставлять его в интернет.
Не меняй V1 уже применённой миграции. При расхождении checksum сначала сравни исходник с версией своего проекта.
В среде подготовки прошли проверка синтаксиса app.js (node --check), разбор pom.xml и docker-compose.yml. Загрузка Maven-зависимостей не удалась из-за сетевого ограничения; также нет javac и Docker. Сборку Java, запуск HTTP и интеграционные тесты нужно подтвердить на своём компьютере.
