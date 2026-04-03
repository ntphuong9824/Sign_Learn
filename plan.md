# 🗺️ KẾ HOẠCH XÂY DỰNG APP HỌC VÀ DỊCH KÝ HIỆU NGÔN NGỮ
## Từ A đến Z — Dành Cho Junior Developer (1 người, 3 tháng)

> **Stack:** React (Vite) · Spring Boot (Java 17) · PostgreSQL · Firebase · Python FastAPI (HuggingFace Spaces)  
> **Mục tiêu MVP:** Dịch Text/Giọng nói → Ký hiệu · Dịch Video/Camera → Text · Học ký hiệu tương tác  
> **Trạng thái đã xác nhận:** `test_output.mp4` skeleton animation chạy được ✅

---

## MỤC LỤC

1. [Tổng quan kiến trúc](#1-tổng-quan-kiến-trúc)
2. [Chuẩn bị môi trường](#2-chuẩn-bị-môi-trường)
3. [Giai đoạn 1 — Python AI Service](#3-giai-đoạn-1--python-ai-service-trên-huggingface-spaces)
4. [Giai đoạn 2 — Spring Boot Backend](#4-giai-đoạn-2--spring-boot-backend)
5. [Giai đoạn 3 — React Frontend](#5-giai-đoạn-3--react-frontend)
6. [Giai đoạn 4 — Tích hợp Firebase](#6-giai-đoạn-4--tích-hợp-firebase)
7. [Giai đoạn 5 — Hoàn thiện & Deploy](#7-giai-đoạn-5--hoàn-thiện--deploy)
8. [Cấu trúc thư mục hoàn chỉnh](#8-cấu-trúc-thư-mục-hoàn-chỉnh)
9. [Checklist tổng](#9-checklist-tổng)
10. [Xử lý sự cố thường gặp](#10-xử-lý-sự-cố-thường-gặp)

---

## 1. TỔNG QUAN KIẾN TRÚC

```
┌─────────────────────────────────────────────────────────────────┐
│                    React Web App (PWA)                          │
│   Translate Page │ Learn Page │ Practice Page │ Profile Page    │
└────────────────────────────┬────────────────────────────────────┘
                             │ HTTP/REST
┌────────────────────────────▼────────────────────────────────────┐
│                  Spring Boot API  :8080                         │
│   /api/auth  │  /api/translate  │  /api/lessons  │  /api/users  │
└──────┬───────────────────────────────────────┬──────────────────┘
       │ JDBC                                  │ HTTP
┌──────▼──────┐              ┌─────────────────▼─────────────────┐
│ PostgreSQL  │              │  Python AI Service                │
│  (Railway)  │              │  HuggingFace Spaces (FREE)        │
│             │              │  POST /text-to-pose               │
│  users      │              │  POST /video-to-text              │
│  lessons    │              │                                   │
│  progress   │              │  Repos sử dụng (MIT License):     │
│  tx_cache   │              │  • spoken-to-signed-translation   │
└─────────────┘              │  • signwriting-translation        │
                             │  • signwriting-animation          │
┌─────────────────────────┐  │  • pose-format                    │
│  Firebase               │  └───────────────────────────────────┘
│  Storage  (videos)      │
│  FCM      (push notif)  │
└─────────────────────────┘
```

### Luồng dữ liệu chính

**Text → Ký hiệu:**
```
User nhập text / Nói vào mic (Web Speech API)
  → POST /api/translate/text-to-pose  (Spring Boot)
    → Kiểm tra PostgreSQL cache
    → Nếu chưa có: gọi HuggingFace Space
      → text_to_gloss_to_pose  (spoken-to-signed-translation)
      → .pose file → JSON
    → Lưu cache, trả JSON về React
  → PosePlayer render skeleton animation (Canvas)
```

**Video/Camera → Text:**
```
User upload video / bật camera
  → MediaPipe chạy trên browser (JavaScript) → landmarks
  → POST /api/translate/video-to-text  (Spring Boot)
    → Gọi HuggingFace Space
      → video_to_pose  (pose-format)
      → signwriting_to_text  (signwriting-translation)
    → Trả text về React
  → Web Speech TTS đọc to kết quả
```

---

## 2. CHUẨN BỊ MÔI TRƯỜNG

### 2.1 Cài đặt công cụ (làm 1 lần)

```bash
# Java 17 (Spring Boot)
# Windows: tải từ https://adoptium.net
# Mac:
brew install openjdk@17

# Node.js 20+ (React)
# Tải từ https://nodejs.org

# Python 3.11 (test local trước khi deploy)
# Tải từ https://python.org

# Docker Desktop (chạy PostgreSQL local)
# Tải từ https://docker.com

# Git
# Tải từ https://git-scm.com
```

### 2.2 IDE và công cụ phụ

| Công cụ | Mục đích | Link |
|---------|---------|------|
| IntelliJ IDEA Community | Viết Java/Spring Boot | jetbrains.com |
| VS Code | Viết React/Python | code.visualstudio.com |
| Postman | Test API | postman.com |
| TablePlus | Xem PostgreSQL | tableplus.com |

### 2.3 Tạo tài khoản (tất cả miễn phí)

- [ ] **GitHub** — lưu code, tự động deploy
- [ ] **HuggingFace** — host Python AI service miễn phí
- [ ] **Railway** — host Spring Boot + PostgreSQL miễn phí ($5 credit/tháng)
- [ ] **Vercel** — host React frontend miễn phí
- [ ] **Firebase** — Storage + FCM (Spark plan miễn phí)

### 2.4 Khởi tạo repository

```bash
mkdir signlearn && cd signlearn
git init

# Tạo cấu trúc thư mục gốc
mkdir frontend backend ai-service
touch docker-compose.yml .gitignore README.md

# .gitignore
cat > .gitignore << 'EOF'
# Java
backend/target/
*.class

# Node
frontend/node_modules/
frontend/dist/

# Python
ai-service/venv/
ai-service/__pycache__/
*.pyc

# Environment files (KHÔNG commit lên git)
.env
.env.local
application-secrets.yml

# Model files (quá lớn)
*.pose
*.h5
lexicons/
EOF

git add . && git commit -m "Initial project structure"
```

---

## 3. GIAI ĐOẠN 1 — PYTHON AI SERVICE (TRÊN HUGGINGFACE SPACES)

> **Mục tiêu:** Deploy Python service chạy pipeline dịch ký hiệu, có URL công khai để Spring Boot gọi vào.  
> **Thời gian:** 3–5 ngày  
> **Lý do làm trước:** Đây là phần phức tạp và không chắc chắn nhất — verify được thì mới làm tiếp.

### 3.1 Test local trước

```bash
cd ai-service
python -m venv venv
source venv/Scripts/activate

# Cài các thư viện cốt lõi
pip install fastapi uvicorn
pip install pose-format
pip install git+https://github.com/sign-language-processing/spoken-to-signed-translation
pip install git+https://github.com/sign-language-processing/datasets.git
pip install mediapipe

# Download lexicon ASL (American Sign Language) — làm 1 lần, ~500MB
python -m pip install --upgrade pip setuptools wheel
python -m pip install --upgrade importlib-resources tensorflow-datasets spoken-to-signed

# Xóa file rác trước mỗi lần thử
rm -rf /c/Users/nguye/tensorflow_datasets/downloads/sign_suisse/
rm -rf "/c/Users/nguye/tensorflow_datasets/sign_suisse/"

# Rồi dùng script retry tự động để tăng khả năng tải xong 1 lần
while true; do
    download_lexicon --name signsuisse --directory ./lexicons && break
    rm -rf /c/Users/nguye/tensorflow_datasets/downloads/sign_suisse/
    echo "Thử lại..."
    sleep 5
done


# Test pipeline từ command line
text_to_gloss_to_pose \
  --text "Hello world" \
  --glosser "simple" \
  --spoken-language "en" \
  --signed-language "ase" \
  --pose "test.pose"

# Visualize kiểm tra kết quả
visualize_pose -i test.pose -o test.mp4 --normalize
# Nếu test.mp4 có skeleton animation → thành công ✅
```

### 3.2 Tạo file `ai-service/app.py`

```python
from fastapi import FastAPI, UploadFile, File, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
from pose_format import Pose
import subprocess, tempfile, os, shutil, json

app = FastAPI(title="Sign Language AI Service")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

LEXICON_DIR = "/app/lexicons"

# ─── MODEL 1: TEXT → POSE ─────────────────────────────────────────────
class TextToPoseRequest(BaseModel):
    text: str
    spoken_language: str = "en"
    signed_language: str = "ase"

@app.post("/text-to-pose")
async def text_to_pose(req: TextToPoseRequest):
    try:
        with tempfile.TemporaryDirectory() as tmpdir:
            pose_path = os.path.join(tmpdir, "output.pose")

            result = subprocess.run([
                "text_to_gloss_to_pose",
                "--text", req.text,
                "--glosser", "simple",
                "--lexicon", LEXICON_DIR,
                "--spoken-language", req.spoken_language,
                "--signed-language", req.signed_language,
                "--pose", pose_path,
            ], capture_output=True, text=True, timeout=90)

            if not os.path.exists(pose_path):
                raise Exception(f"Pipeline lỗi: {result.stderr[:500]}")

            with open(pose_path, "rb") as f:
                pose = Pose.read(f.read())

            return serialize_pose(pose)

    except subprocess.TimeoutExpired:
        raise HTTPException(408, "Timeout — text quá dài hoặc server bận")
    except Exception as e:
        raise HTTPException(500, str(e))


# ─── MODEL 2: VIDEO → TEXT ────────────────────────────────────────────
@app.post("/video-to-text")
async def video_to_text(
    file: UploadFile = File(...),
    spoken_language: str = "en",
    signed_language: str = "ase"
):
    try:
        with tempfile.NamedTemporaryFile(suffix=".mp4", delete=False) as tmp:
            shutil.copyfileobj(file.file, tmp)
            tmp_path = tmp.name

        pose_path = tmp_path.replace(".mp4", ".pose")

        # Video → Pose (MediaPipe)
        subprocess.run([
            "video_to_pose",
            "--format", "mediapipe",
            "-i", tmp_path,
            "-o", pose_path,
        ], timeout=120, check=True)

        # Pose → Text (signwriting-translation nếu cài được)
        # Fallback: trả về thông báo
        result_text = "Chức năng nhận dạng đang được phát triển"

        return {"text": result_text, "status": "ok"}

    except Exception as e:
        raise HTTPException(500, str(e))
    finally:
        for p in [tmp_path, pose_path]:
            if 'p' in dir() and os.path.exists(p):
                os.unlink(p)


# ─── HEALTH CHECK ─────────────────────────────────────────────────────
@app.get("/health")
def health():
    return {"status": "ok", "lexicon_ready": os.path.exists(LEXICON_DIR)}


# ─── HELPER: Serialize .pose → JSON ──────────────────────────────────
def serialize_pose(pose: Pose) -> dict:
    import numpy as np
    data = pose.body.data
    conf = pose.body.confidence

    # Xử lý cả numpy array và masked array
    if hasattr(data, 'data'):
        data_np = data.data
        conf_np = conf.data if hasattr(conf, 'data') else np.ones_like(data_np[..., 0])
    else:
        data_np = np.array(data)
        conf_np = np.array(conf)

    frames = []
    for i in range(data_np.shape[0]):
        frames.append({
            "keypoints": data_np[i, 0].tolist(),
            "confidence": conf_np[i, 0].tolist() if conf_np.ndim == 3 else [],
        })

    components = []
    for c in pose.header.components:
        components.append({
            "name": c.name,
            "points": list(c.points),
            "limbs": [list(l) for l in c.limbs],
            "colors": [list(col) for col in c.colors] if hasattr(c, 'colors') else [],
        })

    return {
        "fps": float(pose.body.fps),
        "frames": frames,
        "components": components,
        "width": pose.header.dimensions.width,
        "height": pose.header.dimensions.height,
        "total_frames": len(frames),
    }
```

### 3.3 Tạo `ai-service/requirements.txt`

```
fastapi==0.115.0
uvicorn==0.30.6
python-multipart==0.0.9
pose-format @ git+https://github.com/sign-language-processing/pose.git
spoken-to-signed @ git+https://github.com/sign-language-processing/spoken-to-signed-translation.git
mediapipe==0.10.14
numpy==1.26.4
```

### 3.4 Tạo `ai-service/Dockerfile`

```dockerfile
FROM python:3.11-slim

ENV PYTHONUNBUFFERED=True

# Cài system dependencies
RUN apt-get update && apt-get install -y \
    git curl libgl1-mesa-glx libglib2.0-0 \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# Cài Python packages
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# Download lexicon ASL (baked vào image để tránh download mỗi lần start)
RUN python -c "
import sys
from spoken_to_signed.bin.download_lexicon import main
sys.argv = ['download_lexicon', '--name', 'signsuisse', '--directory', '/app/lexicons']
main()
"

COPY app.py .

# HuggingFace Spaces yêu cầu port 7860
CMD ["uvicorn", "app:app", "--host", "0.0.0.0", "--port", "7860"]
```

### 3.5 Deploy lên HuggingFace Spaces

```bash
# 1. Vào huggingface.co → New Space
#    - Space name: sign-ai-service
#    - SDK: Docker
#    - Visibility: Public (miễn phí)

# 2. Clone Space repo về local
git clone https://huggingface.co/spaces/YOUR_USERNAME/sign-ai-service
cd sign-ai-service

# 3. Copy các file vào
cp ../ai-service/app.py .
cp ../ai-service/requirements.txt .
cp ../ai-service/Dockerfile .

# 4. Push lên HuggingFace (tự động build)
git add . && git commit -m "Initial deploy"
git push

# 5. Theo dõi build log trên HuggingFace UI
# Build mất 10-15 phút lần đầu (phải download model)

# 6. Test URL sau khi build xong
curl -X POST https://YOUR_USERNAME-sign-ai-service.hf.space/text-to-pose \
  -H "Content-Type: application/json" \
  -d '{"text": "Hello", "spoken_language": "en", "signed_language": "ase"}'

# Kết quả mong đợi: JSON với "fps", "frames", "components"
# Lưu lại URL này: https://YOUR_USERNAME-sign-ai-service.hf.space
```

---

## 4. GIAI ĐOẠN 2 — SPRING BOOT BACKEND

> **Mục tiêu:** REST API hoàn chỉnh — Auth, Translation proxy, Progress tracking  
> **Thời gian:** 7–10 ngày

### 4.1 Khởi tạo project

Vào **start.spring.io** và cấu hình:

| Trường | Giá trị |
|--------|---------|
| Project | Maven |
| Language | Java |
| Spring Boot | 3.2.x |
| Group | com.signlearn |
| Artifact | backend |
| Java | 17 |

**Dependencies cần chọn:**
- Spring Web
- Spring Security
- Spring Data JPA
- PostgreSQL Driver
- Lombok
- Validation
- Spring Boot DevTools

Tải về, giải nén vào thư mục `backend/`.

### 4.2 Cấu hình `application.yml`

```yaml
# backend/src/main/resources/application.yml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/signlearn
    username: postgres
    password: password123
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: update        # Tự tạo/cập nhật bảng khi dev
    show-sql: false
    properties:
      hibernate:
        format_sql: true

server:
  port: 8080

jwt:
  secret: "signlearn-secret-key-min-256-bits-very-long-string-here"
  expiration: 86400000        # 24 giờ (milliseconds)

ai:
  service:
    url: "https://YOUR_USERNAME-sign-ai-service.hf.space"
    timeout: 90000            # 90 giây (HF Spaces cold start chậm)

firebase:
  credentials-path: "firebase-service-account.json"

logging:
  level:
    com.signlearn: DEBUG
```

### 4.3 Cấu trúc package

```
backend/src/main/java/com/signlearn/
├── BackendApplication.java
├── config/
│   ├── SecurityConfig.java          ← JWT filter, CORS, endpoint permissions
│   ├── JwtConfig.java               ← JWT utility (generate, validate, extract)
│   ├── JwtAuthFilter.java           ← Lọc và xác thực JWT
│   ├── RestTemplateConfig.java      ← HTTP client để gọi AI service
│   └── FirebaseConfig.java          ← Khởi tạo Firebase Admin SDK
├── controller/
│   ├── AuthController.java          ← POST /api/auth/register, /login, /refresh
│   ├── UserController.java          ← GET /api/users/me, PUT /api/users/me
│   └── TranslationController.java   ← POST /api/translate/text-to-pose, /video-to-text
├── service/
│   ├── AuthService.java
│   ├── UserService.java
│   └── TranslationService.java      ← Proxy → AI service + cache
├── repository/
│   ├── UserRepository.java
│   └── TranslationCacheRepository.java
├── entity/
│   ├── User.java                    ← @Entity
│   └── TranslationCache.java        ← @Entity: cache kết quả AI
└── dto/
    ├── RegisterRequest.java
    ├── LoginRequest.java
    ├── AuthResponse.java
    ├── UserProfileResponse.java
    ├── TextToPoseRequest.java
    └── VideoToTextRequest.java
```

> **Gợi ý mapping:** giữ `BackendApplication.java` ở `com.signlearn`, rồi tách theo layer để controller/service/repository/entity/dto không bị lẫn với nhau. Hiện tại các package con theo feature đã được bỏ, nên mỗi layer chỉ chứa các file `.java` trực tiếp.

### 4.4 Database — Chạy PostgreSQL local bằng Docker

```bash
# docker-compose.yml ở root project
cat > docker-compose.yml << 'EOF'
version: '3.8'
services:
  postgres:
    image: postgres:15-alpine
    environment:
      POSTGRES_DB: signlearn
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: password123
    ports:
      - "5432:5432"
    volumes:
      - pgdata:/var/lib/postgresql/data
volumes:
  pgdata:
EOF

# Chạy PostgreSQL
docker-compose up -d postgres

# Kiểm tra kết nối
docker exec -it $(docker ps -q --filter name=postgres) \
  psql -U postgres -d signlearn -c "\dt"
```

### 4.5 Các entity chính

**`User.java`:**
```java
@Entity @Table(name = "users")
@Data @NoArgsConstructor @AllArgsConstructor
public class User implements UserDetails {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;         // BCrypt hashed

    private String name;
    private String avatarUrl;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private UserLevel level = UserLevel.BEGINNER;

    @Column(nullable = false)
    private Integer xpPoints = 0;

    @Column(nullable = false)
    private Integer streakDays = 0;

    @CreationTimestamp
    private LocalDateTime createdAt;

    // UserDetails methods...
    @Override public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }
    @Override public String getUsername() { return email; }
    @Override public boolean isAccountNonExpired()  { return true; }
    @Override public boolean isAccountNonLocked()   { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled()            { return true; }
}
```

**`TranslationCache.java`:**
```java
@Entity @Table(name = "translation_cache")
@Data @NoArgsConstructor @AllArgsConstructor
public class TranslationCache {
    @Id
    private String cacheKey;         // "en:ase:hello world"

    @Column(columnDefinition = "TEXT")
    private String poseDataJson;     // JSON string của pose

    @CreationTimestamp
    private LocalDateTime createdAt;
}
```

### 4.6 Auth — JWT implementation

**`JwtConfig.java`** (utility class):
```java
@Component
public class JwtConfig {
    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expiration}")
    private Long expiration;

    public String generateToken(String email) {
        return Jwts.builder()
            .setSubject(email)
            .setIssuedAt(new Date())
            .setExpiration(new Date(System.currentTimeMillis() + expiration))
            .signWith(getSigningKey(), SignatureAlgorithm.HS256)
            .compact();
    }

    public String extractEmail(String token) {
        return Jwts.parserBuilder()
            .setSigningKey(getSigningKey()).build()
            .parseClaimsJws(token)
            .getBody().getSubject();
    }

    public boolean isTokenValid(String token, String email) {
        return extractEmail(token).equals(email) && !isTokenExpired(token);
    }

    private boolean isTokenExpired(String token) {
        return Jwts.parserBuilder()
            .setSigningKey(getSigningKey()).build()
            .parseClaimsJws(token)
            .getBody().getExpiration().before(new Date());
    }

    private Key getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(
            Base64.getEncoder().encodeToString(secretKey.getBytes())
        );
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
```

**`SecurityConfig.java`:**
```java
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final JwtAuthFilter jwtAuthFilter;
    private final UserDetailsService userDetailsService;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()    // Public
                .requestMatchers("/api/health").permitAll()
                .anyRequest().authenticated()                   // Còn lại cần login
            )
            .sessionManagement(s -> s.sessionCreationPolicy(STATELESS))
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
            .build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(
            "http://localhost:5173",          // React dev
            "https://your-app.vercel.app"     // Production
        ));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config)
            throws Exception {
        return config.getAuthenticationManager();
    }
}
```

### 4.7 Translation Service — Proxy + Cache

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class TranslationService {
    private final TranslationCacheRepository cacheRepo;
    private final RestTemplate restTemplate;

    @Value("${ai.service.url}")
    private String aiServiceUrl;

    public Map<String, Object> textToPose(String text, String spokenLang, String signedLang) {
        String key = spokenLang + ":" + signedLang + ":" + text.toLowerCase().trim();

        // 1. Kiểm tra cache
        Optional<TranslationCache> cached = cacheRepo.findByCacheKey(key);
        if (cached.isPresent()) {
            log.debug("Cache hit cho key: {}", key);
            return parseJson(cached.get().getPoseDataJson());
        }

        // 2. Gọi AI Service
        log.info("Gọi AI service cho: '{}'", text);
        try {
            Map<String, String> body = Map.of(
                "text", text,
                "spoken_language", spokenLang,
                "signed_language", signedLang
            );

            ResponseEntity<String> response = restTemplate.postForEntity(
                aiServiceUrl + "/text-to-pose",
                body,
                String.class
            );

            // 3. Cache kết quả
            cacheRepo.save(new TranslationCache(key, response.getBody(), null));

            return parseJson(response.getBody());

        } catch (ResourceAccessException e) {
            // HuggingFace Space đang cold start
            throw new ServiceUnavailableException(
                "AI service đang khởi động, vui lòng thử lại sau 30 giây"
            );
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseJson(String json) {
        try {
            return new ObjectMapper().readValue(json, Map.class);
        } catch (Exception e) {
            throw new RuntimeException("Lỗi parse JSON từ AI service");
        }
    }
}
```

### 4.8 Endpoints cần implement

| Method | URL | Auth | Mô tả |
|--------|-----|------|-------|
| POST | /api/auth/register | ❌ | Đăng ký tài khoản |
| POST | /api/auth/login | ❌ | Đăng nhập, nhận JWT |
| GET | /api/users/me | ✅ | Lấy thông tin user hiện tại |
| PUT | /api/users/me | ✅ | Cập nhật profile |
| POST | /api/translate/text-to-pose | ✅ | Dịch text → pose JSON |
| POST | /api/translate/video-to-text | ✅ | Dịch video → text |
| GET | /api/health | ❌ | Kiểm tra server còn sống |

### 4.9 Test Spring Boot local

```bash
cd backend
./mvnw spring-boot:run

# Kiểm tra health
curl http://localhost:8080/api/health

# Test register
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"test@test.com","password":"123456","name":"Test User"}'

# Test login → lấy token
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"test@test.com","password":"123456"}' \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['token'])")

# Test translate với token (cần AI service đang chạy)
curl -X POST http://localhost:8080/api/translate/text-to-pose \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"text":"Hello","spokenLang":"en","signedLang":"ase"}'
```

---

## 5. GIAI ĐOẠN 3 — REACT FRONTEND

> **Mục tiêu:** Web app hoàn chỉnh với 2 trang dịch + auth  
> **Thời gian:** 7–10 ngày

### 5.1 Khởi tạo project

```bash
cd frontend
npm create vite@latest . -- --template react-ts
npm install

# UI & Styling
npm install tailwindcss @tailwindcss/vite
npm install lucide-react    # Icons

# HTTP Client & State
npm install axios
npm install zustand          # State management (nhẹ hơn Redux)

# Routing
npm install react-router-dom

# PWA
npm install vite-plugin-pwa

# MediaPipe (chạy trên browser, không cần backend)
npm install @mediapipe/holistic @mediapipe/camera_utils @mediapipe/drawing_utils
```

### 5.2 Cấu trúc thư mục React

```
frontend/src/
├── pages/
│   ├── Home/index.tsx           ← Landing page
│   ├── Auth/
│   │   ├── Login.tsx
│   │   └── Register.tsx
│   ├── Translate/
│   │   ├── index.tsx            ← Layout + mode switcher
│   │   ├── TextToSign.tsx       ← Mode 1: Text/Giọng nói → Ký hiệu
│   │   └── SignToText.tsx       ← Mode 2: Camera/Video → Text
│   └── Profile/index.tsx
├── components/
│   ├── PosePlayer/
│   │   └── index.tsx            ← Render skeleton animation bằng Canvas
│   ├── CameraInput/
│   │   └── index.tsx            ← MediaPipe realtime detection
│   ├── LanguageSelector/
│   │   └── index.tsx
│   └── Layout/
│       ├── Navbar.tsx
│       └── BottomNav.tsx        ← Mobile navigation
├── hooks/
│   ├── useSpeechInput.ts        ← Web Speech API (mic → text)
│   ├── useSpeechOutput.ts       ← Text → Speech (TTS)
│   └── usePosePlayer.ts         ← Animation controller
├── services/
│   ├── api.ts                   ← Axios instance (base URL, interceptors)
│   ├── authService.ts
│   └── translateService.ts
├── store/
│   ├── authStore.ts             ← Zustand: user state, JWT token
│   └── translateStore.ts        ← Zustand: translation state
└── main.tsx
```

### 5.3 `services/api.ts` — Axios config

```typescript
import axios from 'axios';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080',
  timeout: 30000,
});

// Tự động đính JWT vào mọi request
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Tự động redirect về login nếu token hết hạn
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token');
      window.location.href = '/login';
    }
    return Promise.reject(error);
  }
);

export default api;
```

### 5.4 `store/authStore.ts` — Zustand state

```typescript
import { create } from 'zustand';
import { persist } from 'zustand/middleware';

interface User {
  id: string;
  email: string;
  name: string;
  level: string;
  xpPoints: number;
}

interface AuthStore {
  token: string | null;
  user: User | null;
  setAuth: (token: string, user: User) => void;
  logout: () => void;
  isAuthenticated: () => boolean;
}

export const useAuthStore = create<AuthStore>()(
  persist(
    (set, get) => ({
      token: null,
      user: null,
      setAuth: (token, user) => {
        localStorage.setItem('token', token);
        set({ token, user });
      },
      logout: () => {
        localStorage.removeItem('token');
        set({ token: null, user: null });
      },
      isAuthenticated: () => !!get().token,
    }),
    { name: 'auth-storage' }
  )
);
```

### 5.5 `components/PosePlayer/index.tsx` — Canvas Animation

```typescript
import { useEffect, useRef, useCallback } from 'react';

export interface PoseData {
  fps: number;
  width: number;
  height: number;
  total_frames: number;
  frames: Array<{
    keypoints: number[][];
    confidence: number[];
  }>;
  components: Array<{
    name: string;
    points: string[];
    limbs: number[][];
    colors: number[][];
  }>;
}

interface Props {
  poseData: PoseData;
}

export default function PosePlayer({ poseData }: Props) {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const frameRef  = useRef(0);
  const animRef   = useRef<number>();

  // Map component name → màu sắc
  const COMPONENT_COLORS: Record<string, string> = {
    'POSE_LANDMARKS':        '#00ff88',   // Xanh lá — thân người
    'LEFT_HAND_LANDMARKS':   '#4488ff',   // Xanh dương — tay trái
    'RIGHT_HAND_LANDMARKS':  '#ff8844',   // Cam — tay phải
    'FACE_LANDMARKS':        '#ffff44',   // Vàng — mặt
  };

  const drawFrame = useCallback((frameData: PoseData['frames'][0]) => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d')!;
    const W = canvas.width;
    const H = canvas.height;

    ctx.clearRect(0, 0, W, H);

    // Vẽ từng component (pose, tay trái, tay phải, mặt)
    let keypointOffset = 0;
    poseData.components.forEach((component) => {
      const color = COMPONENT_COLORS[component.name] || '#ffffff';
      const numPoints = component.points.length;
      const componentKps = frameData.keypoints.slice(
        keypointOffset,
        keypointOffset + numPoints
      );
      keypointOffset += numPoints;

      // Vẽ đường kết nối
      ctx.strokeStyle = color;
      ctx.lineWidth = component.name.includes('HAND') ? 2 : 3;
      component.limbs.forEach(([i, j]) => {
        const p1 = componentKps[i];
        const p2 = componentKps[j];
        if (!p1 || !p2 || (p1[0] === 0 && p1[1] === 0)) return;
        ctx.beginPath();
        ctx.moveTo(p1[0] * W, p1[1] * H);
        ctx.lineTo(p2[0] * W, p2[1] * H);
        ctx.stroke();
      });

      // Vẽ điểm keypoint
      ctx.fillStyle = color;
      componentKps.forEach((p) => {
        if (!p || (p[0] === 0 && p[1] === 0)) return;
        ctx.beginPath();
        ctx.arc(p[0] * W, p[1] * H, 4, 0, Math.PI * 2);
        ctx.fill();
      });
    });
  }, [poseData]);

  useEffect(() => {
    if (!poseData?.frames?.length) return;
    const msPerFrame = 1000 / (poseData.fps || 24);
    let lastTime = 0;

    const animate = (timestamp: number) => {
      if (timestamp - lastTime >= msPerFrame) {
        drawFrame(poseData.frames[frameRef.current]);
        frameRef.current = (frameRef.current + 1) % poseData.frames.length;
        lastTime = timestamp;
      }
      animRef.current = requestAnimationFrame(animate);
    };

    animRef.current = requestAnimationFrame(animate);
    return () => cancelAnimationFrame(animRef.current!);
  }, [poseData, drawFrame]);

  return (
    <canvas
      ref={canvasRef}
      width={poseData.width || 640}
      height={poseData.height || 480}
      className="w-full rounded-xl"
      style={{ background: '#111827' }}
    />
  );
}
```

### 5.6 `hooks/useSpeechInput.ts` — Mic Input (Miễn phí, chạy trên browser)

```typescript
import { useState, useRef } from 'react';

interface Options {
  lang?: string;
  onResult: (text: string) => void;
  onError?: (error: string) => void;
}

export function useSpeechInput({ lang = 'en-US', onResult, onError }: Options) {
  const [isListening, setIsListening] = useState(false);
  const recognitionRef = useRef<any>(null);

  const startListening = () => {
    const SpeechRecognition =
      (window as any).SpeechRecognition ||
      (window as any).webkitSpeechRecognition;

    if (!SpeechRecognition) {
      onError?.('Trình duyệt không hỗ trợ. Dùng Chrome hoặc Edge.');
      return;
    }

    const recognition = new SpeechRecognition();
    recognition.lang = lang;
    recognition.continuous = false;
    recognition.interimResults = false;
    recognition.maxAlternatives = 1;

    recognition.onstart  = () => setIsListening(true);
    recognition.onend    = () => setIsListening(false);
    recognition.onerror  = (e: any) => {
      setIsListening(false);
      onError?.(e.error);
    };
    recognition.onresult = (e: any) => {
      const transcript = e.results[0][0].transcript;
      onResult(transcript);
    };

    recognitionRef.current = recognition;
    recognition.start();
  };

  const stopListening = () => {
    recognitionRef.current?.stop();
    setIsListening(false);
  };

  return { isListening, startListening, stopListening };
}
```

### 5.7 `pages/Translate/TextToSign.tsx` — Trang dịch Text → Ký hiệu

```typescript
import { useState } from 'react';
import { Mic, MicOff, ArrowRight, RotateCcw } from 'lucide-react';
import PosePlayer, { PoseData } from '../../components/PosePlayer';
import { useSpeechInput } from '../../hooks/useSpeechInput.ts';
import api from '../../services/api';

const SIGN_LANGUAGES = [
  { code: 'ase', label: 'ASL (Mỹ)' },
  { code: 'bfi', label: 'BSL (Anh)' },
  { code: 'sgg', label: 'Swiss German SL' },
];

export default function TextToSign() {
  const [text, setText]         = useState('');
  const [signedLang, setLang]   = useState('ase');
  const [poseData, setPoseData] = useState<PoseData | null>(null);
  const [loading, setLoading]   = useState(false);
  const [error, setError]       = useState('');
  const [fromCache, setFromCache] = useState(false);

  const { isListening, startListening, stopListening } = useSpeechInput({
    lang: 'en-US',
    onResult: (t) => setText(t),
    onError:  (e) => setError(`Lỗi mic: ${e}`),
  });

  const handleTranslate = async () => {
    if (!text.trim() || loading) return;
    setLoading(true);
    setError('');
    setPoseData(null);

    try {
      const res = await api.post('/api/translate/text-to-pose', {
        text: text.trim(),
        spokenLang: 'en',
        signedLang,
      });
      setPoseData(res.data.poseData);
      setFromCache(res.data.fromCache ?? false);
    } catch (e: any) {
      const msg = e.response?.data?.message || e.message;
      if (msg?.includes('khởi động')) {
        setError('⏳ AI service đang khởi động (cold start), thử lại sau 30 giây...');
      } else {
        setError(`Lỗi: ${msg}`);
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="space-y-4">
      {/* Input panel */}
      <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-4">
        <textarea
          value={text}
          onChange={(e) => setText(e.target.value)}
          onKeyDown={(e) => e.key === 'Enter' && !e.shiftKey && handleTranslate()}
          placeholder="Nhập văn bản hoặc nhấn 🎤 để nói..."
          className="w-full h-28 resize-none text-lg outline-none text-gray-800 placeholder-gray-400"
          maxLength={200}
        />
        <div className="flex items-center justify-between pt-3 border-t border-gray-100">
          <div className="flex items-center gap-2">
            {/* Microphone */}
            <button
              onClick={isListening ? stopListening : startListening}
              className={`flex items-center gap-1.5 px-3 py-2 rounded-full text-sm font-medium
                transition-all ${isListening
                  ? 'bg-red-500 text-white shadow-md animate-pulse'
                  : 'bg-gray-100 text-gray-600 hover:bg-gray-200'}`}
            >
              {isListening ? <MicOff size={16} /> : <Mic size={16} />}
              {isListening ? 'Dừng' : 'Nói'}
            </button>

            {/* Language selector */}
            <select
              value={signedLang}
              onChange={(e) => setLang(e.target.value)}
              className="text-sm border border-gray-200 rounded-lg px-3 py-2 bg-white text-gray-700"
            >
              {SIGN_LANGUAGES.map((l) => (
                <option key={l.code} value={l.code}>{l.label}</option>
              ))}
            </select>
          </div>

          {/* Translate button */}
          <button
            onClick={handleTranslate}
            disabled={loading || !text.trim()}
            className="flex items-center gap-2 px-5 py-2 bg-blue-600 text-white
              rounded-full font-medium hover:bg-blue-700 disabled:opacity-40
              disabled:cursor-not-allowed transition-all"
          >
            {loading ? (
              <span className="flex items-center gap-2">
                <span className="w-4 h-4 border-2 border-white border-t-transparent
                  rounded-full animate-spin" />
                Đang dịch...
              </span>
            ) : (
              <><span>Dịch</span><ArrowRight size={16} /></>
            )}
          </button>
        </div>
      </div>

      {/* Error */}
      {error && (
        <div className="bg-amber-50 border border-amber-200 text-amber-800
          px-4 py-3 rounded-xl text-sm">
          {error}
        </div>
      )}

      {/* Pose animation output */}
      {poseData && (
        <div className="rounded-2xl overflow-hidden shadow-lg">
          <div className="px-4 py-2 bg-gray-800 flex items-center justify-between">
            <span className="text-gray-300 text-sm font-medium">Ký hiệu tương ứng</span>
            <div className="flex items-center gap-2">
              {fromCache && (
                <span className="text-xs text-green-400 bg-green-900 px-2 py-0.5 rounded-full">
                  cached
                </span>
              )}
              <button
                onClick={() => setPoseData(null)}
                className="text-gray-400 hover:text-white transition-colors"
              >
                <RotateCcw size={14} />
              </button>
            </div>
          </div>
          <PosePlayer poseData={poseData} />
        </div>
      )}
    </div>
  );
}
```

### 5.8 Setup routing và app structure

**`src/main.tsx`:**
```typescript
import React from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { useAuthStore } from './store/authStore';
import Home from './pages/Home';
import Login from './pages/Auth/Login';
import Register from './pages/Auth/Register';
import TranslatePage from './pages/Translate';
import Profile from './pages/Profile';
import './index.css';

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated());
  return isAuthenticated ? <>{children}</> : <Navigate to="/login" />;
}

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <BrowserRouter>
      <Routes>
        <Route path="/"         element={<Home />} />
        <Route path="/login"    element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/translate" element={
          <ProtectedRoute><TranslatePage /></ProtectedRoute>
        } />
        <Route path="/profile"  element={
          <ProtectedRoute><Profile /></ProtectedRoute>
        } />
      </Routes>
    </BrowserRouter>
  </React.StrictMode>
);
```

**`vite.config.ts`** — Proxy API trong dev:
```typescript
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
});
```

---

## 6. GIAI ĐOẠN 4 — TÍCH HỢP FIREBASE

> **Mục tiêu:** Lưu video ký hiệu, push notification nhắc học  
> **Thời gian:** 2–3 ngày

### 6.1 Tạo Firebase project

1. Vào **console.firebase.google.com** → Create project
2. Bật **Storage** (Spark plan — miễn phí 5GB)
3. Bật **Cloud Messaging** (FCM — miễn phí)
4. Vào Project Settings → Service Accounts → Generate private key → tải về `firebase-service-account.json`
5. **Quan trọng:** KHÔNG commit file này lên git — thêm vào `.gitignore`

### 6.2 Cấu hình Spring Boot

```xml
<!-- backend/pom.xml — thêm dependency -->
<dependency>
    <groupId>com.google.firebase</groupId>
    <artifactId>firebase-admin</artifactId>
    <version>9.2.0</version>
</dependency>
```

```java
// backend/src/main/java/com/signlearn/config/FirebaseConfig.java
@Configuration
public class FirebaseConfig {
    @Value("${firebase.credentials-path}")
    private String credentialsPath;

    @Bean
    public FirebaseApp firebaseApp() throws IOException {
        if (FirebaseApp.getApps().isEmpty()) {
            FileInputStream serviceAccount = new FileInputStream(credentialsPath);
            FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                .setStorageBucket("YOUR_PROJECT_ID.appspot.com")
                .build();
            return FirebaseApp.initializeApp(options);
        }
        return FirebaseApp.getInstance();
    }
}
```

### 6.3 Upload video từ React lên Firebase Storage

```typescript
// frontend/src/services/storageService.ts
import { initializeApp } from 'firebase/app';
import { getStorage, ref, uploadBytesResumable, getDownloadURL } from 'firebase/storage';

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY,
  storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET,
};

const app = initializeApp(firebaseConfig);
const storage = getStorage(app);

export async function uploadSignVideo(
  file: File,
  onProgress?: (percent: number) => void
): Promise<string> {
  const storageRef = ref(storage, `sign-videos/${Date.now()}-${file.name}`);
  const uploadTask = uploadBytesResumable(storageRef, file);

  return new Promise((resolve, reject) => {
    uploadTask.on(
      'state_changed',
      (snapshot) => {
        const progress = (snapshot.bytesTransferred / snapshot.totalBytes) * 100;
        onProgress?.(Math.round(progress));
      },
      reject,
      async () => {
        const url = await getDownloadURL(uploadTask.snapshot.ref);
        resolve(url);
      }
    );
  });
}
```

---

## 7. GIAI ĐOẠN 5 — HOÀN THIỆN & DEPLOY

> **Thời gian:** 3–4 ngày

### 7.1 Deploy Spring Boot lên Railway

```bash
# 1. Tạo Dockerfile cho backend
cat > backend/Dockerfile << 'EOF'
FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN ./mvnw clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
EOF

# 2. Vào railway.app → New Project → Deploy from GitHub
# 3. Add PostgreSQL service trong cùng project (Railway tự tạo DATABASE_URL)
# 4. Set environment variables:
#    SPRING_DATASOURCE_URL = ${{Postgres.DATABASE_URL}}
#    JWT_SECRET = your-secret-here
#    AI_SERVICE_URL = https://YOUR_HF_SPACE_URL
#    FIREBASE_CREDENTIALS_PATH = /app/firebase-service-account.json
```

### 7.2 Deploy React lên Vercel

```bash
cd frontend

# Tạo file .env.production
cat > .env.production << 'EOF'
VITE_API_URL=https://your-backend.railway.app
VITE_FIREBASE_API_KEY=your_key
VITE_FIREBASE_STORAGE_BUCKET=your_bucket.appspot.com
EOF

# Build và deploy
npm run build

# Push lên GitHub → Vercel tự detect và deploy
# Hoặc dùng CLI:
npx vercel --prod
```

### 7.3 Environment variables tổng hợp

| Service | Variable | Giá trị |
|---------|----------|---------|
| Spring Boot | `SPRING_DATASOURCE_URL` | Railway PostgreSQL URL |
| Spring Boot | `JWT_SECRET` | Random string dài 64 ký tự |
| Spring Boot | `AI_SERVICE_URL` | HuggingFace Space URL |
| React | `VITE_API_URL` | Railway backend URL |
| React | `VITE_FIREBASE_API_KEY` | Firebase config |
| HF Space | Không cần env vars | Tất cả baked vào Docker image |

### 7.4 PWA — Cài được trên điện thoại như app

```typescript
// vite.config.ts — thêm PWA plugin
import { VitePWA } from 'vite-plugin-pwa';

export default defineConfig({
  plugins: [
    react(),
    VitePWA({
      registerType: 'autoUpdate',
      manifest: {
        name: 'SignLearn — Học Ký Hiệu',
        short_name: 'SignLearn',
        theme_color: '#2563EB',
        background_color: '#ffffff',
        display: 'standalone',
        icons: [
          { src: '/icon-192.png', sizes: '192x192', type: 'image/png' },
          { src: '/icon-512.png', sizes: '512x512', type: 'image/png' },
        ],
      },
    }),
  ],
});
```

---

## 8. CẤU TRÚC THƯ MỤC HOÀN CHỈNH

```
signlearn/
│
├── docker-compose.yml                 ← Chạy PostgreSQL local khi dev
├── .gitignore
├── README.md
├── plan.md                            ← File này
│
├── ai-service/                        ← Python FastAPI (deploy HuggingFace)
│   ├── Dockerfile
│   ├── app.py                         ← FastAPI endpoints
│   ├── requirements.txt
│   └── lexicons/                      ← ASL lexicon (gitignore, download local)
│
├── backend/                           ← Spring Boot (deploy Railway)
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/signlearn/
│       │   ├── BackendApplication.java
│       │   ├── config/
│       │   │   ├── SecurityConfig.java
│       │   │   ├── JwtConfig.java
│       │   │   ├── JwtAuthFilter.java
│       │   │   ├── RestTemplateConfig.java
│       │   │   └── FirebaseConfig.java
│       │   ├── controller/
│       │   │   ├── AuthController.java
│       │   │   ├── UserController.java
│       │   │   └── TranslationController.java
│       │   ├── service/
│       │   │   ├── AuthService.java
│       │   │   ├── UserService.java
│       │   │   └── TranslationService.java
│       │   ├── repository/
│       │   │   ├── UserRepository.java
│       │   │   └── TranslationCacheRepository.java
│       │   ├── entity/
│       │   │   ├── User.java
│       │   │   └── TranslationCache.java
│       │   └── dto/
│       │       ├── RegisterRequest.java
│       │       ├── LoginRequest.java
│       │       ├── AuthResponse.java
│       │       ├── UserProfileResponse.java
│       │       ├── TextToPoseRequest.java
│       │       └── VideoToTextRequest.java
│       └── resources/
│           └── application.yml
│
└── frontend/                          ← React Vite (deploy Vercel)
    ├── package.json
    ├── vite.config.ts
    ├── tailwind.config.ts
    ├── index.html
    └── src/
        ├── main.tsx
        ├── pages/
        │   ├── Home/index.tsx
        │   ├── Auth/Login.tsx
        │   ├── Auth/Register.tsx
        │   ├── Translate/index.tsx
        │   ├── Translate/TextToSign.tsx
        │   ├── Translate/SignToText.tsx
        │   └── Profile/index.tsx
        ├── components/
        │   ├── PosePlayer/index.tsx
        │   ├── CameraInput/index.tsx
        │   └── Layout/Navbar.tsx
        ├── hooks/
        │   ├── useSpeechInput.ts
        │   └── useSpeechOutput.ts
        ├── services/
        │   ├── api.ts
        │   ├── authService.ts
        │   ├── translateService.ts
        │   └── storageService.ts
        └── store/
            ├── authStore.ts
            └── translateStore.ts
```

---

## 9. CHECKLIST TỔNG

### ✅ Giai đoạn 1 — Python AI Service
- [ ] Cài Python 3.11, tạo venv
- [ ] Cài `pose-format` và `spoken-to-signed-translation`
- [ ] Chạy `text_to_gloss_to_pose` thành công local
- [ ] Kiểm tra `test_output.mp4` có animation ✅ **(ĐÃ XONG)**
- [ ] Viết `app.py` FastAPI với endpoint `/text-to-pose`
- [ ] Test local: `uvicorn app:app --reload` → curl test
- [ ] Viết `Dockerfile`
- [ ] Tạo HuggingFace account + Space (Docker SDK)
- [ ] Push code lên HF Space → Build thành công
- [ ] Test URL public: `curl https://YOUR-SPACE.hf.space/text-to-pose`
- [ ] Lưu URL vào notepad — sẽ dùng cho Spring Boot

### ✅ Giai đoạn 2 — Spring Boot Backend
- [ ] Tạo project tại start.spring.io
- [ ] Cấu hình `application.yml`
- [ ] Chạy PostgreSQL local bằng Docker
- [ ] Tạo entity `User`, test kết nối DB
- [ ] Implement `AuthController` (register + login)
- [ ] Implement `JwtConfig` + `JwtAuthFilter`
- [ ] Implement `SecurityConfig`
- [ ] Test register + login bằng Postman
- [ ] Tạo entity `TranslationCache`
- [ ] Implement `TranslationService` (proxy + cache)
- [ ] Implement `TranslationController`
- [ ] Test `/api/translate/text-to-pose` bằng Postman với JWT
- [ ] Xác nhận cache hoạt động (request 2 nhanh hơn request 1)

### ✅ Giai đoạn 3 — React Frontend
- [ ] Tạo project Vite + React TypeScript
- [ ] Cài Tailwind, Zustand, React Router, Axios
- [ ] Tạo `authStore` Zustand
- [ ] Tạo `api.ts` với interceptors
- [ ] Viết trang Login + Register
- [ ] Test đăng nhập, nhận JWT, lưu vào store
- [ ] Viết `PosePlayer` component (Canvas animation)
- [ ] Test PosePlayer với data giả — xem skeleton render
- [ ] Viết `useSpeechInput` hook
- [ ] Viết trang `TextToSign` hoàn chỉnh
- [ ] Test end-to-end: gõ text → gọi API → thấy animation
- [ ] Test mic: nói → nhận text → dịch → animation
- [ ] Viết trang `SignToText` (upload video)
- [ ] Kiểm tra responsive trên mobile (dùng DevTools)

### ✅ Giai đoạn 4 — Firebase
- [ ] Tạo Firebase project
- [ ] Bật Storage + FCM
- [ ] Download service account JSON
- [ ] Cấu hình Spring Boot Firebase
- [ ] Test upload video lên Storage từ React

### ✅ Giai đoạn 5 — Deploy
- [ ] Tạo `Dockerfile` cho Spring Boot
- [ ] Deploy Spring Boot lên Railway
- [ ] Test API endpoint trên Railway URL
- [ ] Build React (`npm run build`)
- [ ] Deploy React lên Vercel
- [ ] Cập nhật CORS trong Spring Boot với Vercel URL
- [ ] Test toàn bộ flow trên production URL
- [ ] Kiểm tra PWA — cài được trên điện thoại
- [ ] Setup GitHub Actions CI/CD (tự động deploy khi push)

---

## 10. XỬ LÝ SỰ CỐ THƯỜNG GẶP

### ❌ HuggingFace Space timeout (30+ giây)
**Nguyên nhân:** Space bị sleep sau 48h không dùng, cold start chậm.  
**Giải pháp:** Spring Boot bắt `ResourceAccessException` → trả HTTP 503 với message "Đang khởi động, thử lại sau 30 giây". Frontend hiển thị thông báo thân thiện thay vì error.

### ❌ `text_to_gloss_to_pose` không tìm thấy từ trong lexicon
**Nguyên nhân:** Lexicon ASL chưa download hoặc từ không có trong từ điển.  
**Giải pháp:** Dùng `--glosser simple` (lemmatize thay vì lookup). Với tên riêng, dùng fingerspelling API: `https://signwriting-sxie2r74ua-uc.a.run.app/fingerspelling?text=hello&signed_language=ase`

### ❌ CORS error khi React gọi Spring Boot
**Nguyên nhân:** Origin không được whitelist.  
**Giải pháp:** Thêm URL production vào `SecurityConfig.corsConfigurationSource()`.

### ❌ JWT token không hợp lệ
**Nguyên nhân:** Secret key thay đổi hoặc token hết hạn.  
**Giải pháp:** Đảm bảo `JWT_SECRET` không đổi giữa các deploy. React interceptor tự redirect về `/login` khi nhận 401.

### ❌ PostgreSQL connection refused
**Nguyên nhân:** Docker chưa chạy hoặc sai URL.  
**Giải pháp:**
```bash
docker-compose up -d postgres
docker ps  # Kiểm tra container đang chạy
```

### ❌ Pose animation không hiển thị
**Nguyên nhân:** Format JSON từ AI service không khớp với PosePlayer.  
**Giải pháp:** Log `console.log(poseData)` để kiểm tra structure. Đảm bảo `frames[i].keypoints` là `number[][]`.

### ❌ Web Speech API không nhận dạng tiếng Việt
**Nguyên nhân:** Không phải lỗi — các model sign language hiện tại chỉ hỗ trợ tiếng Anh.  
**Giải pháp:** Dùng `lang: 'en-US'` và ASL. Hỗ trợ tiếng Việt (VSL) cần dataset riêng — roadmap tương lai.

---

## TIMELINE TỔNG HỢP

```
Tuần 1:  Setup môi trường + AI Service local test
Tuần 2:  Deploy AI Service lên HuggingFace + Spring Boot Auth
Tuần 3:  Spring Boot Translation API + cache
Tuần 4:  React: Auth pages + PosePlayer component
Tuần 5:  React: TextToSign page hoàn chỉnh + test E2E
Tuần 6:  React: SignToText page + Firebase Storage
Tuần 7:  Deploy tất cả + fix bugs production
Tuần 8:  Polish UI/UX + PWA + test trên mobile
Tuần 9+: Tính năng học (flashcard, bài học) — giai đoạn tiếp theo
```

---

*Cập nhật lần cuối: 02/04/2026*  
*Stack: React (Vite + TypeScript) · Spring Boot 3.2 (Java 17) · PostgreSQL · Firebase · Python FastAPI (HuggingFace Spaces)*  
*License AI repos: MIT (sign-language-processing organization)*
