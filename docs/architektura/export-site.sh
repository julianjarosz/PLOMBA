#!/bin/sh
# Generuje statyczną stronę z modelem C4 do folderu site/.
# Eksport idzie z workspace.json (eksport z DSL gubi ręczny układ).
# Działa na macOS i Linuksie (także w GitHub Actions).
set -e
cd "$(dirname "$0")"

rm -rf site
docker run --rm --user "$(id -u):$(id -g)" -v "$PWD":/usr/local/structurizr structurizr/structurizr \
    export -w /usr/local/structurizr/workspace.json -f static -o /usr/local/structurizr/site

# Łatka: przyciski zoomu, kółko i gest szczypania.
cp site-extras/plomba-zoom.js site/js/
perl -0pi -e 's#</body>#<script src="js/plomba-zoom.js"></script>\n</body>#' site/index.html
grep -q plomba-zoom.js site/index.html
echo "Gotowe: site/index.html"
