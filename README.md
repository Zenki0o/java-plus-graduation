# Explore With Me

Сервис событий: категории, подборки, события, заявки на участие, комментарии и рекомендации.

Снаружи запросы принимает Gateway на порту 8080. Сервисы регистрируются в Eureka (порт 8761) и получают настройки из Config Server.

## Архитектура

- `user-service` — пользователи. Схема `user_svc` в базе `ewm`.
- `event-service` — категории, события и подборки. Схема `event_svc` в базе `ewm`. Рейтинг события читается из Analyzer.
- `request-service` — заявки на участие. Схема `request_svc` в базе `ewm`. Создание заявки отправляет регистрацию в Collector.
- `comment-service` — комментарии. Схема `comment_svc` в базе `ewm`.
- `collector` — принимает действие пользователя по gRPC и пишет его в Kafka.
- `aggregator` — читает действия, считает сходство мероприятий в памяти и пишет результат в Kafka.
- `analyzer` — хранит сходство и веса действий, отдаёт рекомендации по gRPC. Схема `analyzer` в базе `stats`.
- `stats-server` — прежнее хранение просмотров. База `stats`. `event-service` его больше не вызывает.

База `ewm` — PostgreSQL на порту 5433, `stats` — на 5432. У каждого сервиса свои таблицы. В событии и комментарии имя пользователя сохраняется при создании.

Kafka поднимается вместе с базами. Топики: `stats.user-actions.v1` и `stats.events-similarity.v1`.

Сервисы вызывают друг друга через OpenFeign по имени из Eureka. Collector и Analyzer вызываются по gRPC, адрес берётся из Eureka. Если сервис заявок недоступен, число подтверждённых заявок у события равно 0. Если Analyzer недоступен, рейтинг равен 0.

Настройки лежат в `infra/config-repo`, по файлу на сервис. Там же маршруты Gateway. Config Server читает эту папку. В `application.yml` сервиса указаны имя и адрес Config Server.

Инфраструктура в модуле `infra`: `discovery-server`, `config-server`, `gateway-server`.

## Внутренний API

Эти методы не проходят через Gateway.

- `GET /internal/users/{id}` — id и имя пользователя.
- `GET /internal/events/{id}` — инициатор, статус события, лимит участников и модерация заявок.
- `POST /internal/requests/confirmed-counts` — число подтверждённых заявок по списку id событий.
- `GET /internal/requests/confirmed` — есть ли подтверждённая заявка пользователя на событие.

## Внешний API

Просмотр, рекомендации и лайк передают пользователя в заголовке `X-EWM-USER-ID`.

- `GET /events/{id}` отправляет просмотр в Collector.
- `GET /events/recommendations` возвращает рекомендации для этого пользователя.
- `PUT /events/{eventId}/like` ставит лайк. Без подтверждённой заявки на это событие ответ `400`.
- Список `GET /events` действие не записывает. Сортировка `VIEWS` идёт по полю `rating`.

Остальные методы:

- [основной сервис](ewm-main-service-spec.json)
- [статистика](ewm-stats-service-spec.json)
