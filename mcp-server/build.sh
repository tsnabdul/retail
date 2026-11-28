#!/usr/bin/env bash
# Builds mcp-server/aone-mcp.jar using only the JDK (Java 11+). No Maven or internet needed.
set -euo pipefail
cd "$(dirname "$0")"
rm -rf out && mkdir out
javac -d out src/com/aone/mcp/*.java
printf 'Main-Class: com.aone.mcp.McpServer\n' > out/manifest.txt
jar cfm aone-mcp.jar out/manifest.txt -C out com
echo "Built $(pwd)/aone-mcp.jar"
