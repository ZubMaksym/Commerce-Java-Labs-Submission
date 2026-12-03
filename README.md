# Cosmo Cats Intergalactic Marketplace

Spring Boot каталог космічних товарів. Лаба 1 — [контракт API](src/main/resources/api-specs/products.yml), Лаба 2 — тести, Лаба 3 — PostgreSQL 17, Liquibase і Spring Data JPA.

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

У свіжому каталозі з профілем `demo` перший запит поверне один товар і `totalElements: 2`, другий — `10.62 LCR`. Звіт ранжує товари за сумою куплених одиниць. До першого замовлення він повертає `[]`.

## База даних

[Міграції Liquibase](src/main/resources/db/changelog) створюють таблиці категорій, товарів, замовлень і позицій. Назва товару унікальна в межах категорії. Позиція замовлення зберігає ціну на момент купівлі. PostgreSQL захищає товари в оформлених замовленнях від видалення. Для пошуку замовлення використовується його зовнішній номер, для зв’язку з позиціями — внутрішній ключ із sequence.

Інтеграційні тести піднімають окремий PostgreSQL через Testcontainers і застосовують ті самі міграції. Gradle перевіряє поріг 80% покриття рядків. Звіт — `build/reports/coverage/html/index.html`, у GitHub Actions — артефакт `test-coverage-report`.
