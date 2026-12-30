# waits until nobody touched the phone for 9 s; gives up after about 50 s
cd "$(dirname "$0")"; for i in 1 2 3 4 5; do n=$(MSYS_NO_PATHCONV=1 timeout 12 ../platform-tools/adb.exe shell "timeout 9 getevent -lt" 2>/dev/null | grep -cE "BTN_TOUCH|TRACKING_ID|KEY_"); [ "$n" = 0 ] && { echo idle; exit 0; }; echo "touched ($n)"; done; exit 1
