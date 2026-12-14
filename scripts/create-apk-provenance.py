#!/usr/bin/env python3
"""Create a fail-closed provenance sidecar for the exact APK uploaded by CI."""

from __future__ import annotations

import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
from datetime import datetime, timezone
from pathlib import Path


def fail(message: str) -> None:
    raise SystemExit(f"APK provenance error: {message}")


def git(*args: str) -> str:
    return subprocess.check_output(["git", *args], text=True).strip()


def gradle_value(text: str, pattern: str, field: str) -> str:
    match = re.search(pattern, text, re.MULTILINE)
    if not match:
        fail(f"Could not extract {field} from app/build.gradle.kts")
    return match.group(1)


def locate_aapt() -> str:
    sdk = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if not sdk:
        fail("ANDROID_HOME / ANDROID_SDK_ROOT is not set")
    candidates = sorted(
        Path(sdk, "build-tools").glob("*/aapt"),
        key=lambda item: tuple(
            int(part) if part.isdigit() else part
            for part in re.split(r"[.-]", item.parent.name)
        ),
    )
    if not candidates:
        fail("Android build-tools aapt executable was not found")
    return str(candidates[-1])


def main() -> None:
    if len(sys.argv) != 3:
        fail("Usage: create-apk-provenance.py <apk-path> <output-directory>")

    source_apk = Path(sys.argv[1]).resolve()
    output_dir = Path(sys.argv[2]).resolve()
    if not source_apk.is_file():
        fail(f"APK does not exist: {source_apk}")

    expected_sha = os.environ.get("GITHUB_SHA", "")
    checked_out_sha = git("rev-parse", "HEAD")
    if not expected_sha or checked_out_sha != expected_sha:
        fail(f"checkout SHA mismatch: expected {expected_sha!r}, got {checked_out_sha!r}")

    gradle = Path("app/build.gradle.kts").read_text(encoding="utf-8")
    namespace = gradle_value(gradle, r'^\s*namespace\s*=\s*["\']([^"\']+)["\']', "namespace")
    expected_app_id = gradle_value(gradle, r'^\s*applicationId\s*=\s*["\']([^"\']+)["\']', "applicationId")
    expected_version_code = gradle_value(gradle, r'^\s*versionCode\s*=\s*(\d+)', "versionCode")
    expected_version_name = gradle_value(gradle, r'^\s*versionName\s*=\s*["\']([^"\']+)["\']', "versionName")

    badging = subprocess.check_output(
        [locate_aapt(), "dump", "badging", str(source_apk)],
        text=True,
        stderr=subprocess.STDOUT,
    )
    package_match = re.search(
        r"^package: name='([^']+)' versionCode='([^']+)' versionName='([^']*)'",
        badging,
        re.MULTILINE,
    )
    if not package_match:
        fail("aapt could not read package/version metadata from APK")

    application_id, version_code, version_name = package_match.groups()
    if application_id != expected_app_id:
        fail(f"APK applicationId {application_id!r} != Gradle applicationId {expected_app_id!r}")
    if version_code != expected_version_code:
        fail(f"APK versionCode {version_code!r} != Gradle versionCode {expected_version_code!r}")
    if version_name != expected_version_name:
        fail(f"APK versionName {version_name!r} != Gradle versionName {expected_version_name!r}")

    label_match = re.search(r"^application-label:'(.*)'$", badging, re.MULTILINE)
    app_label = label_match.group(1) if label_match else None
    if not app_label:
        fail("APK application label was not exposed by aapt badging")

    output_dir.mkdir(parents=True, exist_ok=True)
    apk_name = "app-debug.apk"
    final_apk = output_dir / apk_name
    shutil.copy2(source_apk, final_apk)
    digest = hashlib.sha256(final_apk.read_bytes()).hexdigest()

    changelog = Path("CHANGELOG.md").read_text(encoding="utf-8-sig")
    headings = re.findall(r"^##\s+(.+)$", changelog, re.MULTILINE)
    if not headings:
        fail("CHANGELOG.md has no dated section heading")

    event_path = os.environ.get("GITHUB_EVENT_PATH")
    event = {}
    if event_path and Path(event_path).is_file():
        event = json.loads(Path(event_path).read_text(encoding="utf-8"))
    pull_request = event.get("pull_request") or {}
    source_sha = (pull_request.get("head") or {}).get("sha") or checked_out_sha
    branch = os.environ.get("GITHUB_HEAD_REF") or os.environ.get("GITHUB_REF_NAME") or ""
    run_id = os.environ.get("GITHUB_RUN_ID", "")
    run_number = os.environ.get("GITHUB_RUN_NUMBER", "")
    attempt = os.environ.get("GITHUB_RUN_ATTEMPT", "")
    repository = os.environ.get("GITHUB_REPOSITORY", "")
    server = os.environ.get("GITHUB_SERVER_URL", "https://github.com")
    workflow_url = f"{server}/{repository}/actions/runs/{run_id}" if run_id and repository else None

    record = {
        "schema_version": 1,
        "artifact": {
            "file_name": apk_name,
            "size_bytes": final_apk.stat().st_size,
            "sha256": digest,
            "github_artifact_name": f"android-debug-build-set-CL{run_number}",
            "github_artifact_id": None,
            "github_artifact_id_note": (
                "GitHub assigns the artifact ID after upload; see the run-level "
                "android-build-provenance-index artifact."
            ),
        },
        "application": {
            "label": app_label,
            "application_id": application_id,
            "gradle_namespace": namespace,
            "version_name": version_name,
            "version_code": int(version_code),
            "build_variant": "debug",
        },
        "source": {
            "repository": repository,
            "branch": branch,
            "git_ref": os.environ.get("GITHUB_REF", ""),
            "build_commit_sha": checked_out_sha,
            "pull_request_head_sha": source_sha,
            "event": os.environ.get("GITHUB_EVENT_NAME", ""),
            "workflow": os.environ.get("GITHUB_WORKFLOW", ""),
        },
        "ci": {
            "cl": f"CL{run_number}" if run_number else None,
            "run_number": int(run_number) if run_number.isdigit() else None,
            "run_id": int(run_id) if run_id.isdigit() else None,
            "run_attempt": int(attempt) if attempt.isdigit() else None,
            "run_url": workflow_url,
            "build_timestamp_utc": datetime.now(timezone.utc).isoformat(),
        },
        "changelog": {
            "file": "CHANGELOG.md",
            "latest_heading": headings[0],
        },
        "verification": {
            "unit_tests": os.environ.get("UNIT_TEST_STATUS", "NOT_RECORDED"),
            "assemble_debug": os.environ.get("BUILD_STATUS", "NOT_RECORDED"),
            "anti_slop_ui_audit": "REPORTED_AS_SEPARATE_WORKFLOW_JOB",
            "workflow_conclusion": "PENDING_AT_ARTIFACT_GENERATION",
            "physical_device_qa": "NOT_RUN_BY_CI",
        },
    }

    (output_dir / "app-debug.provenance.json").write_text(
        json.dumps(record, indent=2, ensure_ascii=False) + "\n",
        encoding="utf-8",
    )
    (output_dir / "app-debug.sha256").write_text(
        f"{digest}  {apk_name}\n",
        encoding="utf-8",
    )
    print(f"APK provenance generated: {digest} ({final_apk.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
