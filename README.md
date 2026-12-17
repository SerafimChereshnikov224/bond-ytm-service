# bond-ytm-service

Консольное Java-приложение: расчёт эффективной доходности к погашению (YTM) облигации
с учётом налога на купоны и дисконт при погашении и с реинвестированием купонов по найденной YTM.

## Модель

- Купоны выплачиваются `m` раз в год (`m = 1, 2, 4, 12`), купон облагается налогом.
- Дисконт при погашении (`face - price > 0`) облагается налогом, премия — нет.
- Номинальная YTM `y` находится из уравнения грязной цены:

```
price = Σ (netCoupon / (1 + y/m)^k) + netRedemption / (1 + y/m)^n
```

- Эффективная годовая доходность: `(1 + y/m)^m - 1`.
- Будущая стоимость при реинвестировании по YTM: `FV = Σ netCoupon·(1 + y/m)^(n-k) + netRedemption`,
  доходность за срок владения `FV / price - 1`.

## Запуск

```bash
java -jar target/bond-ytm-service.jar --face 1000 --coupon 8 --m 2 --years 5 --price 950 --tax 13
java -jar target/bond-ytm-service.jar --face 1000 --coupon 8 --m 2 --years 5 --price 950 --tax 13 --json
```

`--coupon` и `--tax` задаются в процентах. `--json` переключает формат вывода.

Пример вывода:

```
Bond YTM calculation
  face value ................. 1000.0000
  coupon rate ................ 8.000000 %
  coupons per year ........... 2
  years to maturity .......... 5
  purchase price ............. 950.0000
  tax rate ................... 13.000000 %
  tax on discount ............ 6.5000
  periods .................... 10
  net coupon ................. 34.8000
  net redemption ............. 993.5000
  nominal YTM ................ 8.087539 %
  effective YTM .............. 8.251059 %
  future value ............... 1412.1615
  total return ............... 48.648584 %
  bisection iterations ....... 51
```

## Сборка

```bash
mvn clean verify
```

Требуется JDK 21.

## Docker

`Dockerfile` использует multistage build:

- `build` — `maven:3.9-eclipse-temurin-21`: загрузка зависимостей, сборка `mvn clean package`;
- `runtime` — `eclipse-temurin:21-jre-alpine`: только JRE и `bond-ytm-service.jar`, запуск от непривилегированного пользователя `app`, точка входа — `java -jar /app/app.jar`.

Исходники, Maven и JDK в финальный образ не попадают.

### Локальная сборка и запуск

```bash
docker build -t bond-ytm-service:local .
docker run --rm bond-ytm-service:local --face 1000 --coupon 8 --m 2 --years 5 --price 950 --tax 13
docker run --rm bond-ytm-service:local --face 1000 --coupon 8 --m 2 --years 5 --price 950 --tax 13 --json
```

Аргументы командной строки передаются контейнеру как аргументы `ENTRYPOINT`.

### Запуск опубликованного образа из GHCR

```bash
docker pull ghcr.io/serafimchereshnikov224/bond-ytm-service:1.0.0
docker run --rm ghcr.io/serafimchereshnikov224/bond-ytm-service:1.0.0 \
  --face 1000 --coupon 8 --m 2 --years 5 --price 950 --tax 13
```

Если образ в GHCR приватный, перед `pull` нужна авторизация: `echo $GITHUB_TOKEN | docker login ghcr.io -u <username> --password-stdin`.

### Теги образа

Образ публикуется в GitHub Container Registry (`ghcr.io/<owner>/bond-ytm-service`), теги формирует `docker/metadata-action`:

| Тег | Когда присваивается |
| --- | --- |
| `1.0.0`, `1.0` | push git-тега `v1.0.0` (semver) |
| `latest`, `main` | push в `main` |
| `develop` | push в `develop` |
| `sha-<short sha>` | каждый push (уникальная привязка к коммиту) |

## CI/CD

`.github/workflows/ci-cd.yml`:

- `build-and-test` — сборка и тесты на каждый push в `main`/`develop`, pull request и ручной запуск, кэш Maven-зависимостей, артефакт сборки;
- `release` — публикация jar в GitHub Release по тегу `v*.*.*`;
- `docker-image` — после успешных тестов собирает образ из `Dockerfile` (multistage), тегирует через `docker/metadata-action`, логинится в GHCR (`docker/login-action`, `GITHUB_TOKEN`) и пушит (`docker/build-push-action`), затем проверяет опубликованный образ smoke-тестом (`docker run ... --json`). Выполняется на push (ветки `main`/`develop`, теги `v*.*.*`) и `workflow_dispatch`; на pull request не запускается.
