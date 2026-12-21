# 오빵도 | 지역 빵집에서 서울역까지

지역 빵집의 빵을 원하는 배송 회차에 예약하고 서울역에서 QR로 수령하는 웹 서비스입니다. 고객은 결제한 주문이 어디까지 왔는지 확인하고, 관리자는 같은 회차의 주문을 함께 처리한 뒤 현장에서 한 건씩 수령을 확인합니다.

[설계·구현 산출물 PDF](docs/OBBangDo.pdf) · [개인 트러블슈팅 11건](docs/troubleshooting-d.md) · [C+D 통합 사례 4건](docs/troubleshooting-cd.md)

## 주문 한 건이 고객에게 전달되기까지

1. 고객이 빵집과 상품, 배송 회차를 선택하고 장바구니에서 주문합니다.
2. 결제 후 관리자가 회차를 확정하고 준비 완료와 출발을 기록합니다. 고객은 주문 상세에서 상태 이력을 확인합니다.
3. 주문이 픽업 대기 상태가 되면 고객이 QR을 발급받습니다. 관리자가 QR을 스캔하면 서버가 주문과 토큰을 확인하고 수령 완료를 기록합니다.

[기본 주문 흐름](src/main/java/com/project/bbang/enums/OrderStatus.java)  
`PENDING_PAYMENT` → `RECEIVED` → `CONFIRMED` → `READY` → `DEPARTED` → `WAITING_PICKUP` → `PICKED_UP`

취소와 미수령은 각각 `CANCELED`, `NOT_PICKED_UP`으로 구분합니다.

## 4인 팀 역할

| 담당 | 구현 범위 |
| --- | --- |
| A · 상품 | 빵집·상품·카테고리, 배송 회차 생성과 마감 |
| B · 회원 | 회원가입·로그인, 포인트, 관리자 인증과 공통 화면 |
| C · 결제 | 장바구니, 주문서, 결제와 환불 |
| **D · 이수인** | **주문 상세·이력·취소, 회차별 배송 관리, QR 발급·수령 인증 및 결과 복구** |

## 이수인이 맡은 문제와 해결 과정

| 현장에서 생길 수 있는 문제 | 구현 방식 | 관련 코드 |
| --- | --- | --- |
| 두 관리자가 같은 QR을 동시에 스캔하면 어떻게 될까? | 주문을 먼저 잠그고 토큰을 잠근 뒤 사용 여부를 다시 검사합니다. 토큰 사용과 주문 상태 변경, 이력 저장을 한 트랜잭션에서 처리합니다. | [PickupTokenService](src/main/java/com/project/bbang/service/partD/PickupTokenService.java) |
| 수령 처리 직후 네트워크가 끊기면 다시 스캔해야 할까? | 검증 요청을 반복하기 전에 복구 API에서 주문 상태, 토큰 사용 여부, 수령 이력을 대조합니다. | [관리자 검증·복구 API](src/main/java/com/project/bbang/controller/partD/AdminPickupTokenController.java) |
| 한 회차에 여러 주문이 몰리면 어떻게 처리할까? | 회차별 배송 진행 상황을 모아 보고 현장에서는 연속 스캔으로 고객별 수령을 확인합니다. | [배송 관리 화면](frontend/src/part-d/AdminShippingContainer.jsx) · [QR 스캐너](frontend/src/part-d/QrScanner.jsx) |

C파트와 통합할 때는 결제한 주문이 배송 관리와 QR 수령에서도 같은 주문으로 조회되도록 주문 모델과 조회 경로를 맞췄습니다. [컴파일 오류 27건부터 수령 결과 확인까지](docs/troubleshooting-cd.md)에 통합 과정을 정리했습니다.

## 로컬 실행

백엔드는 Java 17, Spring Boot 4.2, Spring Data JPA, MySQL을 사용합니다. 프론트엔드는 React 19, Vite 8, Axios, ZXing, 토스페이먼츠 SDK로 구성했습니다. JDK 17, MySQL 8, Node.js 22.12 이상과 npm을 준비합니다.

### 1. 데이터베이스와 환경 설정

MySQL에서 개발용 데이터베이스를 만듭니다. 기본 설정은 로컬 3306 포트이며 시작할 때 JPA가 테이블을 갱신합니다.

```sql
CREATE DATABASE IF NOT EXISTS OBBangDo CHARACTER SET utf8mb4;
```

저장소 최상위에 `secret.properties`를 만들고 아래 값을 본인의 개발 환경에 맞게 채웁니다. 관리자 계정은 서버 시작 시 초기화됩니다.

```properties
DB_USERNAME=root
DB_PASSWORD=
ADMIN_EMAIL=
ADMIN_PASSWORD=
TOSS_SECRET_KEY=
```

[frontend/.env.example](frontend/.env.example)을 `frontend/.env.local`로 복사합니다. 결제를 테스트하려면 `VITE_TOSS_CLIENT_KEY`에 테스트 클라이언트 키를 입력하고, 같은 상점의 테스트 시크릿 키는 서버 설정에만 넣습니다.

### 2. 서버와 화면 실행

저장소 최상위에서 터미널 두 개를 엽니다.

```powershell
# 터미널 1 · Windows
.\gradlew.bat bootRun
```

macOS와 Linux에서는 `./gradlew bootRun`을 사용합니다.

```sh
# 터미널 2
cd frontend
npm ci
npm run dev
```

Vite가 출력하는 주소로 접속합니다. 기본 주소는 http://localhost:5173 이며, `/api` 요청은 8080 포트의 백엔드로 전달됩니다.

### 3. 동작 확인

빈 DB에서는 먼저 카테고리, 빵집, 상품과 주문 가능한 회차를 등록합니다. 카테고리는 `POST /api/categories`에 JSON `{"name":"식빵"}`을 보내 생성할 수 있습니다. 고객과 관리자 세션을 별도 브라우저로 분리하면 주문부터 수령까지 양쪽 화면을 비교하기 편합니다.

- 고객 주문 후 관리자가 회차 상태를 변경했을 때 주문 상세에 변경 이력이 나타나는지 확인합니다.
- 픽업 대기 주문의 QR을 스캔한 뒤 같은 QR을 다시 제출해도 수령 이력이 한 번만 남는지 확인합니다.
- 프론트엔드 검사는 `frontend`에서 `npm run lint`와 `npm run build`로 실행합니다.

## 자료와 검증 범위

이 저장소는 2026년 12월 19일자 팀 통합 소스를 기준으로 합니다. [프로젝트 산출물](docs/OBBangDo.pdf)에는 기획, 역할 분담, 일정, 요구사항, 유스케이스, 와이어프레임, ERD, 기능 구현도와 유지보수 방안이 들어 있습니다.

[기존 개발 기록](https://github.com/leesuwinner/obbangdo-troubleshooting)의 테스트 수치는 각 개발 단계에서 확인한 결과입니다. 이 통합본의 `src/test`에는 기본 테스트만 포함되어 있어 당시의 전체 회귀 테스트를 그대로 재실행할 수 없습니다.
