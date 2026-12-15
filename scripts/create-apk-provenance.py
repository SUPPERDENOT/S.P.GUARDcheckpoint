#!/usr/bin/env python3
"""Generate the shared embedded and post-build APK provenance JSON schema."""
from __future__ import annotations
import argparse, hashlib, json, os, re, shutil, subprocess
from datetime import datetime
from pathlib import Path
from zoneinfo import ZoneInfo

def fail(message: str) -> None:
    raise SystemExit(f"APK provenance error: {message}")

def git(*args: str, fallback: str = "") -> str:
    try:
        return subprocess.check_output(["git", *args], text=True, stderr=subprocess.DEVNULL).strip()
    except (OSError, subprocess.CalledProcessError):
        return fallback

def gradle_value(text: str, pattern: str, field: str) -> str:
    match = re.search(pattern, text, re.MULTILINE)
    if not match:
        fail(f"Could not extract {field} from app/build.gradle.kts")
    return match.group(1)

def locate_aapt() -> str:
    sdk = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if not sdk:
        fail("ANDROID_HOME / ANDROID_SDK_ROOT is not set")
    candidates = sorted(Path(sdk, "build-tools").glob("*/aapt"))
    if not candidates:
        fail("Android build-tools aapt executable was not found")
    return str(candidates[-1])

def changelog_metadata() -> tuple[str, str]:
    path = Path("CHANGELOG.md")
    if not path.is_file():
        return "Unavailable", ""
    content = path.read_text(encoding="utf-8-sig")
    headings = re.findall(r"^##\s+(.+)$", content, re.MULTILINE)
    if not headings:
        return "Unavailable", ""
    entries = re.split(r"^##\s+", content, maxsplit=1, flags=re.MULTILINE)[-1]
    entries = re.split(r"^##\s+", entries, maxsplit=1, flags=re.MULTILINE)[0]
    sections = re.split(r"^###\s+", entries, flags=re.MULTILINE)[1:]
    bullets = []
    if sections:
        for section in sections:
            section_heading, _, section_body = section.partition("\n")
            if "verification" in section_heading.lower() or "status" in section_heading.lower():
                continue
            bullets.extend(
                line.strip()[2:].strip()
                for line in section_body.splitlines()
                if line.strip().startswith(("- ", "* "))
            )
            if bullets:
                break
    else:
        bullets = [line.strip()[2:].strip() for line in entries.splitlines() if line.strip().startswith(("- ", "* "))]
    return headings[0], " • ".join(bullets[:3]) if bullets else headings[0]

def build_record(*, embedded: bool, digest: str = "", size_bytes: int = 0,
                 app_label: str = "Superd Guard", application_id: str = "",
                 version_code: int = 1, version_name: str = "1.0.0") -> dict:
    gradle = Path("app/build.gradle.kts").read_text(encoding="utf-8")
    namespace = gradle_value(gradle, r'^\s*namespace\s*=\s*["\']([^"\']+)["\']', "namespace")
    configured_app_id = gradle_value(gradle, r'^\s*applicationId\s*=\s*["\']([^"\']+)["\']', "applicationId")
    configured_version_code = int(gradle_value(gradle, r'^\s*versionCode\s*=\s*(\d+)', "versionCode"))
    configured_version_name = gradle_value(gradle, r'^\s*versionName\s*=\s*["\']([^"\']+)["\']', "versionName")
    checked_out_sha = git("rev-parse", "HEAD", fallback="dev")
    source_sha = os.environ.get("GIT_SHA", checked_out_sha)
    event_name = os.environ.get("GITHUB_EVENT_NAME", "")
    branch = os.environ.get("GIT_BRANCH") or os.environ.get("GITHUB_HEAD_REF") or os.environ.get("GITHUB_REF_NAME") or "local"
    cl = os.environ.get("CI_CL", "LOCAL")
    run_id = os.environ.get("CI_RUN_ID", "0")
    run_number = cl[2:] if cl.startswith("CL") and cl[2:].isdigit() else ""
    build_time = os.environ.get("BUILD_TIME_WIB") or datetime.now(ZoneInfo("Asia/Jakarta")).strftime("%d %b %Y, %H:%M WIB")
    short_sha = os.environ.get("GIT_SHA_SHORT") or (source_sha[:7] if source_sha else "dev")
    last_subject = git("log", "-1", "--pretty=%s", fallback="Local build") or "Local build"
    recent_raw = git("log", "-n", "5", "--pretty=format:%h %s", fallback="")
    recent_commits = recent_raw.splitlines() if recent_raw else []
    changelog_heading, changelog_highlight = changelog_metadata()
    return {
        "schema_version": 1,
        "artifact": {
            "file_name": "app-debug.apk",
            "size_bytes": 0 if embedded else size_bytes,
            "sha256": "EMBEDDED_PRE_BUILD" if embedded else digest,
            "github_artifact_name": f"android-debug-build-set-{cl}",
            "github_artifact_id": None,
            "github_artifact_id_note": "GitHub assigns the artifact ID after upload; see the run-level provenance index."
        },
        "application": {
            "label": app_label,
            "application_id": application_id or configured_app_id,
            "gradle_namespace": namespace,
            "version_name": version_name or configured_version_name,
            "version_code": version_code if application_id else configured_version_code,
            "build_variant": "debug"
        },
        "source": {
            "repository": os.environ.get("GITHUB_REPOSITORY", ""),
            "branch": branch,
            "git_ref": os.environ.get("GITHUB_REF", ""),
            "build_commit_sha": checked_out_sha,
            "pull_request_head_sha": source_sha if event_name == "pull_request" else None,
            "event": event_name or "local",
            "workflow": os.environ.get("GITHUB_WORKFLOW", "")
        },
        "ci": {
            "cl": cl,
            "run_number": int(run_number) if run_number else None,
            "run_id": int(run_id) if run_id.isdigit() and int(run_id) > 0 else None,
            "run_attempt": int(os.environ["GITHUB_RUN_ATTEMPT"]) if os.environ.get("GITHUB_RUN_ATTEMPT", "").isdigit() else None,
            "run_url": (
                f'{os.environ.get("GITHUB_SERVER_URL", "https://github.com")}/{os.environ.get("GITHUB_REPOSITORY", "")}/actions/runs/{run_id}'
                if run_id.isdigit() and int(run_id) > 0 and os.environ.get("GITHUB_REPOSITORY") else None
            ),
            "build_timestamp_utc": datetime.utcnow().isoformat(timespec="seconds") + "Z"
        },
        "changelog": {"file": "CHANGELOG.md", "latest_heading": changelog_heading},
        "verification": {
            "unit_tests": "PENDING_PRE_BUILD" if embedded else os.environ.get("UNIT_TEST_STATUS", "NOT_RECORDED"),
            "assemble_debug": "PENDING_PRE_BUILD" if embedded else os.environ.get("BUILD_STATUS", "NOT_RECORDED"),
            "anti_slop_ui_audit": "REPORTED_AS_SEPARATE_WORKFLOW_JOB",
            "workflow_conclusion": "PENDING_AT_ARTIFACT_GENERATION",
            "physical_device_qa": "NOT_RUN_BY_CI"
        },
        "build_details": {
            "build_time_wib": build_time,
            "git_sha_short": short_sha,
            "last_commit_subject": last_subject,
            "recent_commits": recent_commits,
            "changelog_highlight": changelog_highlight
        }
    }

def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk_path", nargs="?")
    parser.add_argument("output_directory", nargs="?")
    parser.add_argument("--embed-output", dest="embed_output")
    args = parser.parse_args()
    if args.embed_output:
        output = Path(args.embed_output)
        output.parent.mkdir(parents=True, exist_ok=True)
        output.write_text(json.dumps(build_record(embedded=True), indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        print(f"Embedded build provenance generated: {output}")
        return
    if not args.apk_path or not args.output_directory:
        fail("Usage: create-apk-provenance.py <apk-path> <output-directory> OR --embed-output <path>")
    source_apk = Path(args.apk_path).resolve()
    output_dir = Path(args.output_directory).resolve()
    if not source_apk.is_file():
        fail(f"APK does not exist: {source_apk}")
    expected_sha = os.environ.get("GITHUB_SHA", "")
    checked_out_sha = git("rev-parse", "HEAD")
    if expected_sha and checked_out_sha != expected_sha:
        fail(f"checkout SHA mismatch: expected {expected_sha!r}, got {checked_out_sha!r}")
    badging = subprocess.check_output([locate_aapt(), "dump", "badging", str(source_apk)], text=True, stderr=subprocess.STDOUT)
    package_match = re.search(r"^package: name='([^']+)' versionCode='([^']+)' versionName='([^']*)'", badging, re.MULTILINE)
    if not package_match:
        fail("aapt could not read package/version metadata from APK")
    application_id, version_code_text, version_name = package_match.groups()
    if application_id != gradle_value(Path("app/build.gradle.kts").read_text(encoding="utf-8"), r'^\s*applicationId\s*=\s*["\']([^"\']+)["\']', "applicationId"):
        fail("APK applicationId does not match Gradle applicationId")
    if version_code_text != gradle_value(Path("app/build.gradle.kts").read_text(encoding="utf-8"), r'^\s*versionCode\s*=\s*(\d+)', "versionCode"):
        fail("APK versionCode does not match Gradle versionCode")
    if version_name != gradle_value(Path("app/build.gradle.kts").read_text(encoding="utf-8"), r'^\s*versionName\s*=\s*["\']([^"\']+)["\']', "versionName"):
        fail("APK versionName does not match Gradle versionName")
    label_match = re.search(r"^application-label:'(.*)'$", badging, re.MULTILINE)
    output_dir.mkdir(parents=True, exist_ok=True)
    final_apk = output_dir / "app-debug.apk"
    shutil.copy2(source_apk, final_apk)
    digest = hashlib.sha256(final_apk.read_bytes()).hexdigest()
    record = build_record(
        embedded=False, digest=digest, size_bytes=final_apk.stat().st_size,
        app_label=label_match.group(1) if label_match else "Superd Guard",
        application_id=application_id, version_code=int(version_code_text), version_name=version_name
    )
    (output_dir / "app-debug.provenance.json").write_text(json.dumps(record, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    (output_dir / "app-debug.sha256").write_text(f"{digest}  app-debug.apk\n", encoding="utf-8")
    print(f"APK provenance generated: {digest} ({final_apk.stat().st_size} bytes)")

if __name__ == "__main__":
    main()
