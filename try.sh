# bash try.sh name : builds, installs, opens and photographs it on the phone
cd "$(dirname "$0")"; a() { MSYS_NO_PATHCONV=1 ../platform-tools/adb.exe "$@"; }
node build.mjs 2>&1 | grep -v "^Note\|scheme\|Verifies"; a install -r out/black-hole-c11.apk | tail -1
a shell "input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard; logcat -c; am start -W -n op.blackhole/.Home | grep -E 'Status|TotalTime|Error'" 2>/dev/null
sleep ${2:-5}; a exec-out screencap -p > tmp/shot/$1.png; a logcat -d -s BlackHole:V AndroidRuntime:E '*:F' | tail -${3:-14}
