# 民宿预订系统后端启动脚本 (使用 MySQL 数据库)
# 用法: PowerShell 中运行 .\run_backend.ps1

$cpFile = Join-Path $env:TEMP "cp_h2.args"
$mvn = "D:\apache-maven-3.9.11-bin\apache-maven-3.9.11\mvn_resp"
$projectRoot = "C:\Users\陈胜杰\Documents\Codex\homestay-booking\backend\homestay-boot"

# 构建 classpath
$cp = (Get-Content $cpFile -Raw -Encoding UTF8).Split("`n")[1].Trim()

$additional = @(
    "$mvn\com\github\xiaoymin\knife4j-core\4.0.0\knife4j-core-4.0.0.jar",
    "$mvn\com\github\xiaoymin\knife4j-openapi2-ui\4.0.0\knife4j-openapi2-ui-4.0.0.jar",
    "$mvn\org\springframework\data\spring-data-keyvalue\2.7.2\spring-data-keyvalue-2.7.2.jar",
    "$mvn\cn\hutool\hutool-all\5.8.25\hutool-all-5.8.25.jar",
    "$mvn\com\baomidou\mybatis-plus-annotation\3.5.3.1\mybatis-plus-annotation-3.5.3.1.jar",
    "$mvn\com\github\jsqlparser\jsqlparser\4.4\jsqlparser-4.4.jar",
    "$mvn\org\reactivestreams\reactive-streams\1.0.4\reactive-streams-1.0.4.jar",
    "$mvn\com\mysql\mysql-connector-j\8.0.33\mysql-connector-j-8.0.33.jar"
)

foreach ($jar in $additional) {
    if (Test-Path $jar) { $cp = $cp + ";" + $jar }
}

Write-Host "=== 民宿预订系统后端启动 ===" -ForegroundColor Green
Write-Host "端口: 8088" -ForegroundColor Cyan
Write-Host "数据库: MySQL (homestay_booking)" -ForegroundColor Cyan
Write-Host "API文档: http://localhost:8088/doc.html" -ForegroundColor Cyan
Write-Host "默认用户: admin/123456, landlord/123456, tenant/123456" -ForegroundColor Cyan
Write-Host ""

java -cp "$cp" com.homestay.HomestayApplication
