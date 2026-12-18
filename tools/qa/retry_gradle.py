#!/usr/bin/env python3
"""Run a Gradle command with conditional retry on transient network/upstream errors.

Retries only when the command exits non-zero AND its output matches known
transient repository/CDN/network failure patterns (e.g. HTTP 5xx/429,
connection reset, timeouts). Genuine compilation, test, or 404 resolution
errors fail immediately without retrying.
"""

from __future__ import annotations

import argparse
import re
import subprocess
import sys
import time
from pathlib import Path
from typing import Callable, Sequence

TRANSIENT_PATTERNS: tuple[re.Pattern[str], ...] = (
    re.compile(r"Received status code (?:429|5\d\d) from server", re.IGNORECASE),
    re.compile(
        r"Could not (?:HEAD|GET) 'https?://[^']+'[^\n]*(?:429|5\d\d|timed out|Connection reset|UnknownHost)",
        re.IGNORECASE,
    ),
    re.compile(
        r"(?:Connection reset|Connection timed out|Read timed out|Connect timed out|"
        r"SocketTimeoutException|UnknownHostException|NoRouteToHostException|"
        r"Premature end of Content-Length|Remote host terminated the handshake|"
        r"Connection refused|Temporary failure in name resolution)",
        re.IGNORECASE,
    ),
    re.compile(
        r"Failed to download[^\n]*(?:429|5\d\d|timed out|Connection reset)",
        re.IGNORECASE,
    ),
    # Spotless wraps upstream Maven Central resolution errors on cold caches into
    # a generic missing-repository message without printing the underlying HTTP error.
    re.compile(
        r"You need to add a repository containing the "
        r"'\[com\.google\.googlejavaformat:google-java-format:[^\]]+\]' artifact",
        re.IGNORECASE,
    ),
)


def is_transient_network_error(output: str) -> bool:
    """Return True if command output indicates a transient upstream/network failure."""
    return any(pattern.search(output) for pattern in TRANSIENT_PATTERNS)


def run_once(command: Sequence[str], log_path: Path | None = None) -> tuple[int, str]:
    """Execute command, streaming merged stdout/stderr live while capturing output."""
    chunks: list[str] = []
    log_file = None
    if log_path is not None:
        log_path.parent.mkdir(parents=True, exist_ok=True)
        log_file = log_path.open("w", encoding="utf-8", errors="replace")
    try:
        with subprocess.Popen(
            list(command),
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            encoding="utf-8",
            errors="replace",
            bufsize=1,
        ) as proc:
            assert proc.stdout is not None
            for line in proc.stdout:
                sys.stdout.write(line)
                sys.stdout.flush()
                if log_file is not None:
                    log_file.write(line)
                    log_file.flush()
                chunks.append(line)
            return proc.wait(), "".join(chunks)
    finally:
        if log_file is not None:
            log_file.close()


def run_with_retry(
    command: Sequence[str],
    *,
    max_attempts: int = 3,
    base_delay_seconds: float = 15.0,
    log_path: Path | None = None,
    runner: Callable[[Sequence[str], Path | None], tuple[int, str]] = run_once,
    sleeper: Callable[[float], None] = time.sleep,
) -> int:
    """Run command up to max_attempts times when transient network errors occur."""
    if max_attempts < 1:
        raise ValueError("max_attempts must be >= 1")

    for attempt in range(1, max_attempts + 1):
        exit_code, output = runner(command, log_path)
        if exit_code == 0:
            return 0
        if attempt >= max_attempts or not is_transient_network_error(output):
            return exit_code

        delay = base_delay_seconds * attempt
        sys.stderr.write(
            f"[retry_gradle] Transient network/upstream error detected (exit {exit_code}); "
            f"retrying in {delay:.0f}s (attempt {attempt + 1}/{max_attempts})...\n"
        )
        sys.stderr.flush()
        if delay > 0:
            sleeper(delay)

    return 1


def parse_args(argv: Sequence[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Run a command with conditional retry on transient Gradle/CDN network failures."
    )
    parser.add_argument(
        "--max-attempts",
        type=int,
        default=3,
        help="Total attempts including the initial run (default: 3).",
    )
    parser.add_argument(
        "--base-delay",
        type=float,
        default=15.0,
        help="Base backoff delay in seconds multiplied by attempt number (default: 15).",
    )
    parser.add_argument(
        "--log-file",
        type=Path,
        default=None,
        help="Optional file path to mirror command output (overwritten per attempt).",
    )
    parser.add_argument(
        "command",
        nargs=argparse.REMAINDER,
        help="Command to execute (prefix with --).",
    )
    args = parser.parse_args(argv)
    cmd = list(args.command)
    if cmd and cmd[0] == "--":
        cmd = cmd[1:]
    if not cmd:
        parser.error("A command to execute is required (e.g. -- ./gradlew build).")
    args.command = cmd
    return args


def main(argv: Sequence[str] | None = None) -> int:
    args = parse_args(sys.argv[1:] if argv is None else argv)
    return run_with_retry(
        args.command,
        max_attempts=args.max_attempts,
        base_delay_seconds=args.base_delay,
        log_path=args.log_file,
    )


if __name__ == "__main__":
    raise SystemExit(main())
