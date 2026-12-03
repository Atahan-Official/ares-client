#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

KEYSTORE_FILE="ares-release.keystore"
KEY_ALIAS="ares_release"

if ! command -v keytool >/dev/null 2>&1; then
  echo "keytool not found. Install OpenJDK 17 in Termux: pkg install openjdk-17"
  exit 1
fi

keytool -genkeypair -v \
  -keystore "$KEYSTORE_FILE" \
  -alias "$KEY_ALIAS" \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000

echo ""
echo "=== COPY THIS BASE64 STRING TO GITHUB SECRET: KEYSTORE_BASE64 ==="
base64 -w 0 "$KEYSTORE_FILE"
echo ""
echo "================================================================="
echo "Keep $KEYSTORE_FILE safe and NEVER commit it to Git."
