# Explore With Me

Сервис событий: категории, подборки, события, заявки на участие, комментарии и просмотры.

Снаружи запросы принимает Gateway на порту 8080. Сервисы регистрируются в Eureka (порт 8761) и получают настройки из Config Server.

## Архитектура

- `user-service` — пользователи. Схема `user_svc` в базе `ewm`.
- `event-service` — категории, события и подборки. Схема `event_svc` в базе `ewm`. Сюда же пишутся просмотры.
- `request-service` — заявки на участие. Схема `request_svc` в базе `ewm`.
- `comment-service` — комментарии. Схема `comment_svc` в базе `ewm`.
- `stats-server` — хранение просмотров. Отдельная база `stats`.

База `ewm` — PostgreSQL на порту 5433, `stats` — на 5432. У каждого сервиса свои таблицы. В событии и комментарии имя пользователя сохраняется при создании.

Сервисы вызывают друг друга через OpenFeign по имени из Eureka. Если сервис заявок недоступен, число подтверждённых заявок у события равно 0.

Настройки лежат в `infra/config-repo`, по файлу на сервис. Там же маршруты Gateway. Config Server читает эту папку. В `application.yml` сервиса указаны имя и адрес Config Server.

Инфраструктура в модуле `infra`: `discovery-server`, `config-server`, `gateway-server`.

## Внутренний API

Эти методы не проходят через Gateway.

- `GET /internal/users/{id}` — id и имя пользователя.
- `GET /internal/events/{id}` — инициатор, статус события, лимит участников и модерация заявок.
- `POST /internal/requests/confirmed-counts` — число подтверждённых заявок по списку id событий.

## Внешний API

- [основной сервис](ewm-main-service-spec.json)
- [статистика](ewm-stats-service-spec.json)
