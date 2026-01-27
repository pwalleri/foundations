@echo off
setlocal

set BASE=http://localhost:8080/maildock/api
set TENANT=00000000-0000-0000-0000-000000000001

echo === Health ===
curl %BASE%/health
echo.

echo === Ready ===
curl %BASE%/ready
echo.

echo === Version ===
curl %BASE%/meta/version
echo.

echo === Auth/me without tenant (expect MISSING_TENANT) ===
curl -i %BASE%/auth/me
echo.

echo === Auth/me with tenant (expect UNAUTHORIZED) ===
curl -i -H "X-Tenant-Id: %TENANT%" %BASE%/auth/me
echo.

echo === Login (dev seed admin@demo.com / admin123) ===
curl -i -H "X-Tenant-Id: %TENANT%" -H "Content-Type: application/json" -d "{\"email\":\"admin@demo.com\",\"password\":\"admin123\"}" %BASE%/auth/login
echo.

endlocal