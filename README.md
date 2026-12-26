# Сервис перевода денег

Курсовой проект по [заданию Нетологии](https://github.com/netology-code/jd-homeworks/blob/master/diploma/moneytransferservice.md).
Учебная модель переводит условные рубли между двумя тестовыми картами. **Не вводите реальные реквизиты.**

## Запуск

Нужны JDK 21, Maven 3.9, Docker с Compose v2, curl и sh (на Windows подойдёт Git Bash). Выполните в каталоге с pom.xml.

```sh
mvn clean package
sh front.sh
docker compose up --build -d
```

Скрипт загружает готовую сборку [FRONT](https://github.com/serp-ya/card-transfer) с GitHub Pages без изменений. После запуска Spring откройте [форму](http://localhost:3000/card-transfer/) на той же машине. API слушает http://localhost:5500. Чтобы остановить оба контейнера, выполните `docker compose down`.

Для запуска одного API можно выполнить `mvn spring-boot:run` без Compose и открыть [демо FRONT](https://serp-ya.github.io/card-transfer/).

| Карта | Срок | CVC | Начальный остаток |
|---|---|---|---|
| 4111111111111111 | 12/35 | 123 | 100 000 ₽ |
| 5555555555554444 | 12/35 | 123 | 50 000 ₽ |

Переводы работают в обе стороны. FRONT автоматически отправляет тестовый код 0000. SMS и подключения к банку нет.

## Пример перевода 100 ₽

```sh
curl -i http://localhost:5500/transfer -H 'Content-Type: application/json' \
  -d '{"cardFromNumber":"4111111111111111","cardFromValidTill":"12/35","cardFromCVV":"123","cardToNumber":"5555555555554444","amount":{"value":10000,"currency":"RUR"}}'
```

Скопируйте значение operationId из ответа и замените ID в следующей команде.

```sh
curl -i http://localhost:5500/confirmOperation -H 'Content-Type: application/json' \
  -d '{"operationId":"ID","code":"0000"}'
```

Оба ответа при успехе имеют статус 200 и вид `{"operationId":"ID"}`. После подтверждения с первой карты спишется 101 ₽, на вторую поступит 100 ₽. Повторное подтверждение вернёт 400. Ошибки ввода возвращают 400, внутренние ошибки — 500. Формат ошибки соответствует [спецификации](api.yaml), например `{"message":"Неверный код","id":1}`. Для запросов используйте адрес из примеров, поскольку FRONT ожидает порт 5500.

## Архитектура

```mermaid
flowchart LR
    N[Nginx 3000] -->|HTML и JS| B[Браузер]
    B -->|POST JSON| C[TransferController 5500]
    C --> S[TransferService]
    S --> M[(Карты и заявки в памяти)]
    S --> J[Journal]
    J --> L[(logs/transfers.log)]
```

* Spring Boot читает порт и путь журнала из src/main/resources/application.properties. Переменные SERVER_PORT и TRANSFER_LOG переопределяют настройки. Для совместимости с FRONT оставьте порт 5500.
* Контроллер проверяет структуру запроса через Jakarta Validation. Errors формирует ответы об ошибках.
* TransferService хранит остатки в Map с номером карты в качестве ключа и суммой в копейках типа long. Срок и CVC общие для двух тестовых карт. Заявки хранятся по UUID без CVC. Перезапуск сбрасывает остатки и заявки.
* При создании заявки деньги не резервируются. Комиссия составляет 1% с округлением до ближайшей копейки вверх при половине. Валюта RUR или RUB. При подтверждении сервис повторно проверяет остаток, записывает результат, меняет оба баланса и удаляет заявку. Методы синхронизированы в пределах одного экземпляра JVM.
* Journal дописывает время UTC, UUID, последние четыре цифры обеих карт, сумму и комиссию в копейках и результат. В Compose журнал сохраняется в каталоге logs на хосте. Если запись не удалась, списание не выполняется.

## Проверка

`mvn test` запускает модульные тесты JUnit 5 с Mockito. Для полной проверки выполните `mvn clean verify` при работающем Docker. TransferIT запускает собранный JAR через Testcontainers на случайном порту и проверяет HTTP-ответы, повторное подтверждение и журнал.
