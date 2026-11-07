#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
for tool in java javac node; do
    command -v "$tool" >/dev/null || { echo "Missing required tool: $tool" >&2; exit 1; }
done
out="target/standalone-checks"
mkdir -p "$out"
base="src/main/java/com/example/website_maytinh"
javac -encoding UTF-8 -d "$out" \
    "$base/dto/BuildPcDto.java" \
    "$base/service/BuildPcCatalogPolicy.java" \
    "$base/service/BuildPcRules.java" \
    "$base/service/BuildPcAdvancedRules.java" \
    "$base/service/BuildPcExcel.java" \
    "$base/network/StockTcpServer.java" \
    "$base/network/StockTcpClient.java" \
    tests/BuildPcRulesTest.java tests/BuildPcAdvancedRulesTest.java \
    tests/BuildPcAccessoriesTest.java tests/InventoryTcpTest.java
for suite in BuildPcRulesTest BuildPcAdvancedRulesTest BuildPcAccessoriesTest InventoryTcpTest; do
    java -cp "$out" "$suite"
done
for suite in catalog-ui-test frontend-state-test home-carousel-test; do
    node "tests/$suite.cjs"
done
echo "PASS: all seven standalone suites. MySQL/Spring integration is a separate check."
