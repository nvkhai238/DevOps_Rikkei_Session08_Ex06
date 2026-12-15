# Bài 6: Xây dựng luồng CI/CD hoàn chỉnh (Multi-stage + GHCR) cho delivery-service

## Thành phần

| File | Vai trò |
|---|---|
| [delivery-service/Dockerfile](delivery-service/Dockerfile) | Multi-stage: stage 1 `eclipse-temurin:17-jdk-alpine` build jar bằng Gradle wrapper, stage 2 `eclipse-temurin:17-jre-alpine` chỉ chứa `app.jar`, chạy bằng user `app` (không phải root) |
| [.github/workflows/main.yml](../.github/workflows/main.yml) | Một job duy nhất, các bước tuần tự: checkout, build, login GHCR, tag + push, verify run |
| [delivery-service/src](delivery-service/src) | Spring Boot 4.2, endpoint `GET /api/delivery/ping` |

## Luồng pipeline

```mermaid
flowchart LR
    A[git push main] --> B[Checkout]
    B --> C[Tính tên image<br/>chữ thường + tag SHA 7 ký tự]
    C --> D[docker build<br/>multi-stage]
    D --> E[docker login ghcr.io<br/>GITHUB_TOKEN]
    E --> F[docker push<br/>:sha và :latest]
    F --> G[Xoá image local,<br/>docker run -d từ registry]
    G --> H[curl /api/delivery/ping<br/>docker ps, docker inspect]
    H --> I[Clean up container]
    classDef g fill:#f1f5f9,stroke:#475569,color:#0f172a
    class A,B,C,D,E,F,G,H,I g
```

Các điểm ghép từ Bài 1 đến Bài 5:

- Multi-stage (Bài 2): image chỉ 88.9MB (content size), không chứa mã nguồn. Copy `build.gradle`, `gradle/` trước `src/` để lớp tải dependency được cache khi chỉ đổi code (liên quan Bài 5).
- Token mặc định (Bài 4): `permissions: packages: write` cho phép `GITHUB_TOKEN` push; không dùng PAT, không lưu mật khẩu trong repo. Token truyền qua `--password-stdin`.
- Tên chữ thường (Bài 4): `${GITHUB_REPOSITORY_OWNER,,}` để tên image luôn hợp lệ.
- Tag (Bài 3): `ghcr.io/nvkhai238/delivery-service:<sha 7 ký tự>` để truy vết và rollback, thêm `:latest` trỏ bản mới nhất.
- Verify: xoá image local trước khi `docker run`, nên container chạy từ đúng image vừa lấy lại từ GHCR. Nếu endpoint không trả lời sau 30 giây, job in log container và thất bại.

## Kết quả chạy thật

- Run: https://github.com/nvkhai238/DevOps_Rikkei_Session08_Ex06/actions/runs/49360872615
- Package: https://github.com/users/nvkhai238/packages/container/package/delivery-service (tag `022b12c` và `latest`, liên kết repo này, Public theo repo).

Lần chạy 1 lỗi ở bước push: `error from registry: denied`. Lần push này là lần đầu tạo package `delivery-service`; GHCR tạo package và liên kết với repo, nhưng manifest bị từ chối. Không sửa gì, bấm Re-run (lần 2) thì push thành công. Từ các lần push sau package đã tồn tại và liên kết với repo nên không gặp lại.

Lần chạy 2: build, `Login Succeeded`, push hai tag cùng digest `sha256:ece956a2...`, container verify `Up`, `State: running`, endpoint trả `{"service":"delivery-service","status":"UP"}`.

## Kiểm chứng trong lab Ubuntu 24.04

- `actionlint` cho `main.yml`: 0 lỗi.
- Build Dockerfile tại chỗ: 88.9MB, container chạy với `uid=100(app)`, trong `/app` chỉ có `app.jar`.

## Bằng chứng

- `actions_run_success.png`: trang run Success.
- `actions_logs.png`: log các bước (lỗi lần 1 và toàn bộ lần 2).
- `ghcr_package.png`: trang package trên GHCR với tag SHA và latest.
- `lab_build_verify.png`, `run-output.txt`: log thật trong lab.
