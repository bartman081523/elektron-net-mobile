#!/usr/bin/env python3
"""Exercise opt-in Git hook installation without touching the caller's Git config."""
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]


class InstallHooksTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name).resolve() / "checkout"
        self.root.mkdir()
        self.env = {k: v for k, v in os.environ.items() if not k.startswith("GIT_")}
        self.env.update(GIT_CONFIG_NOSYSTEM="1", GIT_CONFIG_GLOBAL=str(self.root.parent / "global.gitconfig"))
        self.git("init", "-q")
        for path in ("tools/install-hooks.sh", "tools/pre-commit-check.sh", "tools/pre-pr-test.sh", ".githooks/pre-commit", ".githooks/pre-push"):
            dest = self.root / path
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(ROOT / path, dest)

    def git(self, *args, check=True):
        return subprocess.run(["git", *args], cwd=self.root, env=self.env, check=check,
                              text=True, capture_output=True)

    def install(self):
        return subprocess.run(["bash", "tools/install-hooks.sh"], cwd=self.root,
                              env=self.env, text=True, capture_output=True)

    def assert_no_local_config(self):
        self.assertEqual(self.git("config", "--local", "--get", "core.hooksPath", check=False).returncode, 1)

    def test_explicit_and_idempotent_install(self):
        self.assert_no_local_config()
        self.assertEqual(self.install().returncode, 0)
        self.assertEqual(self.git("config", "--local", "--get", "core.hooksPath").stdout.strip(), ".githooks")
        before = (self.root / ".git/config").read_bytes()
        self.assertEqual(self.install().returncode, 0)
        self.assertEqual((self.root / ".git/config").read_bytes(), before)

    def test_preserve_local_custom_path(self):
        self.git("config", "--local", "core.hooksPath", "custom-hooks")
        before = (self.root / ".git/config").read_bytes()
        self.assertNotEqual(self.install().returncode, 0)
        self.assertEqual((self.root / ".git/config").read_bytes(), before)

    def test_preserve_global_custom_path(self):
        self.git("config", "--global", "core.hooksPath", "global-hooks")
        self.assertNotEqual(self.install().returncode, 0)
        self.assert_no_local_config()
        self.assertEqual(self.git("config", "--get", "core.hooksPath").stdout.strip(), "global-hooks")

    def test_preserve_existing_default_hook(self):
        hook = self.root / ".git/hooks/pre-commit"
        hook.write_text("#!/bin/sh\nexit 0\n")
        hook.chmod(0o755)
        self.assertNotEqual(self.install().returncode, 0)
        self.assert_no_local_config()
        self.assertEqual(hook.read_text(), "#!/bin/sh\nexit 0\n")

    def test_no_partial_install_without_all_executables(self):
        (self.root / ".githooks/pre-commit").chmod(0o644)
        self.assertNotEqual(self.install().returncode, 0)
        self.assert_no_local_config()

    def test_build_has_no_hook_installation(self):
        gradle = (ROOT / "app/build.gradle.kts").read_text()
        self.assertNotIn("installGitHooks", gradle)
        self.assertNotIn("install-hooks.sh", gradle)


if __name__ == "__main__":
    unittest.main()
