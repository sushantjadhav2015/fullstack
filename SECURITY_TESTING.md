# Security Testing Guide

## Prerequisites

1. Backend is running: `mvn spring-boot:run`
2. Database is set up and has test users
3. Test tool: cURL, Postman, Insomnia, or similar

---

## Test Scenario 1: Successful Login

### Request
```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin_user",
    "password": "password123"
  }'
```

### Expected Response (200 OK)
```json
{
  "token": "eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJhZG1pbl91c2VyIiwicm9sZXMiOlsiUk9MRV9BRE1JTiJdLCJpYXQiOjE2OTkwMDAwMDAsImV4cCI6MTY5OTA4NjQwMH0.xxxxx",
  "username": "admin_user",
  "message": "Login successful"
}
```

### What to verify
- ✅ Status code is 200
- ✅ Token is returned
- ✅ Token starts with "eyJ"
- ✅ Username matches the login username

---

## Test Scenario 2: Failed Login (Wrong Password)

### Request
```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin_user",
    "password": "wrongpassword"
  }'
```

### Expected Response (401 Unauthorized)
```json
{
  "errorCode": "INVALID_CREDENTIALS",
  "message": "Invalid credentials"
}
```

### What to verify
- ✅ Status code is 401
- ✅ Error message indicates invalid credentials
- ✅ No token is returned

---

## Test Scenario 3: Access Protected Route WITHOUT Token

### Request
```bash
curl -X GET http://localhost:8081/api/users
```

### Expected Response (401 Unauthorized)
```
Unauthorized
```

### What to verify
- ✅ Status code is 401
- ✅ No data is returned
- ✅ Request is rejected

---

## Test Scenario 4: Access Protected Route WITH Valid Token (Admin)

### Step 1: Get Token
```bash
TOKEN=$(curl -s -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin_user","password":"password123"}' \
  | grep -o '"token":"[^"]*' | cut -d'"' -f4)

echo $TOKEN
```

### Step 2: Use Token
```bash
curl -X GET http://localhost:8081/api/users \
  -H "Authorization: Bearer $TOKEN"
```

### Expected Response (200 OK)
```json
[
  {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "username": "admin_user",
    "email": "admin@example.com",
    "roles": ["ADMIN"]
  },
  {
    "id": "550e8400-e29b-41d4-a716-446655440001",
    "username": "district_admin",
    "email": "district@example.com",
    "roles": ["DISTRICT_ADMIN"]
  }
]
```

### What to verify
- ✅ Status code is 200
- ✅ User list is returned
- ✅ All user data is present

---

## Test Scenario 5: Access Protected Route WITH Valid Token (Insufficient Role)

### Setup
Login with a user that has SALES role (not ADMIN, DISTRICT_ADMIN, or SCHOOL_ADMIN)

### Request
```bash
TOKEN=$(curl -s -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"sales_user","password":"password123"}' \
  | grep -o '"token":"[^"]*' | cut -d'"' -f4)

curl -X GET http://localhost:8081/api/users \
  -H "Authorization: Bearer $TOKEN"
```

### Expected Response (403 Forbidden)
```
Forbidden
```

### What to verify
- ✅ Status code is 403
- ✅ User list is NOT returned
- ✅ Access is denied due to insufficient permissions

---

## Test Scenario 6: Create User (Admin Required)

### Request (With Admin Token)
```bash
TOKEN=$(curl -s -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin_user","password":"password123"}' \
  | grep -o '"token":"[^"]*' | cut -d'"' -f4)

curl -X POST http://localhost:8081/api/users \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "username": "newuser",
    "email": "newuser@example.com",
    "password": "securepass123",
    "roles": ["SALES"]
  }'
```

### Expected Response (201 Created)
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440002",
  "username": "newuser",
  "email": "newuser@example.com",
  "roles": ["SALES"]
}
```

### What to verify
- ✅ Status code is 201
- ✅ User is created with correct data
- ✅ User ID is generated

### Request (With Non-Admin Token)
```bash
TOKEN=$(curl -s -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"sales_user","password":"password123"}' \
  | grep -o '"token":"[^"]*' | cut -d'"' -f4)

curl -X POST http://localhost:8081/api/users \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"username":"anotheruser","email":"another@example.com","password":"pass","roles":["SALES"]}'
```

### Expected Response (403 Forbidden)
```
Forbidden
```

### What to verify
- ✅ Status code is 403
- ✅ User is NOT created
- ✅ Non-admin users cannot create users

---

## Test Scenario 7: Get User by ID (Any Authenticated User)

### Request
```bash
TOKEN=$(curl -s -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"sales_user","password":"password123"}' \
  | grep -o '"token":"[^"]*' | cut -d'"' -f4)

curl -X GET http://localhost:8081/api/users/550e8400-e29b-41d4-a716-446655440000 \
  -H "Authorization: Bearer $TOKEN"
```

### Expected Response (200 OK)
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "username": "admin_user",
  "email": "admin@example.com",
  "roles": ["ADMIN"]
}
```

### What to verify
- ✅ Status code is 200
- ✅ Even non-admin users can view individual users
- ✅ User data is returned correctly

---

## Test Scenario 8: Update User (Owner or Admin)

### Case A: Admin Updating Another User
```bash
TOKEN=$(curl -s -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin_user","password":"password123"}' \
  | grep -o '"token":"[^"]*' | cut -d'"' -f4)

curl -X PUT http://localhost:8081/api/users/550e8400-e29b-41d4-a716-446655440001 \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"username":"district_admin_updated","email":"district_new@example.com"}'
```

### Expected Response (200 OK)
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440001",
  "username": "district_admin_updated",
  "email": "district_new@example.com",
  "roles": ["DISTRICT_ADMIN"]
}
```

### What to verify
- ✅ Status code is 200
- ✅ Admin can update any user
- ✅ User data is updated correctly

### Case B: User Updating Own Profile
```bash
TOKEN=$(curl -s -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"sales_user","password":"password123"}' \
  | grep -o '"token":"[^"]*' | cut -d'"' -f4)

USER_ID="550e8400-e29b-41d4-a716-446655440003"  # Assume this is sales_user's ID

curl -X PUT http://localhost:8081/api/users/$USER_ID \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"username":"sales_user_new","email":"salesnew@example.com"}'
```

### Expected Response (200 OK)
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440003",
  "username": "sales_user_new",
  "email": "salesnew@example.com",
  "roles": ["SALES"]
}
```

### What to verify
- ✅ Status code is 200
- ✅ Users can update their own profile
- ✅ User data is updated correctly

### Case C: User Trying to Update Another User
```bash
TOKEN=$(curl -s -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"sales_user","password":"password123"}' \
  | grep -o '"token":"[^"]*' | cut -d'"' -f4)

curl -X PUT http://localhost:8081/api/users/550e8400-e29b-41d4-a716-446655440001 \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"username":"hacked","email":"hacked@example.com"}'
```

### Expected Response (403 Forbidden)
```
Forbidden
```

### What to verify
- ✅ Status code is 403
- ✅ Users cannot update other users' profiles
- ✅ Access is denied

---

## Test Scenario 9: Delete User (Admin Only)

### Request (With Admin Token)
```bash
TOKEN=$(curl -s -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin_user","password":"password123"}' \
  | grep -o '"token":"[^"]*' | cut -d'"' -f4)

curl -X DELETE http://localhost:8081/api/users/550e8400-e29b-41d4-a716-446655440002 \
  -H "Authorization: Bearer $TOKEN"
```

### Expected Response (204 No Content)
```
(empty response)
```

### What to verify
- ✅ Status code is 204
- ✅ No content in response
- ✅ User is deleted from database

### Request (With Non-Admin Token)
```bash
TOKEN=$(curl -s -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"sales_user","password":"password123"}' \
  | grep -o '"token":"[^"]*' | cut -d'"' -f4)

curl -X DELETE http://localhost:8081/api/users/550e8400-e29b-41d4-a716-446655440002 \
  -H "Authorization: Bearer $TOKEN"
```

### Expected Response (403 Forbidden)
```
Forbidden
```

### What to verify
- ✅ Status code is 403
- ✅ User is NOT deleted
- ✅ Non-admin users cannot delete users

---

## Test Scenario 10: Expired Token

### Setup
Wait for token expiration (default: 24 hours) or modify `jwt.expiration` in application.yml to a short value for testing

### Request
```bash
curl -X GET http://localhost:8081/api/users \
  -H "Authorization: Bearer <expired_token>"
```

### Expected Response (401 Unauthorized)
```
Unauthorized
```

### What to verify
- ✅ Status code is 401
- ✅ Expired tokens are rejected
- ✅ User must login again to get a new token

---

## Test Scenario 11: Malformed Token

### Request
```bash
curl -X GET http://localhost:8081/api/users \
  -H "Authorization: Bearer not.a.valid.token"
```

### Expected Response (401 Unauthorized)
```
Unauthorized
```

### What to verify
- ✅ Status code is 401
- ✅ Malformed tokens are rejected
- ✅ System is robust against token tampering

---

## Test Scenario 12: Missing Authorization Header

### Request
```bash
curl -X GET http://localhost:8081/api/users
```

### Expected Response (401 Unauthorized)
```
Unauthorized
```

### What to verify
- ✅ Status code is 401
- ✅ Missing token is treated as unauthorized
- ✅ All protected routes require token

---

## Test Scenario 13: Token in Different Header Format

### Request (Wrong format)
```bash
curl -X GET http://localhost:8081/api/users \
  -H "Authorization: $TOKEN"  # Missing "Bearer " prefix
```

### Expected Response (401 Unauthorized)
```
Unauthorized
```

### What to verify
- ✅ Status code is 401
- ✅ Token must have "Bearer " prefix
- ✅ Format validation is strict

---

## Automated Testing Script

Save this as `test-security.sh`:

```bash
#!/bin/bash

BASE_URL="http://localhost:8081"
ADMIN_USER="admin_user"
ADMIN_PASS="password123"
SALES_USER="sales_user"
SALES_PASS="password123"

echo "=== Security Testing Script ==="
echo ""

# Get admin token
echo "1. Getting admin token..."
ADMIN_TOKEN=$(curl -s -X POST $BASE_URL/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"$ADMIN_USER\",\"password\":\"$ADMIN_PASS\"}" \
  | grep -o '"token":"[^"]*' | cut -d'"' -f4)
echo "✓ Admin token: ${ADMIN_TOKEN:0:20}..."
echo ""

# Get sales token
echo "2. Getting sales token..."
SALES_TOKEN=$(curl -s -X POST $BASE_URL/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"$SALES_USER\",\"password\":\"$SALES_PASS\"}" \
  | grep -o '"token":"[^"]*' | cut -d'"' -f4)
echo "✓ Sales token: ${SALES_TOKEN:0:20}..."
echo ""

# Test: Admin can list users
echo "3. Testing: Admin can list users"
STATUS=$(curl -s -o /dev/null -w "%{http_code}" -X GET $BASE_URL/api/users \
  -H "Authorization: Bearer $ADMIN_TOKEN")
if [ "$STATUS" = "200" ]; then
  echo "✓ PASS: Admin can list users (HTTP 200)"
else
  echo "✗ FAIL: Expected 200, got $STATUS"
fi
echo ""

# Test: Sales user cannot list users
echo "4. Testing: Sales user cannot list users"
STATUS=$(curl -s -o /dev/null -w "%{http_code}" -X GET $BASE_URL/api/users \
  -H "Authorization: Bearer $SALES_TOKEN")
if [ "$STATUS" = "403" ]; then
  echo "✓ PASS: Sales user forbidden (HTTP 403)"
else
  echo "✗ FAIL: Expected 403, got $STATUS"
fi
echo ""

# Test: Unauthenticated request fails
echo "5. Testing: Unauthenticated request fails"
STATUS=$(curl -s -o /dev/null -w "%{http_code}" -X GET $BASE_URL/api/users)
if [ "$STATUS" = "401" ]; then
  echo "✓ PASS: Unauthenticated request fails (HTTP 401)"
else
  echo "✗ FAIL: Expected 401, got $STATUS"
fi
echo ""

echo "=== Testing Complete ==="
```

Run it:
```bash
chmod +x test-security.sh
./test-security.sh
```

---

## Postman Collection

Import this into Postman:

```json
{
  "info": {
    "name": "Security Testing",
    "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"
  },
  "item": [
    {
      "name": "Login - Admin",
      "request": {
        "method": "POST",
        "url": "{{base_url}}/api/auth/login",
        "header": [{"key": "Content-Type", "value": "application/json"}],
        "body": {"raw": "{\"username\":\"admin_user\",\"password\":\"password123\"}"}
      }
    },
    {
      "name": "Get All Users",
      "request": {
        "method": "GET",
        "url": "{{base_url}}/api/users",
        "header": [{"key": "Authorization", "value": "Bearer {{token}}"}]
      }
    },
    {
      "name": "Create User",
      "request": {
        "method": "POST",
        "url": "{{base_url}}/api/users",
        "header": [
          {"key": "Content-Type", "value": "application/json"},
          {"key": "Authorization", "value": "Bearer {{token}}"}
        ],
        "body": {"raw": "{\"username\":\"testuser\",\"email\":\"test@example.com\",\"password\":\"pass123\",\"roles\":[\"SALES\"]}"}
      }
    }
  ]
}
```

---

## Summary

All test scenarios should follow this pattern:
1. **Login** → Get token
2. **Request** → Send protected request with token
3. **Verify** → Check status code and response
4. **Document** → Record if test passed/failed

If any test fails, check:
- Token is valid and not expired
- User has required role
- Endpoint exists and is spelled correctly
- Database has test users with correct roles
- Backend is running on correct port
