# 오빵도 🥐

**지역 빵집의 빵을 KTX 배송 회차에 맞춰 주문하고, 당일 서울역에서 QR로 수령하는 웹 서비스**

빵을 사러 다른 도시까지 왕복하는 고객과 서울에 분점을 내기 어려운 지역 빵집을 연결합니다. 고객은 출발 회차를 보고 주문하고, 빵집은 회차별 주문량을 확인해 빵을 준비합니다. 서울역에서는 관리자가 한 사람씩 QR을 확인해 주문을 인계합니다.

**개발 기간** 2026.11.27 ~ 2026.12.20　·　**발표** 2026.12.21　·　**인원** 4명　·　**내 역할** 이수인, 주문 상태·배송·QR 수령

> 가상의 제휴 빵집과 토스페이먼츠 테스트 결제를 사용하는 교육용 팀 프로젝트입니다. KTX 운송 과정은 관리자가 배송 상태를 변경하는 방식으로 구현했습니다.

[기획·설계 산출물 PDF](docs/OBBangDo.pdf) · [개인 트러블슈팅 11건](docs/troubleshooting-d.md) · [팀 통합 기록 4건](docs/troubleshooting-cd.md)

[주요 기능](#주요-기능) · [팀 구성](#팀-구성) · [기술 스택](#기술-스택) · [시스템 구조](#시스템-구조) · [주문과 수령 설계](#주문과-수령-설계) · [주요 API](#주요-api) · [실행 방법](#실행-방법) · [검증과 개선 과제](#검증과-개선-과제)

## 주요 기능

| 단계 | 고객 화면 | 관리자 화면 |
| --- | --- | --- |
| 회원 | 회원가입·로그인, 내 정보 수정, 포인트 내역 조회 | 회원 조회와 포인트 조정 |
| 상품 탐색 | 제휴 빵집, 카테고리, 인기 상품, 상품 상세 조회 | 빵집·상품 등록 및 수정, 품절 처리 |
| 회차 선택 | 출발 시간과 마감 현황 확인, 주문서에서 회차 선택 | 판매 회차 생성, 수량과 마감 관리 |
| 주문·결제 | 장바구니 수량 변경, 포인트 사용, 테스트 결제 | 주문과 결제 조회, 취소·환불 처리 |
| 배송 | 주문 상세에서 진행 상태와 변경 이력 조회 | 개별 주문 처리, 회차별 출발·픽업 대기 전환 |
| 서울역 픽업 | 픽업 대기 주문의 QR 제시, 수령 결과 확인 | QR 연속 스캔, 수동 확인, 응답 유실 시 결과 조회 |

**화면을 따라가려면** [산출물 PDF](docs/OBBangDo.pdf) 10쪽에서 고객 주문 과정을, 11쪽에서 고객과 관리자가 함께 사용하는 픽업 화면을 볼 수 있습니다.

## 팀 구성

기능별로 데이터 모델부터 API, 고객 화면과 관리자 화면까지 나누어 개발했습니다.

| 담당자 | 역할 | 담당 범위 |
| --- | --- | --- |
| 이동현 · A | 팀장, 상품·판매 회차 | 빵집·카테고리·상품, 인기 상품 집계, 판매 회차 생성과 마감 |
| 조백 · B | 회원·공통 | 회원 인증, 관리자 권한, 포인트, 공통 레이아웃과 환경 설정 |
| 이홍직 · C | 주문·결제 | 장바구니, 주문서, 토스페이먼츠 결제·취소·환불 |
| **이수인 · D** | **주문 상태·배송·수령** | **주문 조회와 상태 이력, 배송 회차 일괄 변경, QR 발급·검증·결과 복구** |

**C와 D의 통합** — 결제가 끝난 주문이 배송 목록에 나타나고, 현장에서 수령한 결과가 고객 화면에도 반영돼야 했습니다. 이홍직·이수인이 먼저 주문 모델과 조회 경로를 맞춘 뒤 전체 팀에 전달했습니다. [통합 과정과 확인 항목](docs/troubleshooting-cd.md)

## 기술 스택

| 구분 | 사용 기술 | 적용 범위 |
| --- | --- | --- |
| 프론트엔드 | React 19, JavaScript, Vite 8, Axios | 화면 구성, API 요청, 개발 서버 프록시 |
| 백엔드 | Java 17, Spring Boot 4.2, Spring MVC, Spring Data JPA | 세션 인증, 주문 처리, 트랜잭션과 데이터 접근 |
| 데이터베이스 | MySQL 8 | 회원·상품·회차·결제·수령 이력 저장 |
| 결제·QR | Toss Payments SDK, ZXing | 테스트 결제 위젯, QR 이미지 생성과 카메라 인식 |
| 빌드·검증 | Gradle Wrapper, npm, ESLint, JUnit | 서버 빌드, 프론트엔드 정적 검사, 테스트 실행 |

버전과 의존성은 [build.gradle](build.gradle)과 [package.json](frontend/package.json)에서 확인할 수 있습니다.

## 시스템 구조

```mermaid
flowchart TD
    U[고객 화면] --> R[React]
    A[관리자 화면] --> R
    R -->|세션 쿠키와 API 요청| C[Spring MVC Controller]
    C --> S[Service]
    S --> J[Spring Data JPA]
    J --> DB[(MySQL)]
    R -->|결제 위젯| T[토스페이먼츠 테스트 환경]
    S -->|결제 승인 및 취소| T
```

개발 중에는 Vite가 `/api` 요청을 Spring Boot로 전달합니다. [bootJar 작업](build.gradle)은 프론트엔드를 빌드한 뒤 결과물을 JAR 내부의 정적 리소스에 포함합니다.

### 코드 위치

| 경로 | 내용 |
| --- | --- |
| [frontend/src/App.jsx](frontend/src/App.jsx) | URL별 고객·관리자 화면 연결 |
| [frontend/src/pages](frontend/src/pages) | 메인, 상품, 회원, 관리 화면 |
| [frontend/src/c-order](frontend/src/c-order) | 장바구니, 주문서, 결제와 주문 관리 |
| [frontend/src/part-d](frontend/src/part-d) | 주문 조회, 배송 관리, QR 스캐너와 알림 |
| [com/Portfolio/OBBangDo](src/main/java/com/Portfolio/OBBangDo) | 애플리케이션 시작점, 회원·인증과 공통 설정 |
| [com/project/bbang](src/main/java/com/project/bbang) | 상품·회차·결제·배송 도메인의 컨트롤러, 서비스, 엔티티와 저장소 |
| [docs](docs) | 설계 산출물과 개발 단계별 문제 해결 기록 |

### 데이터 모델

판매 회차는 **언제까지 어떤 상품을 얼마나 주문받을지** 관리합니다. 배송 관리는 **같은 회차에 속한 주문을 어디까지 운송했는지** 추적합니다. 판매 마감과 배송 출발을 구분해 처리합니다.

- [Orders](src/main/java/com/project/bbang/entity/partC/Orders.java)는 주문번호와 현재 상태, 금액을 저장합니다. 회원과 배송 회차는 각각 `userId`, `deliveryRoundId` 값으로 참조합니다.
- [OrderStatusHistory](src/main/java/com/project/bbang/entity/partD/OrderStatusHistory.java)는 변경 전후 상태, 처리 주체, 시각과 사유를 남깁니다.
- [PickupToken](src/main/java/com/project/bbang/entity/partD/PickupToken.java)은 주문별 QR의 발급·만료·사용 시각을 관리합니다.

전체 ERD는 [산출물 PDF](docs/OBBangDo.pdf) 12~13쪽에 있습니다. 엔티티 연관관계와 ID를 이용한 논리적 참조를 구분해 표시했습니다.

## 주문과 수령 설계

### 주문 상태는 언제 바뀌는가

| 단계 | 주문 상태 | 처리 기준 |
| --- | --- | --- |
| 주문 생성과 결제 | `PENDING_PAYMENT` → `RECEIVED` | 결제 대기 주문을 승인 후 접수 |
| 준비 | `CONFIRMED` → `READY` | 회차 확정 후 빵집 준비 완료 |
| 운송 | `DEPARTED` → `WAITING_PICKUP` | 서울로 출발한 뒤 현장 인계 준비 완료 |
| 수령 | `PICKED_UP` | 관리자 QR 검증 성공 |
| 예외 | `CANCELED`, `NOT_PICKED_UP` | 주문 취소와 픽업 기한 내 미수령을 별도로 기록 |

[주문 상태 정의](src/main/java/com/project/bbang/enums/OrderStatus.java) · [배송 상태 변경 로직](src/main/java/com/project/bbang/service/partD/ShippingOrderService.java)

### 같은 QR을 두 단말에서 동시에 읽으면

카메라에서 연속 인식을 막아도 다른 단말의 요청은 들어올 수 있습니다. [수령 서비스](src/main/java/com/project/bbang/service/partD/PickupTokenService.java)는 서버에서 다음 순서로 처리합니다.

1. 고객이 본인의 픽업 대기 주문에서 QR을 요청하면 유효한 미사용 토큰을 재사용합니다. 새 토큰의 만료 시각은 회차의 픽업 마감 시각입니다.
2. 관리자가 QR을 스캔하면 서버가 **주문 → 토큰** 순서로 비관적 락을 획득합니다.
3. 락을 획득한 뒤 주문 상태와 토큰의 사용·만료 여부를 다시 검사합니다. 앞선 요청에서 이미 사용한 토큰은 거부합니다.
4. 토큰 사용, 수령 완료 전환, 이력 저장을 한 트랜잭션에서 처리합니다. 저장 도중 예외가 발생하면 함께 롤백합니다.

### 수령은 끝났는데 응답이 끊기면

관리자가 같은 주문을 다시 처리하기 전에 기존 결과를 확인할 수 있도록 조회 API를 분리했습니다. [결과 복구 로직](src/main/java/com/project/bbang/service/partD/PickupTokenService.java)은 주문이 수령 완료이고, 토큰 사용 시각이 있으며, 수령 완료 이력이 정확히 한 건인지 대조합니다. [배송 화면](frontend/src/part-d/AdminShippingContainer.jsx)에서는 수령 결과와 회차 목록 새로고침을 나누어 처리합니다.

## 주요 API

모든 경로는 `/api` 기준입니다. 주문번호와 회차 ID는 실제 데이터로 바꿔 사용합니다.

| 기능 | 메서드 | 경로 |
| --- | --- | --- |
| 로그인 / 현재 사용자 | POST / GET | `/login` / `/me` |
| 상품 / 판매 회차 조회 | GET | `/products` / `/rounds` |
| 장바구니 추가 | POST | `/cart/items` |
| 주문 생성 / 내 주문 조회 | POST / GET | `/orders` |
| 결제 승인 | POST | `/payments/confirm` |
| 주문 취소 | POST | `/orders/{orderNo}/cancel` |
| 배송 정보 / 상태 이력 | GET | `/orders/{orderNumber}/shipping` / `/orders/{orderNumber}/history` |
| 픽업 QR 이미지 발급 | POST | `/orders/{orderNumber}/pickup-qr` |
| 관리자 배송 회차 조회 | GET | `/admin/shipping/rounds` |
| 배송 회차 상태 변경 | PATCH | `/delivery-rounds/{deliveryRoundId}/status` |
| QR 수령 처리 / 결과 복구 | POST | `/admin/pickup/verify` / `/admin/pickup/recovery` |

## 실행 방법

JDK 17, MySQL 8, Node.js 22.12 이상과 npm을 준비합니다. 아래 명령은 Windows PowerShell 기준입니다.

### 1. 저장소 복제와 DB 생성

```powershell
git clone https://github.com/leesuwinner/OBBangDo.git
cd OBBangDo
```

MySQL에서 개발용 데이터베이스를 생성합니다.

```sql
CREATE DATABASE IF NOT EXISTS OBBangDo CHARACTER SET utf8mb4;
```

[기본 설정](src/main/resources/application.properties)은 `localhost:3306/OBBangDo`에 연결합니다. JPA가 시작 시 테이블을 갱신하므로 별도의 개발용 DB를 사용하세요.

### 2. 서버와 결제 설정

`build.gradle`과 같은 위치에 `secret.properties`를 만들고 빈 값을 채웁니다.

```properties
DB_USERNAME=root
DB_PASSWORD=
ADMIN_EMAIL=
ADMIN_PASSWORD=
TOSS_SECRET_KEY=
```

- DB 주소가 다르면 `DB_URL`에 JDBC 연결 주소를 지정합니다.
- [관리자 초기화 코드](src/main/java/com/Portfolio/OBBangDo/config/AdminInitializer.java)는 이메일과 비밀번호가 모두 있고 해당 이메일이 등록되지 않았을 때만 관리자를 생성합니다. 기존 회원의 권한이나 비밀번호는 변경하지 않습니다.
- [프론트엔드 설정 예시](frontend/.env.example)를 `frontend/.env.local`로 복사하고 `VITE_TOSS_CLIENT_KEY`에 테스트 결제 위젯의 클라이언트 키를 넣습니다. 같은 상점의 시크릿 키는 서버의 `TOSS_SECRET_KEY`에만 넣습니다.

### 3. 서버 실행

```powershell
.\gradlew.bat bootRun
```

macOS와 Linux에서는 `./gradlew bootRun`을 사용합니다. 서버 기본 포트는 8080입니다.

### 4. 프론트엔드 실행

저장소 최상위에서 두 번째 터미널을 엽니다.

```powershell
cd frontend
npm ci
npm run dev
```

Vite가 출력한 주소로 접속합니다. 기본값은 [localhost:5173](http://localhost:5173)입니다.

### 5. 첫 주문부터 수령까지 확인

1. 관리자로 로그인해 카테고리, 빵집, 상품과 주문 가능한 판매 회차를 준비합니다. 카테고리 생성 요청은 `POST /api/categories`이며 본문 예시는 `{"name":"식빵"}`입니다.
2. 별도 브라우저에서 일반 회원으로 가입합니다. `/catalog`에서 상품을 담고 `/cart`에서 회차를 선택해 테스트 결제합니다.
3. 고객의 `/orders`와 관리자의 `/admin/orders`에서 동일한 주문번호를 확인합니다.
4. 준비가 끝난 주문을 `/admin/shipping`에서 출발, 픽업 대기 순으로 진행합니다.
5. 고객이 발급한 QR을 관리자 화면에서 스캔합니다. 수령 완료 후 같은 QR을 다시 제출해도 수령 이력이 한 건인지 확인합니다.

<details>
<summary>실행 중 문제가 생겼을 때</summary>

| 증상 | 먼저 확인할 내용 |
| --- | --- |
| Gradle이 `bootRun FAILED`로 종료됨 | 마지막 종료 코드 위의 `Caused by`를 확인합니다. DB 연결 오류라면 MySQL 실행 여부, DB 이름, 계정과 설정 파일 위치를 대조합니다. |
| 관리자 계정이 생기지 않음 | 관리자 설정 두 값과 해당 이메일의 기존 가입 여부를 확인합니다. |
| 화면은 뜨지만 API 연결 실패 | 백엔드 8080 포트와 [Vite 프록시](frontend/vite.config.js)의 대상 주소를 확인합니다. |
| 배송 관리 API가 401 또는 403을 반환함 | 401이면 로그인 세션을, 403이면 현재 사용자의 관리자 권한을 확인합니다. |
| QR이 발급되지 않음 | 로그인한 회원의 주문인지, 픽업 대기 상태인지, 수령 기한이 남았는지 확인합니다. |

</details>

## 검증과 개선 과제

### 개발 과정에서 확인한 결과

| 단계 | 당시 결과 | 상세 기록 |
| --- | --- | --- |
| D파트 단독 개발 | 복구 API 추가 전 회귀 테스트 83/83 통과 | [동시 요청·롤백·토큰 재사용](docs/troubleshooting-d.md) |
| 결과 복구 API 추가 후 | 관리자 수령 테스트 21/21 통과 | [응답 유실과 결과 확인](docs/troubleshooting-d.md) |
| C+D 통합 | 통합 작업 기록 기준 백엔드 13/13, 브라우저 자동 수령 2/2 통과 | [컴파일 오류·JPQL·주문 모델 통합](docs/troubleshooting-cd.md) |

각 수치는 서로 다른 개발 단계에서 기록했습니다. **12월 19일자 통합 소스에는 [Spring 컨텍스트 로딩 테스트](src/test/java/com/Portfolio/OBBangDo/ObBangDoApplicationTests.java)만 포함되어 있습니다.** 현재 저장소에서 아래 명령을 실행하면 포함된 테스트와 빌드를 확인할 수 있습니다.

```powershell
.\gradlew.bat test
.\gradlew.bat bootJar
cd frontend
npm run lint
```

### 다음 개선 과제

- **회귀 테스트 복원** — 같은 QR의 동시 요청, 이력 저장 실패, 수령 응답 유실 시나리오를 통합 소스의 테스트에 포함합니다.
- **시연 데이터 준비** — 빈 DB에서도 상품부터 회차까지 같은 조건으로 재현할 수 있도록 개발용 초기 데이터를 분리합니다.
- **자동 검증** — 변경 사항을 합치기 전에 서버 테스트, 프론트엔드 정적 검사와 빌드를 함께 실행하도록 구성합니다.

## 프로젝트 문서

| [산출물 PDF](docs/OBBangDo.pdf) | 내용 |
| --- | --- |
| 1~6쪽 | 기획 배경, 기능 범위, 역할 분담, WBS와 일정 |
| 7~9쪽 | 요구사항 정의서, 수용 기준, 유스케이스 다이어그램 |
| 10~11쪽 | 고객 주문과 관리자 배송·픽업 와이어프레임 |
| 12~13쪽 | 상품·회차·장바구니 및 주문·결제·픽업 ERD |
| 14~15쪽 | 기능 구현도, 유지보수와 회귀 테스트 기준 |

[이수인 GitHub](https://github.com/leesuwinner) · [오빵도 트러블슈팅 원본 저장소](https://github.com/leesuwinner/obbangdo-troubleshooting)
