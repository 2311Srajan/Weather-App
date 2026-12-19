#!/usr/bin/env bash
# Runs the real app on a connected emulator and saves screenshots to shots/.
set -eu
APP=com.srajan.weather
mkdir -p shots
shot() { adb exec-out screencap -p > "shots/$1.png"; }
start() { adb shell am force-stop $APP; adb shell am start -W -n $APP/.MainActivity >/dev/null; }

adb shell settings put global hide_error_dialogs 1
adb shell input keyevent KEYCODE_BACK; sleep 1
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd connectivity airplane-mode enable; sleep 5
start; sleep 4; shot 1-first-launch-offline
adb shell cmd connectivity airplane-mode disable; sleep 15
start; sleep 12; shot 2-forecast
start; sleep 8
adb shell input tap 400 280; sleep 2; adb shell input text Mumbai; sleep 6; shot 4-search
start; sleep 8
adb shell cmd connectivity airplane-mode enable; sleep 5
start; sleep 5; shot 5-offline-saved-forecast
adb shell cmd connectivity airplane-mode disable
