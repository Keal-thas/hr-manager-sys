#!/usr/bin/env bash
# 作用: 检查已跟踪的文本文件是否都是 LF 换行, 发现 CRLF 或混合换行就报错.
# 用法: bash scripts/git/check-eol.sh
# 说明: 由 pre-commit, scripts/test/check.sh 和 CI 调用; 修复后执行 git add --renormalize .
set -euo pipefail

cd "$(dirname "$0")/../.."

# git ls-files --eol 的第一列是索引中的换行类型; 二进制显示 i/-text, 不检查.
bad="$(git ls-files --eol | awk '$1 == "i/crlf" || $1 == "i/mixed" {print $NF}' | { grep -vE '\.(bat|cmd)$' || true; })"
if [ -n "$bad" ]; then
  echo "ERROR: 以下文件的换行符不是 LF:"
  echo "$bad" | sed 's/^/  /'
  echo "修复: 转成 LF 后运行 git add --renormalize ."
  exit 1
fi
echo "[eol] ok"
