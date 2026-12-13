#!/usr/bin/env bash
# Re-sync the bundled site from a clone of hazem-7-deu/german-site.
set -euo pipefail
SRC="${1:?usage: sync-site.sh /path/to/german-site}"
DEST="$(cd "$(dirname "$0")/.." && pwd)/app/src/main/assets/site"
OLD="@import url('https://fonts.googleapis.com/css2?family=Archivo+Black&family=Inter:wght@300;400&display=swap');"
NEW="@import url('fonts.css');"

rm -rf "$DEST/a"
mkdir -p "$DEST"
cp "$SRC/index.html" "$DEST/index.html"
cp -r "$SRC/a" "$DEST/a"

python3 - "$DEST/index.html" "$OLD" "$NEW" <<'PY'
import sys
path, old, new = sys.argv[1], sys.argv[2], sys.argv[3]
s = open(path, encoding='utf-8').read()
if old in s:
    s = s.replace(old, new, 1)
elif new in s:
    pass
else:
    sys.exit('fonts @import not found in index.html: the site changed, update sync-site.sh')
open(path, 'w', encoding='utf-8').write(s)
print('site synced, fonts @import -> local fonts.css')
PY
