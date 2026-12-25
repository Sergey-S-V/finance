# Finance

REST API для управления пользователями, подразделениями и счетами. 
Приложение использует Java 21, Spring Boot, PostgreSQL 17 и Flyway. Базовый путь API — `/api/v1`

## Локальный запуск (test)

Нужен работающий Docker с Compose. Команды выполняются из корня проекта в PowerShell

1. Если файла `.env` ещё нет, выполните `Copy-Item .env.example .env`.
2. Задайте `TEST_DB_PASSWORD`. Для Google укажите `GOOGLE_CLIENT_ID` и `GOOGLE_CLIENT_SECRET` веб-клиента OAuth
3. Сгенерируйте ключ JWT и скопируйте результат в `JWT_SECRET_BASE64`. Нужны минимум 32 
случайных байта в Base64. Для каждого окружения используйте отдельный ключ

```powershell
$key = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($key)
[Convert]::ToBase64String($key)
```

4. Запустите приложение и БД. Дождитесь сообщения `Started FinanceApplication`

```powershell
docker compose up -d --build
docker compose logs -f app
```

API доступен на `http://localhost:8080`. Запрос `GET /api/v1/accounts` без токена должен вернуть `401`

Для запуска из IDEA поднимите только БД командой `docker compose up -d postgres`. Укажите JDK 21,
подключите `.env` к конфигурации запуска `FinanceApplication` и проверьте `SPRING_PROFILES_ACTIVE=test`
По умолчанию PostgreSQL доступен на `localhost:5432`. Если порт занят, измените порт хоста в `docker-compose.yml` и в
`TEST_DB_URL` для IDEA. Внутри Compose приложение подключается к `postgres:5432`

Flyway создаёт таблицы без пользователей. На новой базе один раз создайте администратора после запуска приложения
Сгенерируйте BCrypt-хеш. Команда запросит пароль дважды. Используйте пароль до 72 байт в UTF-8. Скопируйте из результата только хеш после `admin:`

```powershell
docker run --rm -it httpd:2.4-alpine htpasswd -nBC 10 admin
docker compose exec postgres psql -U finance_test -d finance_test
```

Если изменили `TEST_DB_USER`, подставьте его в аргумент `-U`. В консоли psql выполните первую строку, вставьте хеш по запросу, затем выполните остальной блок

```sql
\prompt 'BCrypt hash: ' password_hash
BEGIN;
INSERT INTO department (id, name, code) VALUES (gen_random_uuid(), 'Finance', 'FIN');
INSERT INTO users (id, email, department_id, role, password_hash)
SELECT gen_random_uuid(), 'admin', id, 'ADMIN', :'password_hash'
FROM department WHERE code = 'FIN';
COMMIT;
\q
```

## Аутентификация

- `POST /api/v1/auth/login` принимает JSON с полями `email` и `password`. Для первого входа укажите `admin` в поле `email` и пароль, который вводили при создании хеша
- Ответ содержит `accessToken`, `refreshToken` и `expiresAt` в UTC. Для защищённых запросов передавайте заголовок `Authorization: Bearer <accessToken>`
- `POST /api/v1/auth/refresh` принимает JSON с полем `refreshToken` и возвращает новую пару токенов. Старый refresh-токен перестаёт действовать. Для выхода отправьте актуальный refresh-токен в том же формате на `POST /api/v1/auth/logout`

### Google OAuth2

1. Укажите в настройках веб-клиента Google адрес `http://localhost:8080/login/oauth2/code/google`
2. Войдите администратором и получите ID подразделения через `GET /api/v1/departments`. Создайте сотрудника через `POST /api/v1/users` с полями `email`, `departmentId`, 
`role` и `password`. Укажите точный адрес Google, роль `EMPLOYEE` и уникальный локальный пароль. Пароль Google вводить в API не нужно
3. Откройте в браузере `http://localhost:8080/oauth2/authorization/google`. После подтверждения входа API вернёт JSON с токенами
Доступ получают только пользователи с подтверждённым email и существующей записью в БД. Подразделение и права назначает администратор.

## Запуск в профиле prod

Подготовьте отдельную базу PostgreSQL, доступную из контейнера. Пользователю БД нужны права на создание таблиц и представлений для Flyway
Если БД находится на хосте Docker Desktop, в JDBC-адресе используйте `host.docker.internal` вместо `localhost`
Создайте локальный файл `.env.prod` и заполните пустые значения. Укажите адрес БД в формате `jdbc:postgresql://HOST:5432/DB_NAME`
Для OAuth зарегистрируйте URL возврата с фактическим адресом сервиса

```dotenv
SPRING_PROFILES_ACTIVE=prod
DB_URL=
DB_USER=
DB_PASSWORD=
JWT_SECRET_BASE64=
JWT_ACCESS_TTL=15m
JWT_REFRESH_TTL=7d
GOOGLE_CLIENT_ID=
GOOGLE_CLIENT_SECRET=
ROOT_LOG_LEVEL=INFO
APP_LOG_LEVEL=INFO
```

```powershell
docker build -t finance-api .
docker run --rm --name finance-api-prod --env-file .env.prod -p 127.0.0.1:8080:8080 finance-api
```

Освободите порт 8080 перед запуском. Профиль выбирается при старте контейнера. Для пустой БД выполните шаги создания 
первого администратора, подключившись через psql к этой базе

## Логирование и тесты

Стартер автоматически выводит профиль, версию сборки, хост, порт и имя БД, время старта контекста и длительность запуска. Для отключения задайте `STARTUP_LOGGER_ENABLED=false`.
Для проверки проекта нужны JDK 21 и Docker. Выполните `.\mvnw.cmd verify` в PowerShell или `sh mvnw verify` в Linux с установленным `unzip`. Testcontainers запускает отдельную PostgreSQL
В `GoogleAuthIT` данные пользователя Google имитируются, реальные ключи и аккаунт не нужны.