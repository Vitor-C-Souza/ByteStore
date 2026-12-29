#!/usr/bin/env python3
"""Convert SpotBugs and OWASP Dependency-Check reports to SonarQube generic issues."""

from __future__ import annotations

import argparse
import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path
from urllib.parse import unquote


def _severity_from_score(score: float | None, fallback: str | None = None) -> str:
    if score is not None:
        if score >= 9.0:
            return "BLOCKER"
        if score >= 7.0:
            return "HIGH"
        if score >= 4.0:
            return "MEDIUM"
        if score > 0:
            return "LOW"
        return "INFO"
    return {
        "CRITICAL": "BLOCKER", "HIGH": "HIGH", "MEDIUM": "MEDIUM",
        "LOW": "LOW", "INFO": "INFO",
    }.get((fallback or "").upper(), "INFO")


def _dependency_score(vulnerability: dict) -> float | None:
    for key in ("cvssv4", "cvssv3", "cvssv2"):
        cvss = vulnerability.get(key) or {}
        value = cvss.get("baseScore", cvss.get("score"))
        if value is not None:
            try:
                return float(value)
            except (TypeError, ValueError):
                pass
    return None


def _maven_artifact(reference: str | None) -> str | None:
    if not reference:
        return None
    match = re.match(r"pkg:maven/[^/]+/([^@?]+)", unquote(reference))
    return match.group(1) if match else None


def _direct_dependency_lines(pom_path: Path) -> dict[str, int]:
    content = pom_path.read_text(encoding="utf-8")
    root = ET.fromstring(content)
    namespace = {"m": "http://maven.apache.org/POM/4.0.0"}
    dependencies = root.find("m:dependencies", namespace)
    if dependencies is None:
        return {}

    lines = content.splitlines()
    result: dict[str, int] = {}
    search_from = 0
    for dependency in dependencies.findall("m:dependency", namespace):
        artifact_node = dependency.find("m:artifactId", namespace)
        if artifact_node is None or not artifact_node.text:
            continue
        artifact = artifact_node.text.strip()
        pattern = re.compile(rf"<artifactId>\s*{re.escape(artifact)}\s*</artifactId>")
        for index in range(search_from, len(lines)):
            if pattern.search(lines[index]):
                result[artifact] = index + 1
                search_from = index + 1
                break
    return result


def _dependency_location_line(dependency: dict, direct_lines: dict[str, int]) -> int:
    for parent in dependency.get("includedBy", []):
        artifact = _maven_artifact(parent.get("reference"))
        if artifact in direct_lines:
            return direct_lines[artifact]
    for package in dependency.get("packages", []):
        artifact = _maven_artifact(package.get("id"))
        if artifact in direct_lines:
            return direct_lines[artifact]
    return 1


def _add_rule(
    rules: dict, engine: str, rule_id: str, name: str, description: str,
    software_quality: str, severity: str, clean_code_attribute: str,
) -> None:
    rules.setdefault(
        (engine, rule_id),
        {
            "id": rule_id,
            "name": name,
            "description": description or name,
            "engineId": engine,
            "cleanCodeAttribute": clean_code_attribute,
            "impacts": [{"softwareQuality": software_quality, "severity": severity}],
        },
    )


def _dependency_issues(report_path: Path, pom_path: Path, rules: dict) -> list[dict]:
    report = json.loads(report_path.read_text(encoding="utf-8"))
    direct_lines = _direct_dependency_lines(pom_path)
    issues: list[dict] = []
    seen: set[tuple[str, str]] = set()

    for dependency in report.get("dependencies", []):
        for vulnerability in dependency.get("vulnerabilities") or []:
            vulnerability_id = vulnerability.get("name") or vulnerability.get("source")
            if not vulnerability_id:
                continue
            package_ids = [
                item.get("id") for item in dependency.get("packages", []) if item.get("id")
            ]
            package_id = package_ids[0] if package_ids else dependency.get("fileName", "unknown")
            dedupe_key = (package_id, vulnerability_id)
            if dedupe_key in seen:
                continue
            seen.add(dedupe_key)

            score = _dependency_score(vulnerability)
            severity = _severity_from_score(score, vulnerability.get("severity"))
            description = (vulnerability.get("description") or "").strip()[:700]
            reference = next(
                (item.get("url") for item in vulnerability.get("references", []) if item.get("url")),
                "",
            )
            _add_rule(
                rules, "OWASP-Dependency-Check", vulnerability_id, vulnerability_id,
                description or f"Dependency vulnerability {vulnerability_id}",
                "SECURITY", severity, "TRUSTWORTHY",
            )

            package = package_id
            version = package.rsplit("@", 1)[1].split("?", 1)[0] if "@" in package else ""
            file_name = dependency.get("fileName") or package
            score_text = f", CVSS {score:.1f}" if score is not None else ""
            message = (
                f"{file_name}{' (' + version + ')' if version else ''}: "
                f"{vulnerability_id}{score_text}. {description}"
            )
            if reference:
                message += f" Reference: {reference}"

            issues.append({
                "ruleId": vulnerability_id,
                "effortMinutes": 15,
                "primaryLocation": {
                    "message": message[:2000],
                    "filePath": "pom.xml",
                    "textRange": {
                        "startLine": _dependency_location_line(dependency, direct_lines)
                    },
                },
            })
    return issues


def _spotbugs_issues(report_path: Path, rules: dict) -> list[dict]:
    root = ET.parse(report_path).getroot()
    issues: list[dict] = []
    for bug in root.findall(".//BugInstance"):
        bug_type = bug.get("type") or "UNKNOWN"
        severity = {"1": "HIGH", "2": "MEDIUM", "3": "LOW"}.get(
            bug.get("priority", "3"), "INFO"
        )
        source_line = bug.find(".//SourceLine")
        if source_line is None:
            continue
        try:
            line_number = max(1, int(source_line.get("start") or "1"))
        except ValueError:
            line_number = 1

        source_path = source_line.get("sourcepath")
        if source_path:
            normalized = source_path.replace("\\", "/").lstrip("/")
            file_path = normalized if normalized.startswith("src/main/java/") else f"src/main/java/{normalized}"
        else:
            source_file = source_line.get("sourcefile")
            class_node = bug.find(".//Class")
            class_name = class_node.get("classname", "") if class_node is not None else ""
            if not source_file or not class_name:
                continue
            top_level_class = class_name.split("$", 1)[0]
            package_path = top_level_class.rsplit(".", 1)[0].replace(".", "/") if "." in top_level_class else ""
            file_path = f"src/main/java/{package_path + '/' if package_path else ''}{source_file}"

        short_message = bug.findtext("ShortMessage") or bug_type
        long_message = bug.findtext("LongMessage") or short_message
        is_security = (bug.get("category") or "").upper() in {"SECURITY", "MALICIOUS_CODE"}
        _add_rule(
            rules, "SpotBugs", bug_type, bug_type, long_message,
            "SECURITY" if is_security else "RELIABILITY", severity,
            "TRUSTWORTHY" if is_security else "CLEAR",
        )
        issues.append({
            "ruleId": bug_type,
            "effortMinutes": 10,
            "primaryLocation": {
                "message": f"{bug_type}: {short_message}",
                "filePath": file_path,
                "textRange": {"startLine": line_number},
            },
        })
    return issues


def convert_reports(dependency_report: Path | None, spotbugs_report: Path, pom_path: Path) -> dict:
    rules: dict = {}
    issues = _dependency_issues(dependency_report, pom_path, rules) if dependency_report is not None else []
    issues.extend(_spotbugs_issues(spotbugs_report, rules))
    return {"rules": list(rules.values()), "issues": issues}


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--dependency-check", type=Path)
    parser.add_argument("--spotbugs", type=Path, required=True)
    parser.add_argument("--pom", type=Path, default=Path("pom.xml"))
    parser.add_argument("--output", type=Path, default=Path("target/sonar-external-issues.json"))
    args = parser.parse_args()
    for report in (args.spotbugs, args.pom):
        if not report.is_file():
            parser.error(f"Required report or file not found: {report}")
    if args.dependency_check is not None and not args.dependency_check.is_file():
        parser.error(f"Dependency-Check report not found: {args.dependency_check}")

    result = convert_reports(args.dependency_check, args.spotbugs, args.pom)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"Generated {args.output}: {len(result['issues'])} issues from {len(result['rules'])} rules.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
