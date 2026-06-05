# Postman Testing Guide

Import collection: [`postman/jsonbtest.postman_collection.json`](postman/jsonbtest.postman_collection.json)

**Postman:** Import → File → select the JSON above.

**Variables** (collection level):

| Variable | Value |
|----------|-------|
| `baseUrl` | `http://localhost:8080` |
| `userId` | `1` |

Start app first: `mvn spring-boot:run`

---

## User APIs

### 1. Create User

| Field | Value |
|-------|-------|
| Method | `POST` |
| URL | `http://localhost:8080/api/users` |
| Headers | `Content-Type: application/json` |
| Body | raw JSON (below) |

```json
{
  "username": "eve",
  "email": "eve@example.com",
  "firstName": "Eve",
  "lastName": "Davis",
  "active": true,
  "extraData": {
    "department": "Engineering",
    "bonus": 6000,
    "metrics": {
      "score": 90
    }
  }
}
```

---

### 2. Get User By Id

| Field | Value |
|-------|-------|
| Method | `GET` |
| URL | `http://localhost:8080/api/users/1` |
| Body | none |

---

### 3. List All Users

| Field | Value |
|-------|-------|
| Method | `GET` |
| URL | `http://localhost:8080/api/users` |
| Body | none |

---

### 4. List Active Users

| Field | Value |
|-------|-------|
| Method | `GET` |
| URL | `http://localhost:8080/api/users` |
| Params | `active` = `true` |
| Body | none |

---

### 5. Update User

| Field | Value |
|-------|-------|
| Method | `PUT` |
| URL | `http://localhost:8080/api/users/1` |
| Headers | `Content-Type: application/json` |
| Body | raw JSON (below) |

```json
{
  "username": "alice",
  "email": "alice@example.com",
  "firstName": "Alice",
  "lastName": "Johnson",
  "active": true,
  "extraData": {
    "bonus": 5500
  }
}
```

`extraData` is merged; other keys like `department` stay unchanged.

---

### 6. Delete User

| Field | Value |
|-------|-------|
| Method | `DELETE` |
| URL | `http://localhost:8080/api/users/1` |
| Body | none |
| Response | `204 No Content` |

---

## Calculation APIs

### 7. Approach 1 - Via Entity

| Field | Value |
|-------|-------|
| Method | `GET` |
| URL | `http://localhost:8080/api/calculations/users/1/via-entity` |
| Body | none |

Expected response:

```json
{
  "userId": 1,
  "approach": "ENTITY",
  "description": "JPA loads full User entity; extraData JSONB is mapped to Map<String,Object>; sum all numbers in Java",
  "result": 5085.0
}
```

---

### 8. Approach 2 - Via Field Projection

| Field | Value |
|-------|-------|
| Method | `GET` |
| URL | `http://localhost:8080/api/calculations/users/1/via-field-projection` |
| Params | see table below |
| Body | none |

| Param | Value | Description |
|-------|-------|-------------|
| `field` | `bonus` | JSONB key to read |
| `whereField` | `department` | JSONB key for WHERE |
| `whereValue` | `Engineering` | Value to match |

Full URL:

`http://localhost:8080/api/calculations/users/1/via-field-projection?field=bonus&whereField=department&whereValue=Engineering`

Expected response:

```json
{
  "userId": 1,
  "approach": "FIELD_PROJECTION",
  "description": "JPA native query selects extra_data->>'bonus' with WHERE extra_data->>'department' = 'Engineering'; Java applies 10% uplift",
  "result": 5500.0
}
```

---

### 9. Approach 3 - Via DB Function

| Field | Value |
|-------|-------|
| Method | `GET` |
| URL | `http://localhost:8080/api/calculations/users/1/via-db-function` |
| Body | none |

Expected response:

```json
{
  "userId": 1,
  "approach": "DB_FUNCTION",
  "description": "JPA native query uses PostgreSQL JSONB operators (->>, #>>) and ::numeric cast; DB computes bonus + commission + metrics.score",
  "result": 5085.0
}
```
