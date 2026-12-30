s() { screencap -p /sdcard/st-$1.png; }
demo() { am broadcast -a com.android.systemui.demo -e command $* >/dev/null; }
sheet() { input keyevent 3; sleep 1.5; input swipe 60 1350 60 1350 800; sleep 1.3; }
demo clock -e hhmm $(date +%H%M); input keyevent 3; sleep 1.5
screenrecord --bit-rate 40000000 --time-limit 14 /sdcard/st-fall.mp4 & sleep 6; input tap 360 1420; sleep 2.2; input tap 440 1375; sleep 5; wait
input keyevent 3; sleep 2
sheet; input tap 360 1000; sleep 1.2; input tap 114 1360; sleep 4; input tap 492 1000; sleep 1.2; s w; input tap 140 1155; sleep 1; input tap 360 1360; sleep 1; input keyevent 4; sleep 2.5; demo clock -e hhmm $(date +%H%M); s light1; sleep 2; s light2; sleep 2; s light3
sheet; input tap 492 1000; sleep 1.2; input tap 140 1155; sleep 1; input tap 360 1360; sleep 1; input tap 360 1000; sleep 1.2; input tap 442 1360; sleep 4; input tap 90 1000; sleep 1.2; input tap 606 1155; sleep 1.5; input keyevent 4; sleep 2.5; demo clock -e hhmm $(date +%H%M); s dusk1; sleep 2; s dusk2; sleep 2; s dusk3
