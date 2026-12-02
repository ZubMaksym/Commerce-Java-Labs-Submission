# Cosmo Cats Intergalactic Marketplace

Лабораторна №1 — REST API каталогу товарів на Spring Boot. Товари зберігаються в пам’яті до перезапуску. CRUD, пагінацію та формат помилок описано в [контракті OpenAPI](src/main/resources/api-specs/products.yml).

## Запуск

З кореня репозиторію, з JDK 21 або новішим:

```powershell
.\mvnw.cmd package
java -jar target/intergalactic-market-1.0.0.jar
```

У Linux і macOS перша команда — `./mvnw package`.

## Перевірка

В іншому терміналі PowerShell:

```powershell
$api = 'http://localhost:8080/api/products'
curl.exe -i "${api}?page=0&size=1"
curl.exe -i "${api}?size=0"
```

Перший запит поверне `200` і один товар у `content`. Другий — `400` з типом відповіді `application/problem+json`.

Для перевірки обмінника запустіть `docker compose up -d`. [Ціна першого товару в місячних кредитах](http://localhost:8080/api/products/00000000-0000-4000-8000-000000000001/lunar-price) має бути **10,62 LCR**. Після перевірки зупиніть WireMock командою `docker compose down`.

## Lab 2 — тести

У Windows запустіть `.\gradlew.bat clean build`, у Linux або macOS — `./gradlew clean build`. WireMock стартує на вільному порту під час тестів. JaCoCo перевіряє поріг 80% рядків для проєкту загалом і кожного з двох сервісів. Локальний звіт — `build/reports/coverage/html/index.html`, у GitHub Actions — артефакт `test-coverage-report`.
