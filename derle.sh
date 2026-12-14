#!/data/data/com.termux/files/usr/bin/bash
cd ~/kavra
REPO=$(gh repo view --json nameWithOwner -q .nameWithOwner)
SHA=$(git rev-parse HEAD)
echo "Repo: $REPO"
ID=""
for i in 1 2 3 4 5 6 7 8 9 10 11 12; do
  ID=$(gh run list --commit "$SHA" -L1 --json databaseId -q '.[0].databaseId' 2>/dev/null)
  [ -n "$ID" ] && break
  if [ "$i" = 4 ]; then echo "Calisma yok, elle baslatiliyor..."; gh workflow run build.yml --ref main; fi
  echo "Calisma araniyor ($i/12)..."
  sleep 10
done
if [ -z "$ID" ]; then
  echo "Calisma bulunamadi. Tarayicida kontrol et: https://github.com/$REPO/actions"
  exit 1
fi
echo "Derleme $ID izleniyor..."
while true; do
  S=$(gh run view "$ID" --json status,conclusion -q '.status+" "+.conclusion')
  echo "$(date +%H:%M:%S) $S"
  case "$S" in completed*) break;; esac
  sleep 20
done
if [ "$S" = "completed success" ]; then
  rm -rf ~/kavra-apk
  gh run download "$ID" -n kavra-apk -D ~/kavra-apk
  D=$(find ~/kavra-apk -name '*debug*.apk' | head -1)
  R=$(find ~/kavra-apk -name '*release*.apk' | head -1)
  cp "$D" ~/storage/downloads/kavra.apk
  [ -n "$R" ] && cp "$R" ~/storage/downloads/kavra-kucuk.apk
  echo "HAZIR: Downloads/kavra.apk"
  su -c "cp ~/storage/downloads/kavra.apk /data/local/tmp/kavra.apk && pm install -r -d /data/local/tmp/kavra.apk && rm /data/local/tmp/kavra.apk"
else
  echo "=== HATA OZETI (bunu bana yapistir) ==="
  gh run view "$ID" --log-failed | cut -f3- | cut -d' ' -f2- | grep -E "AndroidManifest|Manifest|What went wrong|^e: |error:|Execution failed|Could not|Unresolved|not found|FAILURE" -A4 | head -50
fi
