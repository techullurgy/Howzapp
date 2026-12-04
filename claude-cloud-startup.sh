#!/usr/bin/env bash
set -euo pipefail

export HOME=/root
SDK=/root/Android/Sdk

# 1. OpenJDK 25 as the default java
apt-get update
DEBIAN_FRONTEND=noninteractive apt-get install -y openjdk-25-jdk-headless
update-alternatives --set java /usr/lib/jvm/java-25-openjdk-amd64/bin/java

# 2. Android CLI (installs to /root/.local/bin)
curl -fsSL https://dl.google.com/android/cli/latest/linux_x86_64/install.sh | bash
export PATH="$PATH:/root/.local/bin"

# 3. SDK packages: platform-tools (adb) and the android-37 platform
android sdk install platform-tools
android sdk install platforms/android-37.0

# 4. Workaround: AGP looks for platforms/android-37, but the package unpacks as android-37.0
[ -e "$SDK/platforms/android-37" ] || ln -s "$SDK/platforms/android-37.0" "$SDK/platforms/android-37"

# 5. Environment for all future shells
cat > /etc/profile.d/android.sh <<'EOF'
export ANDROID_HOME=/root/Android/Sdk
export PATH="$PATH:/root/.local/bin:/root/Android/Sdk/platform-tools"
EOF
