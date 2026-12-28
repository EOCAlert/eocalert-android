#!/usr/bin/env bash
# Check the formatting and the code, run the tests, and build the app.
#   scripts/shared/check.sh
# Run it before pushing. To fix the formatting: ./gradlew spotlessApply
#
# ALSO RUN BY CI (.github/workflows/ci.yml): keep it working without
# the local-android folder. Scripts for your computer only go in scripts/ instead.

# set: how bash runs this script.
#   -e            stop at the first command that fails
#   -u            treat an unset variable as a mistake, and stop
#   -o pipefail   a pipeline fails if any command in it fails
set -euo pipefail
cd "$(dirname "$0")/../.."

# Where Android Studio installs the Android SDK on a Mac, unless set otherwise.
if [ -z "${ANDROID_HOME:-}" ] && [ -d "$HOME/Library/Android/sdk" ]; then
  export ANDROID_HOME="$HOME/Library/Android/sdk"
fi

# ./gradlew: Gradle, the Android build tool, at the version this project uses.
#   --quiet              print only errors
#   spotlessCheck        report formatting that doesn't follow the rules
#   lintDebug            Android's own checks of the code and layouts
#   testDebugUnitTest    run the tests
#   assembleDebug        build the app
# ( ... ): a subshell, so the setting inside it ends with it.
#   set -x   show the command before running it
(set -x; ./gradlew --quiet spotlessCheck lintDebug testDebugUnitTest assembleDebug)
echo "All checks passed."
