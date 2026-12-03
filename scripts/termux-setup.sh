#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

pkg update -y
pkg install -y git gh openjdk-17

echo "Termux environment ready for Ares Client."
echo "Next steps:"
echo "  1. bash scripts/generate-keystore.sh"
echo "  2. gh auth login"
echo "  3. gh repo create ares-client --public --source=. --remote=origin --push"
echo "  4. Add KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD in GitHub Secrets"
echo "  5. git tag v1.0.0 && git push origin v1.0.0"
