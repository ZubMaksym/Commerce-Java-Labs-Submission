# Cosmo Cats Intergalactic Marketplace

Лабораторна 1. Каталог працює в пам’яті. Після перезапуску в каталозі знову два початкові товари.

## Запуск

Потрібен JDK 21 або новіший. З кореня репозиторію у Windows:

```powershell
.\mvnw.cmd package
java -jar target/intergalactic-market-1.0.0.jar
```

У Linux чи macOS збірку запускає `./mvnw package`. Локальна адреса каталогу — `http://localhost:8080/api/products`. Список приймає `page` та `size`. Повний опис полів, статусів і помилок містить [контракт OpenAPI](src/main/resources/api-specs/products.yml).

## Перевірка вручну в PowerShell

```powershell
$catalog = 'http://localhost:8080/api/products'
$body = @{ name='Star Ribbon'; category='TOYS'; price=12.50; sellerEmail='pilot@cosmo.example' }
$product = Invoke-RestMethod $catalog -Method Post -ContentType application/json -Body ($body | ConvertTo-Json)
Invoke-RestMethod "$catalog/$($product.id)"
$body.price = 15.25
Invoke-RestMethod "$catalog/$($product.id)" -Method Put -ContentType application/json -Body ($body | ConvertTo-Json)
Invoke-RestMethod "${catalog}?page=0&size=1"
Invoke-RestMethod "$catalog/$($product.id)" -Method Delete
```

Повторний DELETE повертає 204. Спроба отримати видалений товар повертає 404. Для перевірки помилок полів спробуйте POST із ціною 0 та назвою `Milk`.

## Курс місячного кредиту

Для конвертації ціни запустіть `docker compose up -d`. WireMock на порту 8089 віддає курс 1,25 LCR за GCR. Додаток читає курс через Spring RestClient, множить ціну товару на курс і округлює до сотих за правилом HALF_EVEN. Для першого початкового товару відповідь містить 10,62 LCR.

```powershell
Invoke-RestMethod 'http://localhost:8080/api/products/00000000-0000-4000-8000-000000000001/lunar-price'
docker compose down
```

Адресу обмінника задає `EXCHANGE_BASE_URL`. Коли обмінник недоступний, запит ціни в LCR повертає 503. CRUD використовує тільки локальний каталог.
