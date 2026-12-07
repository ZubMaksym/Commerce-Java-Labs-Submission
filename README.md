# Cosmo Cats Intergalactic Marketplace

Spring Boot каталог космічних товарів. Лаба 1 — [контракт API](src/main/resources/api-specs/products.yml), Лаба 2 — тести, Лаба 3 — PostgreSQL і Liquibase, Лаба 4 — замовлення через Kafka й Avro.

## Запуск

Потрібні JDK 21 або новіший і Docker. З кореня репозиторію:

```powershell
docker compose up -d --wait
.\gradlew.bat bootRun --args="--spring.profiles.active=demo"
```

У Linux і macOS використовуйте `./gradlew`. Профіль `demo` додає два товари. PostgreSQL зберігає дані в Docker volume після `docker compose down`. Локальний порт БД — `5433`, обмінника WireMock — `8089`.

## Перевірка

```powershell
curl.exe "http://localhost:8080/api/products?page=0&size=1"
curl.exe "http://localhost:8080/api/products/00000000-0000-4000-8000-000000000001/lunar-price"
curl.exe "http://localhost:8080/api/reports/top-products?since=2026-01-01T00:00:00Z&limit=5"
.\gradlew.bat clean build
```

У свіжому каталозі з профілем `demo` перший запит поверне один товар і `totalElements: 2`, другий — `10.62 LCR`. Звіт ранжує товари за кількістю куплених одиниць. До першого замовлення він повертає `[]`.

## Замовлення через Kafka

```powershell
$body = '{"catNames":["Мурка","Сіріус"],"items":[{"productId":"00000000-0000-4000-8000-000000000001","quantity":2}]}'
Invoke-RestMethod http://localhost:8080/api/orders -Method Post -ContentType 'application/json; charset=utf-8' -Body $body
curl.exe http://localhost:8081/subjects/order-placed-value/versions/latest
curl.exe "http://localhost:8080/api/reports/top-products?since=2026-01-01T00:00:00Z"
```

`202 Accepted` з `orderId` означає, що Kafka підтвердила прийом події. Consumer записує замовлення в PostgreSQL окремо. Після запису звіт покаже дві куплені одиниці Comet Yarn, якщо це перше замовлення.

Подія `order-placed` має [Avro-схему](src/main/resources/avro/order-placed.avsc), а Schema Registry зберігає її під `order-placed-value`. Ключ повідомлення — номер замовлення. Ціни беруться з каталогу й передаються в сотих частках GCR. Повторна доставка з тим самим номером пропускається. Consumer повторює тимчасово невдалі записи двічі та логує вичерпані спроби.

## База даних

[Міграції Liquibase](src/main/resources/db/changelog) створюють таблиці категорій, товарів, замовлень і позицій. Назва товару унікальна в межах категорії. Позиція замовлення зберігає ціну на момент купівлі. PostgreSQL захищає товари в оформлених замовленнях від видалення. Для пошуку замовлення використовується його зовнішній номер, для зв’язку з позиціями — внутрішній ключ із sequence.

Інтеграційні тести піднімають PostgreSQL через Testcontainers. Kafka-тест використовує Embedded Kafka й тестовий Schema Registry. Gradle перевіряє поріг 80% покриття рядків. Звіт — `build/reports/coverage/html/index.html`, у GitHub Actions — артефакт `test-coverage-report`.
