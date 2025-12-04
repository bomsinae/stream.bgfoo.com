# Cloudflare Stream Backend (Java + Spring Boot)

JDK 17 기반 Spring Boot 3.x로 구현된 Cloudflare Stream API 백엔드

## 요구사항

- JDK 17 이상 (javac 컴파일러 포함)
- Gradle 8.5+ (wrapper로 포함됨)

### JDK 17 설치

Ubuntu/Debian:
```bash
# 패키지 목록 업데이트
sudo apt update

# JDK 17 설치 (JRE가 아닌 JDK - javac 포함)
sudo apt install -y openjdk-17-jdk

# 설치 확인
java -version   # openjdk version "17.0.17" 이상
javac -version  # javac 17.0.17 이상
```

macOS:
```bash
brew install openjdk@17
```

Windows:
- [AdoptiumOpenJDK 17](https://adoptium.net/) 다운로드 및 설치

## 빌드 및 실행

### 사전 준비: Gradle Wrapper 확인

Gradle wrapper JAR 파일이 있는지 확인:
```bash
ls -la gradle/wrapper/gradle-wrapper.jar
```

**파일이 없는 경우** (오류: `Could not find or load main class org.gradle.wrapper.GradleWrapperMain`):
```bash
# Gradle wrapper JAR 다운로드 (Gradle 8.5)
curl -L -o gradle/wrapper/gradle-wrapper.jar \
  https://github.com/gradle/gradle/raw/v8.5.0/gradle/wrapper/gradle-wrapper.jar

# 실행 권한 확인
chmod +x gradlew
```

### 개발 모드
```bash
# 루트 디렉토리의 .env 파일 설정 필요
cd backend-java
./gradlew bootRun
```

### 프로덕션 빌드
```bash
./gradlew clean build
java -jar build/libs/stream-backend.jar
```

### 스크립트 사용 (권장)
```bash
# 루트 디렉토리에서
./start-backend-java.sh start   # 시작
./start-backend-java.sh stop    # 중지
./start-backend-java.sh restart # 재시작
./start-backend-java.sh status  # 상태 확인
./start-backend-java.sh logs    # 로그 보기
```

## API 엔드포인트

- `POST /api/get-tus-url` - TUS 업로드 URL 발급
- `GET /api/videos` - 비디오 목록 조회
- `POST /webhook/stream` - Cloudflare Webhook 수신

## 환경 변수

루트 디렉토리의 `.env` 파일 사용:
```
CLOUDFLARE_ACCOUNT_ID=your_account_id
CLOUDFLARE_API_TOKEN=your_api_token
CF_STREAM_WEBHOOK_SECRET=your_webhook_secret
```

## 기술 스택

- **언어/프레임워크**: Java 17 + Spring Boot 3.2.0
- **빌드 도구**: Gradle 8.5
- **HTTP 클라이언트**: Spring WebFlux WebClient (reactive)
- **보안**: javax.crypto (HMAC SHA-256)
- **JSON 처리**: Jackson
- **코드 간소화**: Lombok
- **서버**: Embedded Tomcat (port 5000, localhost only)

## 디렉토리 구조

```
backend-java/
├── src/main/java/com/bgfoo/stream/
│   ├── StreamBackendApplication.java  # 메인 클래스
│   ├── config/                         # 설정 (CORS, Properties)
│   ├── controller/                     # REST API 컨트롤러
│   ├── service/                        # 비즈니스 로직
│   └── dto/                            # 데이터 전송 객체
├── src/main/resources/
│   └── application.yml                 # Spring Boot 설정
├── build.gradle                        # 빌드 설정
├── gradlew                             # Gradle wrapper
└── gradle/wrapper/
    ├── gradle-wrapper.jar              # Gradle wrapper 실행 파일 (필수)
    └── gradle-wrapper.properties       # Gradle 버전 설정
```

## 주요 구현 내용

### 1. CORS 설정 (`CorsConfig.java`)

- `CorsFilter` 빈을 직접 생성하여 CORS 정책 관리
- 모든 origin 허용: `addAllowedOriginPattern("*")`
- `allowCredentials(false)` 설정으로 단순화
- API 엔드포인트: `Location` 헤더 노출 설정
- Webhook 엔드포인트: 모든 origin 허용 (Cloudflare에서 호출)

### 2. Cloudflare API 연동 (`CloudflareService.java`)

- Spring WebFlux의 `WebClient` 사용 (비동기 HTTP 클라이언트)
- TUS 업로드 URL 생성 시 `Location` 헤더 추출
- 비디오 목록 조회 시 JSON 응답 파싱

### 3. Webhook 검증 (`WebhookService.java`)

- HMAC SHA-256 서명 검증으로 Cloudflare 요청 인증
- `javax.crypto` 패키지 사용
- Webhook signature 헤더 파싱 및 검증

### 4. 환경 변수 로딩

- `@ConfigurationProperties` 사용 (`CloudflareProperties.java`)
- 루트 디렉토리의 `.env` 파일 자동 로드
- `application.yml`에서 `${CLOUDFLARE_ACCOUNT_ID}` 형식으로 참조

## 트러블슈팅

### 1. JDK가 설치되지 않은 경우

**증상**:
```
Command 'java' not found
```

**해결**:
```bash
sudo apt update
sudo apt install -y openjdk-17-jdk
java -version  # 확인
```

### 2. Gradle wrapper JAR 누락

**증상**:
```
Error: Could not find or load main class org.gradle.wrapper.GradleWrapperMain
Caused by: java.lang.ClassNotFoundException: org.gradle.wrapper.GradleWrapperMain
```

**해결**:
```bash
curl -L -o gradle/wrapper/gradle-wrapper.jar \
  https://github.com/gradle/gradle/raw/v8.5.0/gradle/wrapper/gradle-wrapper.jar
chmod +x gradlew
```

### 3. CORS 설정 오류

**증상 1**: 파일 업로드 시 `Invalid CORS request` 또는 403 Forbidden 오류

**원인**: 
- `allowCredentials(true)`와 와일드카드 origin을 함께 사용할 수 없음
- Spring의 `WebMvcConfigurer` 방식이 제대로 동작하지 않는 경우

**해결** (현재 적용됨):
- `CorsFilter` 빈 직접 생성 방식으로 변경
- `allowCredentials(false)` 설정
- `addAllowedOriginPattern("*")` 사용으로 모든 origin 허용
- `Location` 헤더 노출 설정 추가

**증상 2**: 환경 변수 placeholder 오류 (더 이상 발생하지 않음)
```
Could not resolve placeholder 'cors.allowed-origins'
```

**참고**: 현재 구현에서는 환경 변수 없이 코드에서 직접 CORS 설정

### 4. 포트 충돌 (5000번 포트)

**증상**:
```
Web server failed to start. Port 5000 was already in use.
```

**원인**: 다른 프로세스가 5000번 포트 사용 중

**해결**:
```bash
# 포트 사용 중인 프로세스 확인
lsof -i :5000

# 프로세스 종료
kill -9 <PID>

# 또는 백엔드 중지 스크립트 사용
cd ..
./start-backend-java.sh stop
./start-backend-java.sh start
```

### 5. 환경 변수 로드 실패

**증상**:
```
Could not resolve placeholder 'CLOUDFLARE_ACCOUNT_ID'
```

**해결**:
1. 루트 디렉토리에 `.env` 파일 존재 확인
2. `.env` 파일 내용 확인:
   ```bash
   cat ../.env
   ```
3. 필요한 환경 변수 설정:
   ```
   CLOUDFLARE_ACCOUNT_ID=your_account_id
   CLOUDFLARE_API_TOKEN=your_api_token
   CF_STREAM_WEBHOOK_SECRET=your_webhook_secret
   ```

## 개발 참고사항

- Spring Boot 3.x는 Java 17 이상 필수
- WebFlux는 reactive 스택이지만 MVC도 함께 사용 가능
- Lombok 사용으로 boilerplate 코드 감소
- Jackson으로 JSON 자동 직렬화/역직렬화
