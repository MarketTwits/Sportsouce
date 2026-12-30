# Sourced from the repository root by Xcode and verify.sh.
if [ -n "${SPORTSAUCE_JAVA_HOME:-}" ]; then
  JAVA_HOME="$SPORTSAUCE_JAVA_HOME"
else
  JAVA_HOME=$(/usr/libexec/java_home -v 21) || { echo "error: Install a JDK 21 or set SPORTSAUCE_JAVA_HOME" >&2; exit 1; }
fi
export JAVA_HOME
if ! "$JAVA_HOME/bin/java" -version 2>&1 | grep -Eq 'version "21([."]|-)'; then
  echo "error: SPORTSAUCE_JAVA_HOME must point to a JDK 21 home" >&2
  exit 1
fi
echo "SportSauce JDK 21: $JAVA_HOME"
python3 instances/app-ios/Config/preflight.py
