s() { screencap -p /sdcard/st-$1.png; }
demo() { am broadcast -a com.android.systemui.demo -e command $* >/dev/null; }
sheet() { input keyevent 3; sleep 1.5; input swipe 60 1350 60 1350 800; sleep 1.3; }
sheet; input tap 90 1000; sleep 1; input tap 114 1155; sleep 1; input tap 360 1000; sleep 1.2; input tap 442 1155; sleep 4; input tap 492 1000; sleep 1.2; input tap 140 1155; sleep 1; input tap 360 1360; sleep 1; input keyevent 4; sleep 2.5; demo clock -e hhmm $(date +%H%M); s white; 
sheet; input tap 360 1000; sleep 1.2; input tap 278 1155; sleep 4; input keyevent 4; sleep 2.5; demo clock -e hhmm $(date +%H%M); s sky; sleep 2; s sky2
sheet; input tap 492 1000; sleep 1.2; input tap 140 1155; sleep 1; input tap 360 1360; sleep 1; input tap 360 1000; sleep 1.2; input tap 114 1155; sleep 3; input keyevent 4; sleep 1
am start -n op.blackhole/.Hub >/dev/null; sleep 2; input tap 572 1060; sleep 2; demo clock -e hhmm $(date +%H%M); input keyevent 3; sleep 2.5; s home1; sleep 1.5; s home2; sleep 1.5; s home3; sleep 1.5; s home4
