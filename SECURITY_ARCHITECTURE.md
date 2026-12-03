# Security Architecture Flow

## 1. Authentication Flow (Login)

```
┌─────────────────────────────────────────────────────────────────────┐
│                        CLIENT APPLICATION                           │
│                   (Angular / React / Frontend)                       │
└──────────────────────────────┬──────────────────────────────────────┘
                               │
                               │ POST /api/auth/login
                               │ { "username": "admin", "password": "..." }
                               ▼
┌──────────────────────────────────────────────────────────────────────┐
│                       SPRING BOOT BACKEND                            │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │                    AuthController                             │  │
│  │  POST /api/auth/login → AuthService.login()                   │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
│                              │                                       │
│                              ▼                                       │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │                      AuthService                              │  │
│  │  1. Load user from UserRepository                             │  │
│  │  2. Validate password with BCrypt                             │  │
│  │  3. Extract roles from user                                   │  │
│  │  4. Call JwtTokenProvider.generateToken()                     │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
│                              │                                       │
│                              ▼                                       │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │                   JwtTokenProvider                            │  │
│  │  Generate JWT: { sub: "admin", roles: ["ROLE_ADMIN"], ... }  │  │
│  │  Sign with HS512 using JWT_SECRET                            │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
│                              │                                       │
│                              ▼                                       │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │                    AuthController                             │  │
│  │  Return: { token: "eyJhbG...", username: "admin", ... }       │  │
│  └────────────────────────────────────────────────────────────────┘  │
└──────────────────────────────┬──────────────────────────────────────┘
                               │
                               │ ✅ Response with JWT Token
                               ▼
┌──────────────────────────────────────────────────────────────────────┐
│                        CLIENT APPLICATION                            │
│  Store token in localStorage / SessionStorage / Cookie               │
└──────────────────────────────────────────────────────────────────────┘
```

## 2. Protected Route Access (Using Token)

```
┌──────────────────────────────────────────────────────────────────────┐
│                        CLIENT APPLICATION                            │
│  GET /api/users                                                      │
│  Authorization: Bearer eyJhbGciOiJIUzUxMiJ9...                        │
└──────────────────────────────┬───────────────────────────────────────┘
                               │
                               ▼
┌──────────────────────────────────────────────────────────────────────┐
│                    SPRING SECURITY FILTER CHAIN                      │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │          JwtAuthenticationFilter (Custom)                     │  │
│  │  1. Extract token from Authorization header                   │  │
│  │  2. Call JwtTokenProvider.validateToken()                     │  │
│  │  3. If valid: Extract username & roles                        │  │
│  │  4. Set authentication in SecurityContext                     │  │
│  │  5. Continue filter chain                                     │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
│                              │                                       │
│                              ▼                                       │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │       Authorization Manager (@PreAuthorize)                   │  │
│  │  Check if user has required role for endpoint:                │  │
│  │  - GET /api/users → hasAnyRole('ADMIN', 'DISTRICT_ADMIN', ...) │  │
│  │  - PUT /api/users/{id} → @userSecurity.isOwnerOrAdmin(#id)    │  │
│  │  - DELETE /api/users/{id} → hasRole('ADMIN')                  │  │
│  │                                                               │  │
│  │  UserSecurity.isOwnerOrAdmin():                               │  │
│  │    - If ADMIN → Allow                                         │  │
│  │    - If owner of resource → Allow                             │  │
│  │    - Otherwise → Deny (403 Forbidden)                         │  │
│  └───────────────────────────┬────────────────────────────────────┘  │
│                              │                                       │
│                 ┌────────────┴──────────────┐                       │
│                 │                           │                       │
│        ✅ AUTHORIZED                  ❌ UNAUTHORIZED               │
│                 │                           │                       │
│                 ▼                           ▼                       │
│  ┌────────────────────────────┐  ┌──────────────────────────────┐   │
│  │                            │  │                              │   │
│  │   UserController           │  │   Return 403 Forbidden       │   │
│  │  Process the request       │  │                              │   │
│  │  Return 200 OK with data   │  │                              │   │
│  └────────────────────────────┘  └──────────────────────────────┘   │
└──────────────────────────────────────────────────────────────────────┘
                   │                              │
                   ▼                              ▼
            ✅ Success Response           ❌ Error Response
```

## 3. Role-Based Access Control (RBAC) Decision Tree

```
                        Request to Endpoint
                               │
                               ▼
                    Does endpoint require auth?
                       │              │
                      NO            YES
                       │              │
                       ▼              ▼
                   Allow        Is token valid?
                                  │        │
                                 NO      YES
                                  │        │
                                  ▼        ▼
                              401 Err  Has required role?
                                        │          │
                                       NO        YES
                                        │          │
                                        ▼          ▼
                                    403 Err    Allow
                                              Continue


                        ENDPOINT PROTECTION RULES
                        
POST /api/users (Create)
├─ Required: ADMIN
└─ Anyone else: 403 Forbidden

GET /api/users (List)
├─ Required: ADMIN or DISTRICT_ADMIN or SCHOOL_ADMIN
└─ Others: 403 Forbidden

GET /api/users/{id} (View)
├─ Required: Any authenticated user
└─ Not authenticated: 401 Unauthorized

PUT /api/users/{id} (Update)
├─ ADMIN: Always allowed
├─ Owner (same user ID): Allowed
└─ Others: 403 Forbidden

DELETE /api/users/{id} (Delete)
├─ Required: ADMIN
└─ Anyone else: 403 Forbidden
```

## 4. JWT Token Structure

```
JWT Token Format:
─────────────────

Header.Payload.Signature

┌─────────────────────────────────────────────────────────────────┐
│                           HEADER                                │
│  {                                                              │
│    "alg": "HS512",                                              │
│    "typ": "JWT"                                                 │
│  }                                                              │
└─────────────────────────────────────────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────────────┐
│                           PAYLOAD                               │
│  {                                                              │
│    "sub": "admin_user",                                         │
│    "roles": ["ROLE_ADMIN"],                                     │
│    "iat": 1699000000,        (Issued At)                        │
│    "exp": 1699086400         (Expiration - 24hrs later)         │
│  }                                                              │
└─────────────────────────────────────────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────────────┐
│                        SIGNATURE (HS512)                        │
│  HMACSHA512(                                                    │
│    base64UrlEncode(header) + "." +                              │
│    base64UrlEncode(payload),                                    │
│    secret                                                       │
│  )                                                              │
└─────────────────────────────────────────────────────────────────┘

Actual Token Example:
────────────────────
eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJhZG1pbl91c2VyIiwicm9sZXMiOlsiUk9MRV9BRE1JTiJdLCJpYXQiOjE2OTkwMDAwMDAsImV4cCI6MTY5OTA4NjQwMH0.kZ1234567890...
```

## 5. Security Layer Architecture

```
                        CLIENT REQUEST
                             │
                             ▼
        ┌────────────────────────────────────────┐
        │      CORS Filter (CorsConfigurationSource)
        │  - Check Origin header                  │
        │  - Allow/Deny based on whitelist        │
        └───────────────┬────────────────────────┘
                        │
                        ▼
        ┌────────────────────────────────────────┐
        │  CSRF Filter (Disabled for JWT)        │
        │  - Only for session-based auth         │
        └───────────────┬────────────────────────┘
                        │
                        ▼
        ┌────────────────────────────────────────┐
        │   JWT Authentication Filter             │
        │  - Extract token from header           │
        │  - Validate signature & expiration      │
        │  - Set authentication context          │
        └───────────────┬────────────────────────┘
                        │
                        ▼
        ┌────────────────────────────────────────┐
        │     Authorization Manager               │
        │  - Check @PreAuthorize annotations     │
        │  - Verify user roles & permissions     │
        │  - Custom authorization logic          │
        └───────────────┬────────────────────────┘
                        │
                        ▼
        ┌────────────────────────────────────────┐
        │      Route Handler (Controller)         │
        │  - Process request                     │
        │  - Business logic                      │
        │  - Return response                     │
        └───────────────┬────────────────────────┘
                        │
                        ▼
                   SERVER RESPONSE
```

## 6. Configuration Hierarchy

```
application.yml (Runtime Configuration)
└── jwt:
    ├── secret: ${JWT_SECRET}        (Environment variable)
    └── expiration: 86400000         (24 hours in milliseconds)
            │
            ▼
    @Configuration
    public class SecurityConfig
    └── @Bean SecurityFilterChain
        ├── CORS Configuration
        ├── Session Management (STATELESS)
        ├── CSRF (Disabled)
        ├── Authorization Rules
        └── JWT Filter Chain
            │
            ├── JwtAuthenticationFilter
            │   └── JwtTokenProvider
            │
            └── Authorization Manager
                └── UserSecurity (Custom Logic)


Database (User Credentials & Roles)
└── users table
    ├── id (UUID)
    ├── username
    ├── email
    ├── password (BCrypt hashed)
    └── roles (Enum: ADMIN, DISTRICT_ADMIN, SCHOOL_ADMIN, SALES, CHECKING)
```

## 7. Complete Request/Response Cycle

```
1. CLIENT SENDS LOGIN REQUEST
   ┌─────────────────────────────────┐
   │ POST /api/auth/login            │
   │ Content-Type: application/json  │
   │                                 │
   │ {                               │
   │   "username": "admin_user",     │
   │   "password": "password123"     │
   │ }                               │
   └────────────┬────────────────────┘
                │
                ▼

2. SERVER PROCESSES LOGIN
   ✓ AuthController receives request
   ✓ AuthService validates credentials
   ✓ JwtTokenProvider generates token
   
                │
                ▼

3. SERVER RETURNS TOKEN
   ┌─────────────────────────────────────┐
   │ HTTP 200 OK                         │
   │ Content-Type: application/json      │
   │                                     │
   │ {                                   │
   │   "token": "eyJhbGc...",           │
   │   "username": "admin_user",         │
   │   "message": "Login successful"     │
   │ }                                   │
   └────────────┬────────────────────────┘
                │
                ▼

4. CLIENT STORES TOKEN & SENDS PROTECTED REQUEST
   ┌──────────────────────────────────────────────┐
   │ GET /api/users                               │
   │ Authorization: Bearer eyJhbGc...            │
   └────────────┬─────────────────────────────────┘
                │
                ▼

5. SERVER FILTERS REQUEST
   ┌─────────────────────────────────────┐
   │ JwtAuthenticationFilter             │
   │ ✓ Extract token                     │
   │ ✓ Validate signature                │
   │ ✓ Check expiration                  │
   │ ✓ Extract username & roles          │
   │ ✓ Set in SecurityContext            │
   └────────────┬────────────────────────┘
                │
                ▼

6. SERVER CHECKS AUTHORIZATION
   ┌──────────────────────────────────────────────┐
   │ @PreAuthorize                               │
   │ ✓ Check: hasAnyRole('ADMIN', 'DISTRICT_...  │
   │ ✓ User has ROLE_ADMIN → Continue            │
   └────────────┬─────────────────────────────────┘
                │
                ▼

7. SERVER PROCESSES BUSINESS LOGIC
   ┌──────────────────────────────────────────────┐
   │ UserController.getAllUsers()                │
   │ ✓ Query database for all users              │
   │ ✓ Build response                            │
   └────────────┬─────────────────────────────────┘
                │
                ▼

8. SERVER RETURNS RESPONSE
   ┌──────────────────────────────────────────────┐
   │ HTTP 200 OK                                 │
   │                                              │
   │ [                                            │
   │   {                                          │
   │     "id": "550e8400-e29b-41d4-a716-...",   │
   │     "username": "admin_user",                │
   │     "email": "admin@example.com",            │
   │     "roles": ["ADMIN"]                       │
   │   },                                         │
   │   ...                                        │
   │ ]                                            │
   └──────────────────────────────────────────────┘
```
