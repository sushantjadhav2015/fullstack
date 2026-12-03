# CORS: Local vs Production - Complete Guide

## ❓ Question: Does CORS Issue Only Occur Locally?

**Answer: NO!** CORS issues occur in **BOTH local development AND production environments**.

CORS is a **browser security feature** that applies whenever:
- A browser makes a request to a different origin
- Frontend and backend are on different domain/port/protocol combinations

---

## 📊 CORS in Different Scenarios

### Scenario 1: Local Development ✅ CORS Needed

```
Frontend: http://localhost:4200  (Angular/React)
Backend:  http://localhost:8080  (Spring Boot)

Different ports? YES ✅
CORS needed?    YES ✅
```

**Why CORS is needed:**
- Frontend runs on port 4200
- Backend runs on port 8080
- Different ports = different origins
- Browser blocks cross-origin requests

**Configuration:**
```java
configuration.setAllowedOrigins(Arrays.asList(
    "http://localhost:4200",
    "http://localhost:3000"
));
```

---

### Scenario 2: Production (Different Domains) ✅ CORS Needed

```
Frontend: https://example.com        (Nginx/Apache)
Backend:  https://api.example.com    (Spring Boot)

Different domains? YES ✅
CORS needed?       YES ✅
```

**Why CORS is needed:**
- Frontend on `example.com`
- Backend on `api.example.com` (subdomain)
- Different subdomains = different origins
- Browser blocks cross-origin requests

**Configuration:**
```java
configuration.setAllowedOrigins(Arrays.asList(
    "https://example.com",
    "https://www.example.com"
));
```

---

### Scenario 3: Production (Same Domain) ❌ CORS NOT Needed

```
Frontend: https://example.com/app   (SPA served by Nginx)
Backend:  https://example.com/api   (API served by Spring Boot)

Same domain? YES ✅
CORS needed? NO ❌
```

**Why CORS is NOT needed:**
- Frontend on `https://example.com`
- Backend on `https://example.com`
- Same origin
- Browser allows same-origin requests

**Configuration:**
No special CORS configuration needed!

---

### Scenario 4: Mobile App ❌ CORS NOT Enforced

```
Frontend: Native iOS/Android App
Backend:  https://api.example.com

Browser-based? NO ❌
CORS enforced? NO ❌
```

**Why CORS is NOT enforced:**
- Mobile apps make direct HTTP requests
- No browser = no CORS enforcement
- CORS is a browser security feature only
- Mobile apps can call any backend

---

## 📋 Summary Table

| Environment | Frontend | Backend | Same Origin? | CORS Needed? |
|---|---|---|---|---|
| **Local Dev** | localhost:4200 | localhost:8080 | ❌ No | ✅ Yes |
| **Dev Server** | dev.example.com | api.dev.example.com | ❌ No | ✅ Yes |
| **Staging** | staging.example.com | api.staging.example.com | ❌ No | ✅ Yes |
| **Production** | example.com | api.example.com | ❌ No | ✅ Yes |
| **Production (Same)** | example.com/app | example.com/api | ✅ Yes | ❌ No |
| **Mobile App** | Native App | api.example.com | N/A | ❌ No |

---

## 🎯 Your Situation

You have:
- **Frontend**: Angular/React (browser-based)
- **Backend**: Spring Boot (REST API)
- **Separate services**: Running on different ports/domains

**Result**: 
- ✅ CORS needed in LOCAL development
- ✅ CORS needed in PRODUCTION
- ✅ CORS needed in ALL environments with separate frontend & backend

---

## 🔄 How CORS Works (Browser vs Non-Browser)

### Browser-Based Requests (Angular/React) - CORS ENFORCED

```
Browser makes request to different origin
         ↓
Browser intercepts request
         ↓
Browser checks: "Is this origin allowed?"
         ↓
Browser reads CORS headers from server
         ↓
If Access-Control-Allow-Origin matches → Request allowed ✅
If not → CORS error ❌
```

### Non-Browser Requests (Mobile, cURL, Postman) - CORS NOT ENFORCED

```
Mobile app makes request to backend
         ↓
Direct HTTP request (no browser involvement)
         ↓
CORS headers ignored
         ↓
Request succeeds regardless of CORS config ✅
```

---

## 🌍 Configuration for Multiple Environments

### Approach 1: Environment Variables (RECOMMENDED)

**application.yml** (Development defaults):
```yaml
app:
  cors:
    allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:4200,http://localhost:3000}
```

**application-prod.yml** (Production):
```yaml
app:
  cors:
    allowed-origins: https://example.com,https://www.example.com,https://app.example.com
```

**application-staging.yml** (Staging):
```yaml
app:
  cors:
    allowed-origins: https://staging.example.com,https://api-staging.example.com
```

**SecurityConfig.java**:
```java
@Value("${app.cors.allowed-origins}")
private String allowedOrigins;

@Bean
public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();
    
    // Split comma-separated origins
    List<String> origins = Arrays.asList(
        allowedOrigins.split(",\\s*")
    );
    configuration.setAllowedOrigins(origins);
    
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
```

**Run with environment:**
```bash
# Local development (uses application.yml)
mvn spring-boot:run

# Production (uses application-prod.yml)
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=prod"

# Or with JAR
java -jar backend-1.0.jar --spring.profiles.active=prod

# Or with environment variable
java -jar backend-1.0.jar -DCORS_ALLOWED_ORIGINS="https://example.com,https://www.example.com"
```

---

### Approach 2: Profile-Specific Beans

**SecurityConfig.java**:
```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Profile("local")
    @Bean
    public CorsConfigurationSource corsConfigurationSourceLocal() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList(
            "http://localhost:4200",
            "http://localhost:3000"
        ));
        // ... rest of config
        return corsConfigSource;
    }

    @Profile("staging")
    @Bean
    public CorsConfigurationSource corsConfigurationSourceStaging() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList(
            "https://staging.example.com",
            "https://api-staging.example.com"
        ));
        // ... rest of config
        return corsConfigSource;
    }

    @Profile("prod")
    @Bean
    public CorsConfigurationSource corsConfigurationSourceProd() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList(
            "https://example.com",
            "https://www.example.com"
        ));
        // ... rest of config
        return corsConfigSource;
    }
}
```

---

## ⚠️ Common CORS Mistakes to Avoid

### Mistake 1: Using HTTP instead of HTTPS in Production

**❌ WRONG:**
```java
configuration.setAllowedOrigins(Arrays.asList(
    "http://example.com"  // HTTP in production!
));
```

**✅ CORRECT:**
```java
configuration.setAllowedOrigins(Arrays.asList(
    "https://example.com"  // HTTPS in production!
));
```

**Why:** Browsers enforce HTTPS in production. HTTP origins won't match.

---

### Mistake 2: Allowing All Origins in Production

**❌ WRONG:**
```java
configuration.setAllowedOrigins(Arrays.asList("*"));  // Security risk!
```

**✅ CORRECT:**
```java
configuration.setAllowedOrigins(Arrays.asList(
    "https://example.com",
    "https://www.example.com"
));
```

**Why:** Allowing `*` allows ANY website to call your API, potential security risk.

---

### Mistake 3: Forgetting to Update CORS Before Deploying

**❌ WRONG:**
```java
// Local development config
configuration.setAllowedOrigins(Arrays.asList(
    "http://localhost:4200"  // Local origin in production!
));
```

**Result:** Production frontend users get CORS errors because their domain isn't allowed.

**✅ CORRECT:**
```
Before deploying to production:
1. Update allowed origins for production domain
2. Use HTTPS
3. Test with production frontend
4. Deploy
```

---

### Mistake 4: Not Trimming Whitespace in CSV Origins

**❌ WRONG:**
```yaml
cors:
  allowed-origins: https://example.com, https://www.example.com
  # Note: space after comma!
```

**Result:** Whitespace included in URL → "https://www.example.com" becomes " https://www.example.com" (with leading space) → Doesn't match.

**✅ CORRECT:**
```java
// Trim whitespace when splitting
List<String> origins = Arrays.asList(
    allowedOrigins.split(",\\s*")  // \s* matches any whitespace
);
```

---

## 🧪 Testing CORS in Different Environments

### Test in Local Development

```bash
# Check CORS headers
curl -v -X OPTIONS http://localhost:8080/api/users \
  -H "Origin: http://localhost:4200" \
  -H "Access-Control-Request-Method: POST"

# Should show:
# Access-Control-Allow-Origin: http://localhost:4200 ✅
# Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS ✅
```

### Test in Production

```bash
# Check CORS headers with production domain
curl -v -X OPTIONS https://api.example.com/api/users \
  -H "Origin: https://example.com" \
  -H "Access-Control-Request-Method: POST"

# Should show:
# Access-Control-Allow-Origin: https://example.com ✅
# Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS ✅
```

### Test with Actual Frontend Code

**Angular:**
```typescript
this.http.get('https://api.example.com/api/users').subscribe(
  (data) => console.log('SUCCESS!', data),
  (error) => console.error('CORS Error!', error)
);
```

**React:**
```javascript
fetch('https://api.example.com/api/users')
  .then(response => response.json())
  .then(data => console.log('SUCCESS!', data))
  .catch(error => console.error('CORS Error!', error));
```

---

## 📋 Deployment Checklist

Before deploying to production:

- [ ] Updated `application-prod.yml` with production CORS origins
- [ ] Using HTTPS (not HTTP) in production origins
- [ ] Removed localhost origins from production config
- [ ] Tested CORS with production domain
- [ ] Environment variables properly set for production
- [ ] Verified no hardcoded localhost in SecurityConfig
- [ ] Tested API calls from production frontend
- [ ] Reviewed allowed methods and headers
- [ ] Set appropriate cache time (Max-Age)
- [ ] Credentials enabled for JWT authentication

---

## ✅ Summary

| Point | Local | Production |
|---|---|---|
| **CORS needed?** | ✅ YES | ✅ YES |
| **Origin format** | http://localhost:XXXX | https://domain.com |
| **Configuration location** | SecurityConfig.java or env vars | Environment variables (recommended) |
| **Number of origins** | 2-3 (local Angular/React) | 1-5 (all production domains) |
| **Certificate required?** | ❌ No | ✅ Yes (HTTPS) |
| **CORS is static?** | ✅ Yes | ✅ Yes |

---

## 🎯 Bottom Line

✅ **CORS is NOT just a local issue**
✅ **CORS occurs in BOTH local AND production**
✅ **CORS is enforced by browsers**
✅ **Configuration must be updated for each environment**
✅ **Use environment variables for easy switching**
✅ **Always use HTTPS in production**

**CORS configuration is essential in every environment where frontend and backend are separate! 🚀**

