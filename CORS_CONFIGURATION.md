# CORS Configuration Guide - Complete Reference

## 🌐 What is CORS?

**CORS** = **Cross-Origin Resource Sharing**

A security mechanism that allows web browsers to make requests to servers on different origins (different domain, port, or protocol).

### Why CORS?

Your architecture has:
- **Frontend**: Running on `http://localhost:4200` or `http://localhost:3000`
- **Backend**: Running on `http://localhost:8080`

Without CORS configuration, browsers **block** these cross-origin requests as a security measure. With CORS, you explicitly **allow** specific origins to access your API.

---

## ✅ Your Current CORS Configuration

**Location**: `backend/src/main/java/com/example/backend/common/config/SecurityConfig.java`

### Configuration Code

```java
@Bean
public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();
    
    // 1. Allowed Origins (frontends that can call backend)
    configuration.setAllowedOrigins(Arrays.asList(
        "http://localhost:4200",    // Angular
        "http://localhost:3000"     // React
    ));
    
    // 2. Allowed HTTP Methods
    configuration.setAllowedMethods(Arrays.asList(
        "GET", "POST", "PUT", "DELETE", "OPTIONS"
    ));
    
    // 3. Allowed Headers (all headers permitted)
    configuration.setAllowedHeaders(Arrays.asList("*"));
    
    // 4. Allow Credentials (cookies, JWT tokens, etc.)
    configuration.setAllowCredentials(true);
    
    // 5. Cache preflight requests for 1 hour
    configuration.setMaxAge(3600L);

    UrlBasedCorsConfigurationSource source = 
        new UrlBasedCorsConfigurationSource();
    
    // 6. Apply to all endpoints
    source.registerCorsConfiguration("/**", configuration);
    
    return source;
}
```

### In SecurityConfig Bean

```java
@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http) 
    throws Exception 
{
    http
        .csrf(csrf -> csrf.disable())
        .cors(cors -> cors.configurationSource(corsConfigurationSource()))  // ← CORS enabled
        // ... rest of config
}
```

---

## 🔧 Configuration Options Explained

### 1. setAllowedOrigins()

**What**: Specifies which origins can call your API

**Examples**:

```java
// Single origin
configuration.setAllowedOrigins(Arrays.asList(
    "http://localhost:4200"
));

// Multiple origins
configuration.setAllowedOrigins(Arrays.asList(
    "http://localhost:4200",
    "http://localhost:3000",
    "https://example.com",
    "https://www.example.com"
));

// Allow all (⚠️ NOT RECOMMENDED for production)
configuration.setAllowedOriginPatterns(Arrays.asList("*"));
```

**For Production**:
```java
configuration.setAllowedOrigins(Arrays.asList(
    "https://example.com",
    "https://www.example.com",
    "https://app.example.com"
));
```

---

### 2. setAllowedMethods()

**What**: HTTP methods that are allowed

**Examples**:

```java
// All methods
configuration.setAllowedMethods(Arrays.asList(
    "GET", "POST", "PUT", "DELETE", "PATCH", "HEAD", "OPTIONS"
));

// Specific methods only
configuration.setAllowedMethods(Arrays.asList(
    "GET", "POST"
));
```

**Current Setting**: `GET, POST, PUT, DELETE, OPTIONS` ✅

---

### 3. setAllowedHeaders()

**What**: Request headers that are allowed

**Examples**:

```java
// Allow all headers (permissive)
configuration.setAllowedHeaders(Arrays.asList("*"));

// Specific headers only (restrictive)
configuration.setAllowedHeaders(Arrays.asList(
    "Content-Type",
    "Authorization",
    "Accept",
    "X-Requested-With"
));
```

**Current Setting**: All headers allowed (`*`) ✅

**Why**: Needed for:
- `Content-Type`: JSON data format
- `Authorization`: JWT Bearer token
- `Accept`: Response format preference

---

### 4. setAllowCredentials()

**What**: Allow sending credentials (JWT tokens, cookies)

**Examples**:

```java
// Allow credentials
configuration.setAllowCredentials(true);  // ✅ For JWT auth

// Disallow credentials
configuration.setAllowCredentials(false);
```

**Current Setting**: `true` ✅

**⚠️ Important Rules**:
When `setAllowCredentials(true)`:
1. **Cannot** use `"*"` in `setAllowedOrigins()`
2. **Must** explicitly list each origin
3. **Cannot** use `"*"` in `setAllowedHeaders()` (must be explicit, or leave empty)

✅ Your config follows these rules correctly!

---

### 5. setMaxAge()

**What**: How long (in seconds) the browser caches preflight responses

**Examples**:

```java
// Cache for 1 hour (reduces preflight requests)
configuration.setMaxAge(3600L);

// Cache for 24 hours
configuration.setMaxAge(86400L);

// No caching
configuration.setMaxAge(0L);
```

**Current Setting**: 3600 seconds (1 hour) ✅

**Benefit**: Reduces overhead by not sending OPTIONS preflight request every time.

---

### 6. registerCorsConfiguration()

**What**: Which URL patterns CORS applies to

**Examples**:

```java
// Apply to ALL endpoints
source.registerCorsConfiguration("/**", configuration);

// Apply to API endpoints only
source.registerCorsConfiguration("/api/**", configuration);

// Multiple patterns
source.registerCorsConfiguration("/api/auth/**", configuration);
source.registerCorsConfiguration("/api/users/**", configuration);
```

**Current Setting**: `/**` (all endpoints) ✅

---

## 📊 How CORS Works (Complete Flow)

### Step 1: Browser Sends Preflight Request

```http
OPTIONS /api/users HTTP/1.1
Host: localhost:8080
Origin: http://localhost:4200
Access-Control-Request-Method: POST
Access-Control-Request-Headers: Content-Type, Authorization
```

### Step 2: Server Checks Configuration

Your server checks:
- ✅ Is `http://localhost:4200` in `allowedOrigins`? **YES**
- ✅ Is `POST` in `allowedMethods`? **YES**
- ✅ Are `Content-Type, Authorization` in `allowedHeaders`? **YES** (all allowed)
- ✅ Is `setAllowCredentials(true)`? **YES**

### Step 3: Server Responds with CORS Headers

```http
HTTP/1.1 200 OK
Access-Control-Allow-Origin: http://localhost:4200
Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS
Access-Control-Allow-Headers: Content-Type, Authorization, Accept, X-Requested-With
Access-Control-Allow-Credentials: true
Access-Control-Max-Age: 3600
```

### Step 4: Browser Sends Actual Request

```http
POST /api/users HTTP/1.1
Host: localhost:8080
Origin: http://localhost:4200
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
Content-Type: application/json

{
  "username": "john_doe",
  "email": "john@example.com",
  "password": "SecurePassword123"
}
```

### Step 5: Server Processes & Responds

```http
HTTP/1.1 201 Created
Content-Type: application/json

{
  "id": 1,
  "username": "john_doe",
  "email": "john@example.com",
  "createdAt": "2024-12-03T20:17:40Z"
}
```

### Step 6: Browser Delivers Response to Frontend

Frontend code receives the data successfully! ✅

---

## 🔄 Using Environment Variables (Recommended for Production)

Instead of hardcoding origins in `SecurityConfig`, use configuration files:

### 1. Update application.yml

**Development** (`application.yml`):
```yaml
app:
  cors:
    allowed-origins: http://localhost:4200,http://localhost:3000
```

**Production** (`application-prod.yml`):
```yaml
app:
  cors:
    allowed-origins: https://example.com,https://www.example.com,https://app.example.com
```

### 2. Update SecurityConfig

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${app.cors.allowed-origins}")
    private String allowedOriginsString;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        
        // Split comma-separated origins
        List<String> allowedOrigins = Arrays.asList(
            allowedOriginsString.split(",")
        );
        configuration.setAllowedOrigins(allowedOrigins);
        
        configuration.setAllowedMethods(Arrays.asList(
            "GET", "POST", "PUT", "DELETE", "OPTIONS"
        ));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = 
            new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        
        return source;
    }
}
```

### 3. Run with Production Profile

```bash
# Development (uses application.yml)
mvn spring-boot:run

# Production (uses application-prod.yml)
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=prod"

# Or with JAR
java -jar backend-1.0.jar --spring.profiles.active=prod
```

---

## 🧪 Testing CORS

### Test 1: Check CORS Headers with cURL

```bash
# Test preflight request
curl -v -X OPTIONS http://localhost:8080/api/users \
  -H "Origin: http://localhost:4200" \
  -H "Access-Control-Request-Method: POST" \
  -H "Access-Control-Request-Headers: Content-Type, Authorization"
```

**Expected Response Headers**:
```
Access-Control-Allow-Origin: http://localhost:4200
Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS
Access-Control-Allow-Headers: *
Access-Control-Allow-Credentials: true
Access-Control-Max-Age: 3600
```

### Test 2: Test from Angular Frontend

```typescript
// In your Angular service
constructor(private http: HttpClient) {}

createUser(user: any) {
  return this.http.post('http://localhost:8080/api/users', user);
}
```

**Result**: Should work without CORS errors ✅

### Test 3: Test from Disallowed Origin

```bash
# Try from origin NOT in allowedOrigins
curl -v -X GET http://localhost:8080/api/users \
  -H "Origin: http://localhost:5000"
```

**Expected**: No CORS headers in response → Browser blocks it ✅

### Test 4: Test with JWT Token

```bash
# Get JWT token first
TOKEN=$(curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"password"}' \
  | jq -r '.token')

# Use token in request (from allowed origin)
curl -v -X GET http://localhost:8080/api/users \
  -H "Authorization: Bearer $TOKEN" \
  -H "Origin: http://localhost:4200"
```

**Expected**: Should succeed with data ✅

---

## ⚠️ Common CORS Errors & Solutions

### Error 1: "Access to XMLHttpRequest blocked by CORS policy"

**Cause**: Frontend origin not in `allowedOrigins`

**Solution**:
```java
configuration.setAllowedOrigins(Arrays.asList(
    "http://localhost:4200",  // Add your frontend origin
    "http://localhost:3000"
));
```

---

### Error 2: "Method not allowed by Access-Control-Allow-Methods"

**Cause**: HTTP method not in `allowedMethods`

**Solution**:
```java
configuration.setAllowedMethods(Arrays.asList(
    "GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"  // Add missing method
));
```

---

### Error 3: "Request header not allowed by Access-Control-Allow-Headers"

**Cause**: Custom header not in `allowedHeaders`

**Solution**:
```java
// Either allow all headers
configuration.setAllowedHeaders(Arrays.asList("*"));

// Or add specific header
configuration.setAllowedHeaders(Arrays.asList(
    "Content-Type",
    "Authorization",
    "X-Custom-Header"  // Add your custom header
));
```

---

### Error 4: "The value of the 'Access-Control-Allow-Credentials' header"

**Cause**: Using `setAllowedOriginPatterns("*")` with `setAllowCredentials(true)`

**Wrong**:
```java
configuration.setAllowedOriginPatterns(Arrays.asList("*"));
configuration.setAllowCredentials(true);  // ❌ Incompatible!
```

**Correct**:
```java
configuration.setAllowedOrigins(Arrays.asList(
    "http://localhost:4200",
    "http://localhost:3000"
));
configuration.setAllowCredentials(true);  // ✅ Works!
```

---

### Error 5: "CORS response header 'Access-Control-Allow-Headers' missing"

**Cause**: Backend not responding to OPTIONS request

**Solution**: Make sure `corsConfigurationSource()` bean is properly registered and `.cors()` is configured in `SecurityConfig`.

---

## 📋 Troubleshooting Checklist

Before production deployment:

- [ ] All frontend origins are in `allowedOrigins`
- [ ] All HTTP methods are in `allowedMethods`
- [ ] `Authorization` header is in `allowedHeaders` (or `*`)
- [ ] `setAllowCredentials(true)` is set (for JWT)
- [ ] Not using `"*"` with `allowCredentials(true)`
- [ ] CORS is applied to all needed endpoints
- [ ] Tested with real frontend requests
- [ ] Updated origins for production environment
- [ ] HTTPS is used in production
- [ ] Preflight cache (`maxAge`) is set appropriately

---

## 🚀 Production Checklist

Before deploying to production:

### 1. Update CORS Origins

**Change**: Replace localhost with actual domain

```java
configuration.setAllowedOrigins(Arrays.asList(
    "https://example.com",           // Production domain
    "https://www.example.com",       // www version
    "https://app.example.com"        // Subdomain
));
```

### 2. Use HTTPS

```java
// Development: http://localhost:4200
// Production: https://example.com
```

### 3. Use Environment Variables

```yaml
# application-prod.yml
app:
  cors:
    allowed-origins: ${CORS_ALLOWED_ORIGINS:https://example.com}
```

### 4. Set Appropriate Cache Time

For production, increase cache time:
```java
configuration.setMaxAge(86400L);  // 24 hours instead of 1 hour
```

### 5. Be Restrictive with Headers

For production, specify only needed headers:
```java
configuration.setAllowedHeaders(Arrays.asList(
    "Content-Type",
    "Authorization",
    "Accept"
));
```

### 6. Document Allowed Origins

Maintain documentation of which origins are allowed and why.

---

## 📚 Reference

- [Spring Boot CORS Documentation](https://spring.io/guides/gs/rest-service-cors/)
- [MDN CORS Guide](https://developer.mozilla.org/en-US/docs/Web/HTTP/CORS)
- [W3C CORS Specification](https://www.w3.org/TR/cors/)

---

## ✅ Your Current Status

✅ **CORS is properly configured!**

| Feature | Status | Details |
|---------|--------|---------|
| Allowed Origins | ✅ | localhost:4200, localhost:3000 |
| HTTP Methods | ✅ | GET, POST, PUT, DELETE, OPTIONS |
| Headers | ✅ | All headers allowed (*) |
| Credentials | ✅ | JWT tokens supported |
| Preflight Cache | ✅ | 1 hour (3600s) |
| Coverage | ✅ | All endpoints (**) |
| Security | ✅ | Properly restricted origins |

**Ready for**: Testing with frontend applications! 🎉

