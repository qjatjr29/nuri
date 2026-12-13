# Git Workflow & Release Strategy

## 목적

프로젝트의 브랜치 관리, 코드 통합, 릴리스 및 배포 정책을 정의한다.

개발 단계부터 운영 환경까지 일관된 Git Workflow를 유지하고 안정적인 코드 통합과 배포를 보장하는 것을 목표로 한다.

## Branch Strategy

Git Flow를 단순화한 Main-Develop 기반 전략을 사용한다.

### Permanent Branches

| Branch | Description |
| --- | --- |
| main | Production 배포 기준 브랜치 |
| develop | 개발 기능 통합 및 다음 배포 준비 |

`main`은 운영 환경의 기준 브랜치이며 별도의 `prod` 브랜치는 생성하지 않는다.

### Temporary Branches

| Branch | Description |
| --- | --- |
| feature/* | 신규 기능 개발 |
| fix/* | 일반 버그 수정 |
| refactor/* | 코드 구조 개선 |
| docs/* | 문서 수정 |
| test/* | 테스트 추가 및 수정 |
| release/* | 배포 전 안정화 |
| hotfix/* | 운영 긴급 수정 |

작업 브랜치는 `develop` 또는 `main`에서 분기하며 작업 완료 후 Pull Request를 통해 병합한다.

## Development Workflow

일반적인 개발 흐름은 다음과 같다.

1. develop 브랜치에서 작업 브랜치를 생성한다.
2. 기능 개발 및 테스트를 수행한다.
3. 원격 저장소에 Push한다.
4. develop을 대상으로 Pull Request를 생성한다.
5. CI 검증 및 코드 리뷰를 수행한다.
6. 검증 완료 후 develop에 Merge한다.

기본 흐름: `feature/* → develop`

## Release Workflow

배포 시점에 develop의 변경사항을 main에 반영한다.

작은 변경은 직접 `develop → main` Pull Request를 생성할 수 있다.

별도의 안정화가 필요한 경우 release 브랜치를 생성한다.

예시: `develop → release/1.0.0 → main`

Release 브랜치에서는 새로운 기능을 추가하지 않으며 다음 작업만 허용한다.

- 버그 수정
- 배포 설정 수정
- 최종 테스트
- 배포 관련 문서 수정

Release가 main에 병합되면 동일한 수정사항을 develop에도 반영한다.

Release 브랜치는 상시 유지하지 않는다.

## Hotfix Workflow

운영 환경에서 긴급 수정이 필요한 경우 main에서 hotfix 브랜치를 생성한다.

`main → hotfix/* → main`

수정 완료 후 main에 병합하고 동일한 변경사항을 develop에도 반영한다.

## Commit Convention

Conventional Commits를 사용한다.

| Type | Description |
| --- | --- |
| feat | 새로운 기능 |
| fix | 버그 수정 |
| refactor | 리팩터링 |
| test | 테스트 추가 및 수정 |
| docs | 문서 변경 |
| chore | 설정 및 기타 작업 |
| build | 빌드 시스템 및 의존성 변경 |
| ci | CI/CD 설정 변경 |
| perf | 성능 개선 |
| style | 코드 포맷 및 스타일 변경 |

## Versioning

Semantic Versioning을 사용한다.

`MAJOR.MINOR.PATCH`

- MAJOR: 호환되지 않는 변경
- MINOR: 하위 호환되는 기능 추가
- PATCH: 하위 호환되는 버그 수정

Git Tag 형식

- v0.1.0
- v0.2.0
- v1.0.0
- v1.0.1

정식 서비스 전에는 0.x.x 버전을 사용하고, 첫 정식 출시 시 v1.0.0을 부여

GitHub Release는 Git Tag를 기준으로 관리한다.

## CI Strategy

GitHub Actions를 사용한다.

Pull Request 및 주요 브랜치 변경 시 자동으로 검증한다.

### CI Pipeline

1. Source Checkout
2. JDK 및 Gradle 설정
3. Build
4. Kotest Unit Test
5. Testcontainers Integration Test
6. Test Result Report

CI 실패 시 Pull Request 병합을 제한한다.

### Trigger

| Event | CI |
| --- | --- |
| feature → develop PR | 실행 |
| develop Push | 실행 |
| develop → main PR | 실행 |
| main Push | 실행 |
| hotfix → main PR | 실행 |

## CD Strategy

운영 배포는 main 브랜치에 변경사항이 병합된 경우에 수행한다.

향후 GitHub Actions 기반 CD를 구성한다.

### Deployment Pipeline

1. main Push 감지
2. Docker Image Build
3. Container Registry Push
4. Flyway Migration 실행
5. Production Deployment
6. Health Check
7. Deployment Result 기록

배포에는 검증된 동일 Docker Image를 사용한다.

현재 개발 단계에서는 CD를 활성화하지 않는다.

## Database Migration Policy

Flyway를 통해 DB 스키마 변경 이력을 관리한다.

- 적용된 Migration 파일은 수정하지 않는다.
- 스키마 변경은 새로운 버전의 Migration 파일로 추가한다.
- 운영 배포 전 Migration을 검증한다.
- 운영 DB 변경 전 백업 및 복구 가능 여부를 확인한다.
- 애플리케이션의 이전 버전과 신규 스키마 간 호환성을 고려한다.

## Repository Protection

main과 develop은 보호 브랜치로 관리한다.

- Pull Request를 통한 변경
- CI 통과 필수
- 직접 Push 제한
- Force Push 제한
- 브랜치 삭제 제한

개발 초기에는 단독 개발 환경을 고려하여 필수 승인 인원은 강제하지 않는다.

## Future Improvements

운영 환경 구축 단계에서 다음 항목을 추가한다.

- GitHub Actions CD Workflow
- Container Registry
- Production Secrets 관리
- Docker Image 버전 및 롤백 정책
- DB Backup 및 Recovery
- 배포 Health Check
- 배포 실패 시 자동 복구
- Monitoring 및 Alerting