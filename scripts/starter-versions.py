"""Resolve the expected starter pair independently of CLI caches or offline fallbacks."""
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
print("ORG_GRADLE_PROJECT_templateSdkVersion=" + latest("io/fluxzero/fluxzero-bom", defaults["fluxzeroSdkVersion"]))
print("ORG_GRADLE_PROJECT_templateIdpVersion=" + latest("io/fluxzero/idp/client-bff", defaults["fluxzeroIdpVersion"]))
