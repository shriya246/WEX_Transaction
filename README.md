# Purchase Transaction Service

A Spring Boot service that stores purchase transactions and retrieves them converted to a target currency using the US Treasury Reporting Rates of Exchange.

## Requirements

- Java 17+
- Maven (wrapper included)

## Running locally

```bash
./mvnw spring-boot:run
```

App runs on `http://localhost:8080`. Uses an in-memory H2 database — no setup needed.

## API

### Store a transaction

```
POST /transactions
Content-Type: application/json
```

```json
{
  "description": "Office supplies",
  "transactionDate": "2024-03-15",
  "amount": 49.99
}
```

- `description` — max 50 characters
- `transactionDate` — format `YYYY-MM-DD`
- `amount` — positive value

Response `201 Created`:

```json
{
  "id": "9b68b3f8-f05b-49f8-a241-8149e037ea79",
  "description": "Office supplies",
  "transactionDate": "2024-03-15",
  "amount": 49.99
}
```

---

### Retrieve with currency conversion

```
GET /transactions/{id}?currency={country}
```

The `currency` parameter is the country name as listed in the Treasury API — for example `Canada`, `Japan`, `Mexico`, `Australia`.

Response `200 OK`:

```json
{
  "id": "9b68b3f8-f05b-49f8-a241-8149e037ea79",
  "description": "Office supplies",
  "transactionDate": "2024-03-15",
  "amount": 49.99,
  "exchangeRate": 1.392,
  "convertedAmount": 69.59,
  "currency": "Canada"
}
```

Returns `404` if the transaction does not exist.  
Returns `422` if no exchange rate is available within 6 months of the purchase date.

---

## Running tests

```bash
./mvnw test
```

## Notes

- Exchange rate lookup uses the most recent rate on or before the transaction date, within a 6-month window.
- The Treasury API organizes rates by country. Passing `Canada` correctly identifies the Canadian Dollar — using just `Dollar` would be ambiguous since multiple countries use it.
