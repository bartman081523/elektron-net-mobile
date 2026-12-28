#!/usr/bin/env bash
# Explicit opt-in: configure this repository to use its version-controlled hooks.
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd -P)"
cd "$REPO_ROOT"

# Check that we are installing into the intended checkout, not a parent repo.
if [[ "$(git rev-parse --show-toplevel)" != "$REPO_ROOT" ]]; then
    echo "Cannot install hooks: not at this Git checkout's root." >&2
    exit 1
fi

# Respect effective config from every scope (including global and worktree).
if current_path=$(git config --get core.hooksPath); then
    if [[ "$current_path" == .githooks ]]; then
        echo "Git hooks are already configured for .githooks."
        exit 0
    fi
    printf 'Refusing to overwrite existing core.hooksPath (%s). Configure hooks manually if desired.\n' "$current_path" >&2
    exit 1
else
    status=$?
    if [[ "$status" -ne 1 ]]; then
        exit "$status"
    fi
fi

# Changing the hooks path would also disable hooks in Git's default directory.
# Git ships .sample templates, but preserve any installed hooks or custom files.
default_hooks=$(git rev-parse --git-path hooks)
shopt -s nullglob dotglob
for hook in "$default_hooks"/*; do
    if [[ "$hook" != *.sample ]]; then
        printf 'Refusing to replace existing hooks in %s. Configure hooks manually if desired.\n' "$default_hooks" >&2
        exit 1
    fi
done

for hook in .githooks/pre-commit .githooks/pre-push tools/pre-commit-check.sh tools/pre-pr-test.sh; do
    if [[ ! -x "$hook" ]]; then
        printf 'Required executable not found: %s\n' "$hook" >&2
        exit 1
    fi
done

git config --local core.hooksPath .githooks
echo 'Git pre-commit and pre-push regression hooks are now enabled.'
