import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from convert_quality_reports import convert_reports


class ConvertQualityReportsTest(unittest.TestCase):
    def test_dependency_check_vulnerability_maps_to_direct_dependency(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            pom = root / "pom.xml"
            dependency_report = root / "dependency-check.json"
            spotbugs_report = root / "spotbugs.xml"
            pom.write_text(
                """<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <dependencies>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
  </dependencies>
</project>
""", encoding="utf-8")
            dependency_report.write_text(json.dumps({"dependencies": [{
                "fileName": "jackson-databind-2.21.4.jar",
                "packages": [{"id": "pkg:maven/com.fasterxml.jackson.core/jackson-databind@2.21.4"}],
                "includedBy": [{"reference": "pkg:maven/org.springframework.boot/spring-boot-starter-web@3.5.16"}],
                "vulnerabilities": [{
                    "name": "CVE-2026-54515", "severity": "MEDIUM",
                    "cvssv3": {"baseScore": 9.8}, "description": "Example vulnerability",
                    "references": [{"url": "https://example.test/cve"}],
                }],
            }]}), encoding="utf-8")
            spotbugs_report.write_text("<BugCollection />", encoding="utf-8")

            result = convert_reports(dependency_report, spotbugs_report, pom)
            issue = result["issues"][0]
            self.assertEqual(1, len(result["issues"]))
            self.assertEqual("CVE-2026-54515", issue["ruleId"])
            self.assertEqual("pom.xml", issue["primaryLocation"]["filePath"])
            self.assertEqual(6, issue["primaryLocation"]["textRange"]["startLine"])
            self.assertEqual("BLOCKER", result["rules"][0]["impacts"][0]["severity"])

    def test_spotbugs_issue_uses_source_path_and_line(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            pom = root / "pom.xml"
            dependency_report = root / "dependency-check.json"
            spotbugs_report = root / "spotbugs.xml"
            pom.write_text('<project xmlns="http://maven.apache.org/POM/4.0.0"><dependencies /></project>', encoding="utf-8")
            dependency_report.write_text('{"dependencies": []}', encoding="utf-8")
            spotbugs_report.write_text("""<BugCollection>
  <BugInstance type="NP_NULL_ON_SOME_PATH" priority="1">
    <ShortMessage>Possible null dereference</ShortMessage>
    <LongMessage>A value may be null here.</LongMessage>
    <SourceLine sourcepath="br/com/bytestore/catalog/ProductService.java" start="27" />
  </BugInstance>
</BugCollection>
""", encoding="utf-8")
            result = convert_reports(dependency_report, spotbugs_report, pom)
            self.assertEqual(1, len(result["issues"]))
            location = result["issues"][0]["primaryLocation"]
            self.assertEqual("src/main/java/br/com/bytestore/catalog/ProductService.java", location["filePath"])
            self.assertEqual(27, location["textRange"]["startLine"])
            self.assertEqual("HIGH", result["rules"][0]["impacts"][0]["severity"])

    def test_spotbugs_security_issue_can_be_imported_without_dependency_report(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            pom = root / "pom.xml"
            spotbugs_report = root / "spotbugs.xml"
            pom.write_text("<project />", encoding="utf-8")
            spotbugs_report.write_text("""<BugCollection>
  <BugInstance type="SECURITY_TYPE" category="SECURITY" priority="2">
    <ShortMessage>Security finding</ShortMessage>
    <SourceLine sourcepath="br/com/bytestore/Sample.java" start="5" />
  </BugInstance>
</BugCollection>
""", encoding="utf-8")
            result = convert_reports(None, spotbugs_report, pom)
            self.assertEqual(1, len(result["issues"]))
            impact = result["rules"][0]["impacts"][0]
            self.assertEqual("SECURITY", impact["softwareQuality"])
            self.assertEqual("MEDIUM", impact["severity"])

    def test_empty_reports_produce_valid_empty_generic_report(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            pom = root / "pom.xml"
            dependency_report = root / "dependency-check.json"
            spotbugs_report = root / "spotbugs.xml"
            pom.write_text("<project />", encoding="utf-8")
            dependency_report.write_text('{"dependencies": []}', encoding="utf-8")
            spotbugs_report.write_text("<BugCollection />", encoding="utf-8")
            result = convert_reports(dependency_report, spotbugs_report, pom)
            self.assertEqual({"rules": [], "issues": []}, result)


if __name__ == "__main__":
    unittest.main()
