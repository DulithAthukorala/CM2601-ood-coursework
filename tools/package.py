"""CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)

Builds the application submission dist/2522834.zip from the committed app/ folder.

The zip has one root folder, 2522834/, holding everything needed to build, test and run the
application on any desktop with Java 17+ (src, test, lib, data, scripts, README files).
It is made with `git archive`, so only committed files are included: compiled classes (out/),
logs and generated reports are never committed and therefore never packaged, and the line
endings follow .gitattributes (CRLF for .bat files, LF for .sh files).

Usage (from the repository root):  python tools/package.py
"""
import os
import subprocess
import sys
import zipfile

RGU_ID = "2522834"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DIST = os.path.join(ROOT, "dist")
ZIP_PATH = os.path.join(DIST, RGU_ID + ".zip")
EXCLUDED = ("/out/", "/out-test/", "/logs/", "/data/reports/", ".class")


def main():
    if subprocess.run(["git", "status", "--porcelain", "app"], cwd=ROOT,
                      capture_output=True, text=True).stdout.strip():
        print("warning: app/ has uncommitted changes - they are NOT in the zip")
    os.makedirs(DIST, exist_ok=True)
    subprocess.run(["git", "archive", "--format=zip", f"--prefix={RGU_ID}/",
                    "-o", ZIP_PATH, "HEAD:app"], cwd=ROOT, check=True)

    with zipfile.ZipFile(ZIP_PATH) as z:
        names = z.namelist()
        bad = [n for n in names if any(x in n for x in EXCLUDED)]
        if bad:
            sys.exit(f"error: build output found in the zip: {bad[:5]}")
        files = [n for n in names if not n.endswith("/")]
        java = [n for n in files if n.endswith(".java")]
        unnamed = [n for n in java if RGU_ID not in z.read(n).decode("utf-8")[:400]]
        if unnamed:
            sys.exit(f"error: .java files without the name/ID header: {unnamed}")
        bat_crlf = all(b"\r\n" in z.read(n) for n in files if n.endswith(".bat"))
    print(f"{ZIP_PATH}: {len(files)} files ({len(java)} .java, all with the name/ID header), "
          f"{os.path.getsize(ZIP_PATH) // 1024} KB, .bat files CRLF: {bat_crlf}")


if __name__ == "__main__":
    main()
