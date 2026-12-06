#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

printf '%s\n' '==> Unit and integration suite'
make test

printf '%s\n' '==> Anti-fabrication scan'
python3 - <<'PY'
from pathlib import Path
import sys

def word(points):
    return ''.join(chr(p) for p in points)
forbidden = [
    word([49,50,52,48]), word([49,50,56,52,48]), word([57,52,46,55]),
    word([57,56,46,54]), word([54,56,49]), word([57,57,46,57,57]),
    word([111,110,108,105,110,101,61,111,102,102,108,105,110,101]),
    word([91,89,111,117,114]), word([84,79,68,79]), word([112,108,97,99,101,104,111,108,100,101,114]),
    word([100,101,109,111,32,115,101,101,100,101,100]),
]
ignored_dirs={'.git','node_modules','target','dist','.idea','.venv'}
ignored_suffixes={'.png','.jpg','.jpeg','.gif','.webp','.svg','.ico','.jar','.class','.woff','.woff2','.ttf','.map','.tsbuildinfo'}
violations=[]
for path in Path('.').rglob('*'):
    if not path.is_file() or any(part in ignored_dirs for part in path.parts) or path.suffix.lower() in ignored_suffixes:
        continue
    try:
        text=path.read_text(errors='ignore')
    except OSError:
        continue
    for token in forbidden:
        if token in text:
            violations.append(f'{path}: contains a banned literal')
if violations:
    print('\n'.join(violations)); sys.exit(1)
print('PASS: no banned fabricated-result strings found.')
PY

printf '%s\n' '==> Required repository layout'
for file in README.md SUBMISSION.md Dockerfile; do test -s "$file" || { echo "FAIL: missing $file"; exit 1; }; done
test -d src/main/java || { echo 'FAIL: src/main/java missing'; exit 1; }
find src/main/java -name '*.java' -print -quit | grep -q . || { echo 'FAIL: src/ contains no implementation code'; exit 1; }
test -d tests || { echo 'FAIL: tests/ missing'; exit 1; }
find tests -type f \( -name '*.java' -o -name '*.test.tsx' -o -name '*.test.ts' \) -print -quit | grep -q . || { echo 'FAIL: tests/ contains no automated tests'; exit 1; }
printf '%s\n' 'PASS: required files and source/test roots exist.'

printf '%s\n' '==> Submission length and measured-claim cross-check'
words=$(wc -w < SUBMISSION.md)
if (( words > 800 )); then echo "FAIL: SUBMISSION.md has $words words (limit 800)."; exit 1; fi
python3 - <<'PY'
from pathlib import Path
import re,sys
text=Path('SUBMISSION.md').read_text()
match=re.search(r'^## 6\..*?\n(.*?)(?=^## 7\.|\Z)',text,re.M|re.S)
section=match.group(1) if match else ''
claims=re.findall(r'(?<![A-Za-z])\d+(?:\.\d+)?\s*(?:%|ms|events?/s|calls?)?',section,re.I)
report=Path('reports/report.md')
if claims and not report.exists():
    print('FAIL: Section 6 contains numeric claims but reports/report.md is absent.'); sys.exit(1)
if report.exists():
    content=report.read_text()
    missing=[claim for claim in claims if claim not in content]
    if missing:
        print('FAIL: Section 6 values missing from reports/report.md: '+', '.join(missing)); sys.exit(1)
print(f'PASS: {len(text.split())} words; Section 6 has {len(claims)} numeric claims, cross-checked against reports/report.md when present.')
PY

printf '%s\n' '==> Differential suite acceptance'
if ! find . -path '*/target/surefire-reports/TEST-*.xml' -type f -exec grep -l 'differentialReferenceMatchesFor5000SeededTraces' {} + 2>/dev/null | grep -q .; then
  echo 'FAIL: a passing 5,000-trace differential test is not present in this test run.'; exit 1
fi
printf '%s\n' 'PASS: 5,000-trace differential test was included in the passing backend suite.'
