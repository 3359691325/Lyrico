#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

usage() {
  cat <<'EOF'
用法: ./scripts/run-tests.sh [选项]

选项:
  --all                 运行 lyrico-app 与 lyrico-audiotag 全部 Debug 单元测试（默认）
  --focused             仅运行本次新增的本地搜索、筛选、兜底解析与批量重试单元测试
  --filter <Pattern>    按 JUnit 类/方法名过滤测试（例: --filter "*SongQueryBuilderTest*"）
  --compile             仅编译 Debug 源码与测试代码（不执行测试）
  -h, --help            显示此帮助信息
EOF
}

MODE="all"
FILTER=""

while [[ $# -gt 0 ]]; do
  case "$1" in
    --all)
      MODE="all"
      shift
      ;;
    --focused)
      MODE="focused"
      shift
      ;;
    --filter)
      MODE="filter"
      FILTER="${2:-}"
      if [[ -z "$FILTER" ]]; then
        echo "错误: --filter 需要指定匹配表达式" >&2
        exit 2
      fi
      shift 2
      ;;
    --compile)
      MODE="compile"
      shift
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "未知参数: $1" >&2
      usage >&2
      exit 2
      ;;
  esac
done

if ! command -v java >/dev/null 2>&1; then
  echo "错误: 未找到 java，请先安装 JDK 21（在 Termux 可通过 pkg install openjdk-21 或在 PC/CI 配置 JDK 21）" >&2
  exit 1
fi

chmod +x ./gradlew

case "$MODE" in
  all)
    ./gradlew :lyrico-app:testDebugUnitTest :lyrico-audiotag:testDebugUnitTest --stacktrace
    ;;
  focused)
    ./gradlew :lyrico-app:testDebugUnitTest \
      --tests "com.lonx.lyrico.data.song.library.SongQueryBuilderTest" \
      --tests "com.lonx.lyrico.data.song.search.LocalSearchFieldTest" \
      --tests "com.lonx.lyrico.domain.match.FilenameQueryParserTest" \
      --tests "com.lonx.lyrico.ui.screens.batch.BatchTaskRetryTest" \
      --stacktrace
    ;;
  filter)
    ./gradlew :lyrico-app:testDebugUnitTest --tests "$FILTER" --stacktrace
    ;;
  compile)
    ./gradlew :lyrico-app:compileDebugKotlin :lyrico-app:compileDebugUnitTestKotlin --stacktrace
    ;;
esac
