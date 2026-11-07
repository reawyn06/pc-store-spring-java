$ErrorActionPreference = 'Stop'
Push-Location (Join-Path $PSScriptRoot '..')
try {
    foreach ($tool in @('java', 'javac', 'node')) {
        if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
            throw "Missing required tool: $tool"
        }
    }
    $outputPath = 'target/standalone-checks'
    New-Item -ItemType Directory -Force -Path $outputPath | Out-Null
    $basePath = 'src/main/java/com/example/website_maytinh'
    $sources = @(
        "$basePath/dto/BuildPcDto.java",
        "$basePath/service/BuildPcCatalogPolicy.java",
        "$basePath/service/BuildPcRules.java",
        "$basePath/service/BuildPcAdvancedRules.java",
        "$basePath/service/BuildPcExcel.java",
        "$basePath/network/StockTcpServer.java",
        "$basePath/network/StockTcpClient.java",
        'tests/BuildPcRulesTest.java',
        'tests/BuildPcAdvancedRulesTest.java',
        'tests/BuildPcAccessoriesTest.java',
        'tests/InventoryTcpTest.java'
    )
    & javac -encoding UTF-8 -d $outputPath @sources
    if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed.' }
    foreach ($suite in @('BuildPcRulesTest', 'BuildPcAdvancedRulesTest', 'BuildPcAccessoriesTest', 'InventoryTcpTest')) {
        & java -cp $outputPath $suite
        if ($LASTEXITCODE -ne 0) { throw "Failed suite: $suite" }
    }
    foreach ($suite in @('catalog-ui-test', 'frontend-state-test', 'home-carousel-test')) {
        & node "tests/$suite.cjs"
        if ($LASTEXITCODE -ne 0) { throw "Failed suite: $suite" }
    }
    Write-Host 'PASS: all seven standalone suites. MySQL/Spring integration is a separate check.'
} finally {
    Pop-Location
}
