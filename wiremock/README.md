# WireMock for Feign clients

Start the standalone mock server:

```powershell
docker compose up -d wiremock
```

Run a service locally with the `wiremock` Spring profile:

```powershell
$env:SPRING_PROFILES_ACTIVE = "wiremock"
$env:WIREMOCK_BASE_URL = "http://localhost:8080"
```

For a service running inside Docker use:

```text
SPRING_PROFILES_ACTIVE=wiremock
WIREMOCK_BASE_URL=http://wiremock:8080
```

The profile configures direct Feign URLs for `user-service`, `office-service` and
`card-service`, so Eureka is not used. Loaded mappings are available at
`http://localhost:8080/__admin/mappings`; received requests are available at
`http://localhost:8080/__admin/requests`.

The bundled stubs require the `X-Internal-Api-Key` header. This verifies that the
Feign request interceptors are active.
