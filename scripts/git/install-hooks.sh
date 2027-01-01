#!/usr/bin/env bash
# 作用: 让 git 使用仓库里的 .githooks (pre-commit 和 pre-push).
# 用法: bash scripts/git/install-hooks.sh
# 说明: 克隆仓库后执行一次即可; 只修改当前仓库的 core.hooksPath.
set -euo pipefail

cd "$(dirname "$0")/../.."
git config core.hooksPath .githooks
chmod +x .githooks/pre-commit .githooks/pre-push 2>/dev/null || true
echo "git hooks installed: core.hooksPath=.githooks"
