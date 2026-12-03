# Quick Reference: Protected Routes Summary

## Route Protection Matrix

| Endpoint | Method | Required Role(s) | Public | Notes |
|----------|--------|------------------|--------|-------|
| `/api/auth/login` | POST | None | ✅ | Anyone can login |
| `/api/users` | POST | ADMIN | ❌ | Create new user |
| `/api/users` | GET | ADMIN, DISTRICT_ADMIN, SCHOOL_ADMIN | ❌ | List all users |
| `/api/users/{id}` | GET | Any authenticated user | ❌ | View user details |
| `/api/users/{id}` | PUT | ADMIN or owner | ❌ | Update user (self or admin) |
| `/api/users/{id}` | DELETE | ADMIN | ❌ | Delete user |

## JWT Token Usage

### Get Token (Login)
```bash
POST /api/auth/login
Content-Type: application/json

{
  "username": "admin_user",
  "password": "password123"
}

Response:
{
  "token": "eyJhbGciOiJIUzUxMiJ9...",
  "username": "admin_user",
  "message": "Login successful"
}
```

### Use Token in Requests
```bash
GET /api/users
Authorization: Bearer eyJhbGciOiJIUzUxMiJ9...
```

## Role Permissions

| Role | Permissions |
|------|-------------|
| **ADMIN** | ✅ Create users, ✅ View all users, ✅ Update any user, ✅ Delete users |
| **DISTRICT_ADMIN** | ✅ View users list |
| **SCHOOL_ADMIN** | ✅ View users list |
| **SALES** | ✅ View own profile (when authenticated) |
| **CHECKING** | ✅ View own profile (when authenticated) |

## HTTP Status Codes

| Status | Meaning | Example |
|--------|---------|---------|
| 200 | OK | Successful request |
| 201 | Created | User successfully created |
| 204 | No Content | Delete successful |
| 400 | Bad Request | Invalid input |
| 401 | Unauthorized | Missing/invalid token |
| 403 | Forbidden | Insufficient permissions |
| 404 | Not Found | User not found |
| 409 | Conflict | Username/email already exists |

## Key Files

```
backend/
├── src/main/java/com/example/backend/
│   ├── common/
│   │   ├── config/
│   │   │   └── SecurityConfig.java          ← Main security configuration
│   │   ├── security/
│   │   │   ├── JwtTokenProvider.java        ← Token generation/validation
│   │   │   ├── JwtAuthenticationFilter.java ← Token extraction & validation
│   │   │   └── UserSecurity.java            ← Custom authorization logic
│   │   └── exception/
│   │       └── ErrorCode.java               ← Error codes (updated)
│   └── modules/user/
│       ├── controller/
│       │   ├── UserController.java          ← Protected routes
│       │   └── AuthController.java          ← Login endpoint
│       ├── service/
│       │   └── AuthService.java             ← Login logic
│       └── dto/
│           ├── AuthRequest.java
│           └── AuthResponse.java
└── src/main/resources/
    └── application.yml                      ← JWT config
```

## Environment Variables for Production

```bash
# Set strong JWT secret (minimum 32 characters)
export JWT_SECRET="your-production-secret-key-min-32-chars-change-me"

# Optional: Adjust token expiration (in milliseconds)
# Default: 86400000 (24 hours)
JWT_EXPIRATION=86400000
```

## Testing Endpoints with cURL

### 1. Login
```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin_user","password":"password123"}'
```

### 2. Create User (Admin only)
```bash
curl -X POST http://localhost:8081/api/users \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -d '{
    "username":"newuser",
    "email":"user@example.com",
    "password":"pass123",
    "roles":["SALES"]
  }'
```

### 3. Get All Users (Admin/District Admin/School Admin)
```bash
curl -X GET http://localhost:8081/api/users \
  -H "Authorization: Bearer YOUR_TOKEN"
```

### 4. Get User by ID
```bash
curl -X GET http://localhost:8081/api/users/550e8400-e29b-41d4-a716-446655440000 \
  -H "Authorization: Bearer YOUR_TOKEN"
```

### 5. Update User (Owner or Admin)
```bash
curl -X PUT http://localhost:8081/api/users/550e8400-e29b-41d4-a716-446655440000 \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -d '{"username":"updateduser","email":"new@example.com"}'
```

### 6. Delete User (Admin only)
```bash
curl -X DELETE http://localhost:8081/api/users/550e8400-e29b-41d4-a716-446655440000 \
  -H "Authorization: Bearer YOUR_TOKEN"
```

## Security Features Enabled

✅ Spring Security Framework  
✅ JWT Token Authentication  
✅ Role-Based Access Control (RBAC)  
✅ Password Encryption (BCrypt)  
✅ CORS Protection  
✅ Stateless Authentication  
✅ Custom Authorization Logic  
✅ Method-Level Security Annotations  

## Notes

- Tokens expire after 24 hours
- All routes except `/api/auth/login` require authentication
- Password must be encrypted using BCrypt when creating users
- Tokens should be stored securely on the client (not in localStorage if possible - use httpOnly cookies for web apps)
- Always use HTTPS in production
