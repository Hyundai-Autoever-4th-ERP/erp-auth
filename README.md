# ERP Auth

## 로그인과 사용자 관리

사번으로 `POST /api/auth/login`을 호출한 뒤 Access 토큰을 Bearer로 전달해 `GET /api/users/me`에서 본인 사번·역할·소속을 확인합니다. 사용자 등록은 `POST /api/users`, 본인 비밀번호 변경은 `PATCH /api/users/me/password`입니다.

갱신 토큰은 SHA-256 해시로 Redis에 저장합니다. `POST /api/auth/refresh`가 성공하면 새로 발급된 토큰 쌍으로 교체하세요. 여러 요청이 동시에 만료되면 갱신 요청을 하나로 모으세요. 이전 갱신 토큰을 다시 사용하면 저장된 세션이 삭제될 수 있습니다. 로그아웃은 `POST /api/auth/logout`입니다.

[개발 서버 명세](https://cog-erp.duckdns.org/docs/auth) · [통합 Swagger](https://cog-erp.duckdns.org/swagger-ui/index.html)

## 로컬 실행

JDK 25와 Docker가 필요합니다. 클론한 저장소에서 커밋 훅을 한 번 설정하세요.

```sh
git config --local core.hooksPath .githooks
```

로컬 PostgreSQL과 Redis를 실행합니다. 앱을 시작하기 전에 환경변수 `JWT_SECRET`에 로컬 서명 키를 설정하세요. Gateway와 연동할 때 두 프로세스에서 같은 키를 사용합니다.

```sh
docker compose up -d
./gradlew bootRun
```

IntelliJ에서는 프로젝트 SDK와 Gradle JVM을 25로 설정하고 `AuthApplication`을 실행합니다. Windows 터미널에서는 `.\gradlew.bat bootRun`을 사용합니다.

- 상태 확인 [Actuator Health](http://localhost:8081/actuator/health)
- API 문서 [Swagger UI](http://localhost:8081/swagger-ui/index.html)
- 테스트는 로컬 DB를 실행한 상태에서 `./gradlew test`로 확인합니다.

## 로컬 DB 접속

| 접속 항목 | 값 |
| --- | --- |
| 주소 | `localhost:15431` |
| 데이터베이스 | `auth_db` |
| 사용자 | `auth_app` |
| 로컬 비밀번호 | `auth_local` |

`docker compose down`으로 종료해도 데이터는 볼륨에 남습니다.

처음 DB를 만들면 `users` 테이블에 사용자 8명이 들어갑니다. 기존 로컬 DB는 앱을 실행하면 누락된 마스터가 추가됩니다.

## 사용자 이메일

로그인 식별자는 사번이다. 사용자 정보와 로그인 응답에서 이메일이 비어 있을 수 있다.

원본 사용자 8명에게는 이메일이 없어 `users.email`은 NULL을 허용한다. 새 로컬 DB는 초기화 시 컬럼을 만들고, 기존 DB는 앱 재시작 시 같은 컬럼을 추가한다.
