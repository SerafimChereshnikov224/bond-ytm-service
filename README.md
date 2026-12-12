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

## CI/CD

`.github/workflows/ci-cd.yml`: сборка и тесты на каждый push в `main`/`develop` и pull request,
кэш Maven-зависимостей, артефакт сборки и публикация jar в GitHub Release по тегу `v*.*.*`.
