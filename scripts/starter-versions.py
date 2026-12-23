"""Resolve the expected starter pair independently of CLI caches or offline fallbacks."""
import argparse
import os
import re
import subprocess
import xml.etree.ElementTree as ET
from pathlib import Path


def latest(artifact, baseline):
    url = f"https://packages.fluxzero.io/maven/{artifact}/maven-metadata.xml"
    metadata = ET.fromstring(subprocess.check_output(["curl", "-fsSL", "--retry", "2", "--max-time", "15", url]))
    versions = (v.text.strip() for v in metadata.findall("./versioning/versions/version") if v.text)
    stable = (tuple(map(int, v.split("."))) for v in versions if re.fullmatch(r"(?:0|[1-9][0-9]*)(?:\.(?:0|[1-9][0-9]*)){2}", v))
    floor = tuple(map(int, baseline.split(".")))
    selection = max((v for v in stable if v[0] == floor[0] and v >= floor), default=None)
    if not selection:
        raise ValueError(f"No supported stable release for {artifact} starting at {baseline}")
    return ".".join(map(str, selection))


properties = Path(__file__).resolve().parents[1] / "templates/template-versions.properties"
defaults = dict(line.split("=", 1) for line in properties.read_text().splitlines() if line.startswith("fluxzero"))


def current():
    return (latest("io/fluxzero/fluxzero-bom", defaults["fluxzeroSdkVersion"]),
            latest("io/fluxzero/idp/client-bff", defaults["fluxzeroIdpVersion"]))


def check_project(project, bundled):
    def matches(sdk, idp):
        if (project / "pom.xml").exists():
            build = (project / "pom.xml").read_text()
            return (f"<fluxzero.version>{sdk}</fluxzero.version>" in build and
                    f"<fluxzero-idp.version>{idp}</fluxzero-idp.version>" in build)
        build = (project / "build.gradle.kts").read_text()
        return f'val fluxzeroVersion = "{sdk}"' in build and f'val fluxzeroIdpVersion = "{idp}"' in build

    sdk = os.environ["ORG_GRADLE_PROJECT_templateSdkVersion"]
    idp = os.environ["ORG_GRADLE_PROJECT_templateIdpVersion"]
    if not bundled and not matches(sdk, idp):
        # A package may have shipped between the initial lookup and this project.
        sdk, idp = current()
    if not matches(sdk, idp):
        raise SystemExit(f"Expected SDK {sdk} and IDP client {idp} in {project}")
    print(f"Checking SDK {sdk} and IDP client {idp}")


parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--check", type=Path, help="Verify a generated project")
parser.add_argument("--bundled", action="store_true", help="Require the exact versions selected before the build")
args = parser.parse_args()
if args.check:
    check_project(args.check, args.bundled)
else:
    sdk, idp = current()
    print("ORG_GRADLE_PROJECT_templateSdkVersion=" + sdk)
    print("ORG_GRADLE_PROJECT_templateIdpVersion=" + idp)
