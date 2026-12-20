#!/bin/bash
# Launches Minecraft with the mod for each given version (headless, software OpenGL) and runs
# the in-game check in SmokeTest.java. Needs Xvfb and Mesa. Usage: ./smoketest.sh 26.3 1.21.11 ...
# Logs in build/smoketest/.
cd "$(dirname "$0")"
mkdir -p build/smoketest
if [ -z "$DISPLAY" ]; then
  Xvfb :97 -screen 0 1280x720x24 +extension GLX +extension RANDR +render -noreset >/dev/null 2>&1 &
  XVFB=$!
  export DISPLAY=:97
  sleep 2
fi
export LIBGL_ALWAYS_SOFTWARE=1
# 26.x creates its window through SDL; EGL finds a software OpenGL config where GLX may not
export SDL_VIDEO_FORCE_EGL=1
status=0
for v in "$@"; do
  log=build/smoketest/$v.log
  timeout ${SMOKE_TIMEOUT:-600} ./gradlew ":$v:runClient" -Psmoketest --no-parallel -q > "$log" 2>&1
  if grep -q "\[blacklist smoke test\] OK" "$log"; then
    echo "PASS $v"
  else
    echo "FAIL $v ($log)"
    status=1
  fi
done
[ -n "$XVFB" ] && kill $XVFB
exit $status
