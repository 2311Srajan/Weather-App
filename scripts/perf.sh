#!/usr/bin/env bash
# Compares APK size and cold start of two release APKs on a connected emulator.
# Usage: scripts/perf.sh before.apk after.apk
set -eu
APP=com.srajan.weather
RUNS=15
mkdir -p perf; : > perf/raw.txt
adb shell settings put global hide_error_dialogs 1
adb logcat -c
measure() { # name apk
  adb uninstall $APP >/dev/null 2>&1 || true
  adb install -r "$2" >/dev/null
  # The first three launches after an install are warm-up and are not counted.
  for i in $(seq 1 $((RUNS + 3))); do
    adb shell am force-stop $APP; sleep 2
    ms=$(adb shell am start -W -n $APP/.MainActivity | tr -d '\r' | awk '/TotalTime/{print $2}')
    if [ "$i" -gt 3 ]; then echo "$1 $ms" >> perf/raw.txt; fi
    sleep 2
  done
}
# Two rounds in swapped order, so a slow spell on the machine does not favour one APK.
measure before "$1"; measure after "$2"
measure after "$2"; measure before "$1"
# R8 can break JSON reading without a crash, so check that the small APK shows a real forecast.
adb uninstall $APP >/dev/null; adb install -r "$2" >/dev/null
adb shell am start -W -n $APP/.MainActivity >/dev/null
forecast=missing
for _ in $(seq 1 20); do
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
  if adb shell cat /sdcard/ui.xml | grep -q "Humidity"; then forecast=shown; break; fi
  sleep 3
done
echo "PERF forecast in the small APK: $forecast"
adb logcat -d -s AndroidRuntime:E > perf/crashes.txt
python3 - "$1" "$2" <<'PY' | tee perf/result.txt
import os, statistics, sys
runs = {"before": [], "after": []}
for line in open("perf/raw.txt"):
    name, ms = line.split(); runs[name].append(int(ms))
for name, apk in zip(("before", "after"), sys.argv[1:]):
    r = sorted(runs[name])
    print(f"PERF {name}: apk={os.path.getsize(apk)} bytes, cold start median={statistics.median(r)} ms, min={r[0]}, max={r[-1]}, n={len(r)}")
print("PERF crashes:", open("perf/crashes.txt").read().count("FATAL EXCEPTION"))
PY
[ "$forecast" = shown ]
