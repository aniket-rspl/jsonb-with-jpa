# Spring Boot JSONB User Testing App

Spring Boot 4.0.3 app to learn three ways of operating on PostgreSQL JSONB through JPA.

## Prerequisites

- Java 25
- Maven 3.9+
- PostgreSQL on local port 5432

## Setup

```bash
psql -U postgres -f scripts/local-postgres-setup.sql
mvn spring-boot:run
```

Default DB config in `application.yml`:

```yaml
url: jdbc:postgresql://localhost:5432/jsonbtest
username: postgres
password:
```

## Three JPA + JSONB Approaches

All three APIs target one user and show a different way to work with `extra_data` JSONB.

| # | API | JPA pattern | What happens |
|---|-----|-------------|--------------|
| 1 | `GET /api/calculations/users/{id}/via-entity` | Entity mapping | JPA loads full `User`. `extraData` is `Map<String,Object>` via `@JdbcTypeCode(SqlTypes.JSON)`. Java sums all numeric values. |
| 2 | `GET /api/calculations/users/{id}/via-field-projection?field=bonus&whereField=department&whereValue=Engineering` | Native query + JSONB WHERE | JPA runs `extra_data ->> 'bonus'` in SELECT and `extra_data ->> 'department' = 'Engineering'` in WHERE. Returns one text value. Java applies 10% uplift. |
| 3 | `GET /api/calculations/users/{id}/via-db-function` | Native query + DB JSONB math | PostgreSQL computes `bonus + commission + metrics.score` using `->>`, `#>>`, and `::numeric`. JPA returns the final scalar. |

## Seed data reference

| id | username | active | extra_data |
|----|----------|--------|------------|
| 1 | alice | true | `{"department":"Engineering","bonus":5000,"metrics":{"score":85}}` |
| 2 | bob | true | `{"department":"Sales","bonus":3000,"commission":1200}` |
| 3 | carol | true | `{"department":"Engineering","bonus":"4500","tags":["remote"]}` |
| 4 | dave | false | `{"department":"Support","bonus":2000}` |

Note: `carol` stores `bonus` as a JSON string (`"4500"`), not a number. That is intentional to show Java and PostgreSQL both parse numeric text from JSONB.

---

## Expected calculation results (verification guide)

Each calculation API returns JSON like:

```json
{
  "userId": 1,
  "approach": "FIELD_PROJECTION",
  "description": "...",
  "result": 5500.0
}
```

Use `result` to verify JSONB read and math. Use `description` to confirm which JPA pattern ran.

### What each approach does in the backend

**Approach 1 (`via-entity`)**

1. JPA loads the full `User` row.
2. Hibernate maps `extra_data` JSONB to `Map<String, Object>`.
3. Java walks the map recursively and sums every numeric value (numbers and numeric strings).
4. Strings like `"Engineering"` and arrays like `["remote"]` are skipped.

**Approach 2 (`via-field-projection`)**

1. JPA runs a native SQL query (does not load the full entity).
2. PostgreSQL reads one key: `extra_data ->> 'field'` (e.g. `bonus`).
3. PostgreSQL filters with JSONB in WHERE: `extra_data ->> 'whereField' = 'whereValue'`.
4. If no row matches the filter, API returns **404**.
5. Java parses the returned text as a number, then applies **10% uplift**: `result = value × 1.10`.

Default query params: `field=bonus`, `whereField=department`, `whereValue=Engineering`.

**Approach 3 (`via-db-function`)**

1. JPA runs a native SQL query (does not load the full entity).
2. PostgreSQL computes in one expression:
   - `(extra_data ->> 'bonus')::numeric`
   - `+ (extra_data ->> 'commission')::numeric`
   - `+ (extra_data #>> '{metrics,score}')::numeric`
3. Missing keys become `0` via `COALESCE`.
4. Java returns the scalar from the database with no extra math.

---

### User 1 (alice) step-by-step

**extra_data:** `bonus=5000`, `department=Engineering`, `metrics.score=85`

| Approach | Request | Backend steps | Expected `result` |
|----------|---------|---------------|-------------------|
| 1 | `GET .../users/1/via-entity` | Sum all numbers: 5000 + 85 | **5085.0** |
| 2 | `GET .../users/1/via-field-projection` (defaults) | DB reads `bonus` where `department=Engineering` → `5000`; Java: 5000 × 1.10 | **5500.0** |
| 3 | `GET .../users/1/via-db-function` | DB: 5000 + 0 + 85 | **5085.0** |

Approach 2 breakdown for user 1:

```
extra_data->>'bonus'           → "5000"     (only if department = Engineering)
Java uplift                    → 5000 × 1.10 = 5500
```

Wrong filter example (should fail):

```
GET .../users/1/via-field-projection?whereValue=Sales
→ 404 (alice is Engineering, not Sales)
```

```bash
curl "http://localhost:8080/api/calculations/users/1/via-entity"
curl "http://localhost:8080/api/calculations/users/1/via-field-projection?field=bonus&whereField=department&whereValue=Engineering"
curl "http://localhost:8080/api/calculations/users/1/via-db-function"
```

---

### User 2 (bob)

**extra_data:** `bonus=3000`, `commission=1200`, `department=Sales`

| Approach | Expected `result` | How to verify |
|----------|-------------------|---------------|
| 1 | **4200.0** | 3000 + 1200 |
| 2 (defaults: Engineering) | **404** | department is Sales, filter does not match |
| 2 (`whereValue=Sales`) | **3300.0** | 3000 × 1.10 |
| 3 | **4200.0** | 3000 + 1200 + 0 |

```bash
curl "http://localhost:8080/api/calculations/users/2/via-entity"
curl "http://localhost:8080/api/calculations/users/2/via-field-projection?field=bonus&whereField=department&whereValue=Sales"
curl "http://localhost:8080/api/calculations/users/2/via-db-function"
```

---

### User 3 (carol)

**extra_data:** `bonus="4500"` (string), `department=Engineering`, `tags=["remote"]`

| Approach | Expected `result` | How to verify |
|----------|-------------------|---------------|
| 1 | **4500.0** | only numeric value; `"remote"` is skipped |
| 2 (defaults) | **4950.0** | 4500 × 1.10 |
| 3 | **4500.0** | 4500 + 0 + 0 (no commission, no metrics) |

```bash
curl "http://localhost:8080/api/calculations/users/3/via-entity"
curl "http://localhost:8080/api/calculations/users/3/via-field-projection"
curl "http://localhost:8080/api/calculations/users/3/via-db-function"
```

---

### User 4 (dave)

**extra_data:** `bonus=2000`, `department=Support`, user is **inactive** (calculations still work by user id)

| Approach | Expected `result` | How to verify |
|----------|-------------------|---------------|
| 1 | **2000.0** | only bonus |
| 2 (defaults: Engineering) | **404** | department is Support |
| 2 (`whereValue=Support`) | **2200.0** | 2000 × 1.10 |
| 3 | **2000.0** | 2000 + 0 + 0 |

```bash
curl "http://localhost:8080/api/calculations/users/4/via-entity"
curl "http://localhost:8080/api/calculations/users/4/via-field-projection?field=bonus&whereField=department&whereValue=Support"
curl "http://localhost:8080/api/calculations/users/4/via-db-function"
```

---

### Quick checklist: JSONB is working correctly

- [ ] `GET /api/users/1` returns `extraData` with nested `metrics.score` (proves JSONB save/load via JPA).
- [ ] Approach 1 for user 1 returns **5085.0** (proves full JSONB document parsed in Java).
- [ ] Approach 2 for user 1 returns **5500.0** (proves `->>` read + JSONB WHERE + Java calc without full entity).
- [ ] Approach 2 for user 1 with `whereValue=Sales` returns **404** (proves JSONB filter is applied in SQL).
- [ ] Approach 3 for user 1 returns **5085.0** (proves `#>>` nested read and DB-side JSONB math).
- [ ] User 3 approach 1 returns **4500.0** (proves numeric string `"4500"` in JSONB is handled).

## How JPA handles JSONB

**Save and load as object (Approach 1)**

```java
@JdbcTypeCode(SqlTypes.JSON)
@Column(name = "extra_data", columnDefinition = "jsonb")
private Map<String, Object> extraData;
```

Hibernate serializes/deserializes the full JSON document. Use this when ye need the whole extra payload in Java.

**Read one key with filter (Approach 2)**

```sql
SELECT extra_data ->> :field
FROM users
WHERE id = :userId
  AND extra_data ->> :whereField = :whereValue
```

`->>` extracts a top-level key as text. Use in WHERE to filter on JSONB without loading the full document.

**Compute in PostgreSQL (Approach 3)**

```sql
(extra_data ->> 'bonus')::numeric
(extra_data #>> '{metrics,score}')::numeric
```

`#>>` reads nested paths. Cast to `numeric` and let the DB do the math. JPA only receives the result.

## User CRUD

```bash
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"eve\",\"email\":\"eve@example.com\",\"firstName\":\"Eve\",\"lastName\":\"Davis\",\"active\":true,\"extraData\":{\"department\":\"Engineering\",\"bonus\":6000,\"metrics\":{\"score\":90}}}"

curl "http://localhost:8080/api/users/1"
```
