from __future__ import annotations

import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import retry_gradle


class RetryGradleTest(unittest.TestCase):
    def test_detects_modrinth_500_and_network_errors(self) -> None:
        samples = [
            "Could not HEAD 'https://cdn.modrinth.com/data/fRiHVvU7/versions/Axuu9I9R/emi-1.1.24+1.20.1+forge.jar'. Received status code 500 from server: Domain Not Found",
            "Could not GET 'https://api.modrinth.com/maven/...'. Received status code 503 from server: Service Unavailable",
            "Received status code 429 from server: Too Many Requests",
            "java.net.SocketTimeoutException: Read timed out",
            "javax.net.ssl.SSLHandshakeException: Remote host terminated the handshake",
            "java.net.SocketException: Connection reset",
            "Execution failed for task ':spotlessJava'.\n"
            "> You need to add a repository containing the '[com.google.googlejavaformat:google-java-format:1.28.0]' artifact in 'build.gradle'.",
        ]
        for sample in samples:
            with self.subTest(sample=sample):
                self.assertTrue(retry_gradle.is_transient_network_error(sample))

    def test_does_not_retry_compile_test_or_404_errors(self) -> None:
        non_transient = [
            "error: cannot find symbol\nBUILD FAILED in 12s",
            "Received status code 404 from server: Not Found",
            "Test failed: EnergyGraphTest > distributesPower() FAILED",
            "Execution failed for task ':spotlessJavaCheck'.",
        ]
        for sample in non_transient:
            with self.subTest(sample=sample):
                self.assertFalse(retry_gradle.is_transient_network_error(sample))

    def test_retries_transient_error_then_succeeds(self) -> None:
        outcomes = [
            (1, "Received status code 500 from server: Domain Not Found"),
            (0, "BUILD SUCCESSFUL"),
        ]
        sleeps: list[float] = []
        calls = 0

        def fake_runner(cmd, log_path):
            nonlocal calls
            result = outcomes[calls]
            calls += 1
            return result

        code = retry_gradle.run_with_retry(
            ["./gradlew", "build"],
            max_attempts=3,
            base_delay_seconds=10.0,
            runner=fake_runner,
            sleeper=sleeps.append,
        )
        self.assertEqual(code, 0)
        self.assertEqual(calls, 2)
        self.assertEqual(sleeps, [10.0])

    def test_fails_fast_on_non_transient_error(self) -> None:
        sleeps: list[float] = []
        calls = 0

        def fake_runner(cmd, log_path):
            nonlocal calls
            calls += 1
            return 1, "error: ';' expected"

        code = retry_gradle.run_with_retry(
            ["./gradlew", "build"],
            max_attempts=3,
            base_delay_seconds=10.0,
            runner=fake_runner,
            sleeper=sleeps.append,
        )
        self.assertEqual(code, 1)
        self.assertEqual(calls, 1)
        self.assertEqual(sleeps, [])

    def test_stops_after_max_attempts(self) -> None:
        sleeps: list[float] = []
        calls = 0

        def fake_runner(cmd, log_path):
            nonlocal calls
            calls += 1
            return 2, "Received status code 502 from server: Bad Gateway"

        code = retry_gradle.run_with_retry(
            ["./gradlew", "build"],
            max_attempts=3,
            base_delay_seconds=5.0,
            runner=fake_runner,
            sleeper=sleeps.append,
        )
        self.assertEqual(code, 2)
        self.assertEqual(calls, 3)
        self.assertEqual(sleeps, [5.0, 10.0])

    def test_real_subprocess_retry_and_log_overwrite(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_dir = Path(tmp)
            marker = tmp_dir / "attempts.txt"
            log_file = tmp_dir / "gradle.log"
            script = tmp_dir / "flaky.py"
            script.write_text(
                "import pathlib, sys\n"
                "marker = pathlib.Path(sys.argv[1])\n"
                "count = int(marker.read_text()) if marker.exists() else 0\n"
                "count += 1\n"
                "marker.write_text(str(count))\n"
                "if count == 1:\n"
                "    print('Received status code 500 from server: Domain Not Found', file=sys.stderr)\n"
                "    sys.exit(1)\n"
                "print('BUILD SUCCESSFUL on attempt', count)\n",
                encoding="utf-8",
            )
            code = retry_gradle.run_with_retry(
                [sys.executable, str(script), str(marker)],
                max_attempts=3,
                base_delay_seconds=0.0,
                log_path=log_file,
            )
            self.assertEqual(code, 0)
            self.assertEqual(marker.read_text(encoding="utf-8"), "2")
            self.assertIn("BUILD SUCCESSFUL on attempt 2", log_file.read_text(encoding="utf-8"))
            self.assertNotIn("500", log_file.read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
