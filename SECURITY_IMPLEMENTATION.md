# User Controller Security Implementation Guide

## Overview
Your UserController routes are now protected with Spring Security, Role-Based Access Control (RBAC), and JWT token-based authentication.

## Security Architecture

### 1. **Authentication**
- **Method**: JWT (JSON Web Tokens)
- **Login Endpoint**: `POST /api/auth/login`
- **Token Header**: `Authorization: Bearer <token>`
- **Expiration**: 24 hours (configurable via `jwt.expiration` in application.yml)

### 2. **Authorization**
- **Role-Based Access Control (RBAC)** using Spring Security `@PreAuthorize` annotations
- **Custom Authorization Logic** via `@userSecurity.isOwnerOrAdmin()` for user update operations
- **Method-Level Security** enabled with `@EnableMethodSecurity`

### 3. **Roles Defined**
Your application supports the following roles:
- `ADMIN` - Full system access, can create, update, delete users
- `DISTRICT_ADMIN` - Can view users list
- `SCHOOL_ADMIN` - Can view users list
- `SALES` - Basic user (defined in schema, can extend with more permissions)
- `CHECKING` - Basic user (defined in schema, can extend with more permissions)

---

## Route Protection Details

### Protected Routes

#### 1. **Create User** (POST /api/users)
```
✅ PROTECTED
⚠️ Required Role: ADMIN
📝 Annotation: @PreAuthorize("hasRole('ADMIN')")
```

#### 2. **Get All Users** (GET /api/users)
```
✅ PROTECTED
⚠️ Required Roles: ADMIN, DISTRICT_ADMIN, SCHOOL_ADMIN
📝 Annotation: @PreAuthorize("hasAnyRole('ADMIN', 'DISTRICT_ADMIN', 'SCHOOL_ADMIN')")
```

#### 3. **Get User by ID** (GET /api/users/{id})
```
✅ PROTECTED
⚠️ Required: Authentication (any authenticated user)
📝 Annotation: @PreAuthorize("isAuthenticated()")
```

#### 4. **Update User** (PUT /api/users/{id})
```
✅ PROTECTED
⚠️ Rules: 
   - ADMIN can update any user
   - Regular users can only update their own profile
📝 Annotation: @PreAuthorize("@userSecurity.isOwnerOrAdmin(#id)")
```

#### 5. **Delete User** (DELETE /api/users/{id})
```
✅ PROTECTED
⚠️ Required Role: ADMIN
📝 Annotation: @PreAuthorize("hasRole('ADMIN')")
```

### Public Routes (No Authentication Required)
- `POST /api/auth/login` - User login

---

## How to Use

### Step 1: Login and Get JWT Token
```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin_user",
    "password": "password123"
  }'
```

**Response:**
```json
{
  "token": "eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJhZG1pbl91c2VyIiwicm9sZXMiOlsiUk9MRV9BRE1JTiJdLCJpYXQiOjE2OTkwMDAwMDAsImV4cCI6MTY5OTA4NjQwMH0.xxxxx",
  "username": "admin_user",
  "message": "Login successful"
}
```

### Step 2: Use Token in Requests
Include the token in the `Authorization` header:

```bash
curl -X GET http://localhost:8081/api/users \
  -H "Authorization: Bearer eyJhbGciOiJIUzUxMiJ9..."
```

---

## Security Components

### 1. **SecurityConfig** (`common/config/SecurityConfig.java`)
- Configures HTTP security rules
- Sets up JWT authentication filter
- Enables CORS for frontend communication
- Disables CSRF protection (stateless JWT authentication)
- Configures session management (stateless)

### 2. **JwtTokenProvider** (`common/security/JwtTokenProvider.java`)
- Generates JWT tokens with user roles
- Validates tokens
- Extracts username and roles from tokens
- Handles token expiration

### 3. **JwtAuthenticationFilter** (`common/security/JwtAuthenticationFilter.java`)
- Intercepts every request
- Extracts JWT token from `Authorization` header
- Validates token and sets authentication context
- Allows Spring Security to enforce authorization rules

### 4. **UserSecurity** (`common/security/UserSecurity.java`)
- Custom authorization logic for the `@PreAuthorize("@userSecurity.isOwnerOrAdmin(#id)")` expression
- Checks if the current user is an ADMIN or the owner of the resource being updated
- Returns true/false to allow or deny the operation

### 5. **AuthService** (`modules/user/service/AuthService.java`)
- Handles user login logic
- Validates username and password
- Generates JWT token with user roles
- Throws exception for invalid credentials

### 6. **AuthController** (`modules/user/controller/AuthController.java`)
- Provides login endpoint
- Calls AuthService to authenticate and return token

---

## Configuration

### JWT Settings (`application.yml`)
```yaml
jwt:
  secret: ${JWT_SECRET:your-secret-key-change-this-in-production-to-at-least-32-characters}
  expiration: 86400000  # 24 hours in milliseconds
```

**Important**: In production, set the `JWT_SECRET` environment variable to a strong, random 32+ character string:
```bash
export JWT_SECRET="your-production-secret-key-min-32-chars"
```

### CORS Settings
Currently configured for local development:
- `http://localhost:4200` (Angular)
- `http://localhost:3000` (React/other)

Update in `SecurityConfig.java` for production URLs.

---

## Security Best Practices Implemented

✅ **Password Encryption**: Passwords stored as BCrypt hashes (via `PasswordConfig`)  
✅ **JWT Stateless Authentication**: No session storage on server  
✅ **CORS Protection**: Only specified origins allowed  
✅ **CSRF Protection**: Disabled for stateless JWT API (appropriate for REST APIs)  
✅ **Role-Based Access Control**: Fine-grained permission control  
✅ **Custom Authorization Logic**: Owner-based access for user updates  
✅ **Token Expiration**: Tokens expire after configured duration  
✅ **Secure Headers**: CORS properly configured  

---

## Common Errors and Solutions

### ❌ 401 Unauthorized
**Cause**: Missing or invalid token
**Solution**: 
1. Login first to get a token
2. Include `Authorization: Bearer <token>` header
3. Ensure token is not expired

### ❌ 403 Forbidden
**Cause**: User doesn't have required role for the endpoint
**Solution**: 
1. Login as a user with appropriate role
2. ADMIN for create/delete operations
3. DISTRICT_ADMIN/SCHOOL_ADMIN for view operations

### ❌ Token Expired
**Cause**: Token has been valid for more than 24 hours
**Solution**: Login again to get a new token

---

## Testing Security

### Using Postman/Insomnia

1. **Login Request**:
   - Method: POST
   - URL: `http://localhost:8081/api/auth/login`
   - Body: `{"username": "admin_user", "password": "password123"}`

2. **Protected Request**:
   - Method: GET
   - URL: `http://localhost:8081/api/users`
   - Headers: `Authorization: Bearer <token_from_login>`

---

## Next Steps

1. **Environment Setup**: Set `JWT_SECRET` environment variable for production
2. **User Roles**: Assign appropriate roles to users in the database
3. **Frontend Integration**: Update Angular/React frontend to:
   - Send login request to `/api/auth/login`
   - Store JWT token (preferably in secure storage)
   - Include token in Authorization header for all protected requests
4. **Testing**: Test all endpoints with different user roles
5. **Production Deployment**: Update CORS origins and JWT settings for production environment

---

## Code Examples for Frontend Integration

### Angular Example
```typescript
// auth.interceptor.ts
export class AuthInterceptor implements HttpInterceptor {
  intercept(req: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    const token = localStorage.getItem('token');
    if (token) {
      req = req.clone({
        setHeaders: { Authorization: `Bearer ${token}` }
      });
    }
    return next.handle(req);
  }
}
```

### React Example
```javascript
// axios default header
axios.defaults.headers.common['Authorization'] = `Bearer ${localStorage.getItem('token')}`;
```

---

For questions or further security enhancements, refer to [Spring Security Documentation](https://spring.io/projects/spring-security).
