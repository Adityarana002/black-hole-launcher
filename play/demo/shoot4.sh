s() { screencap -p /sdcard/st-$1.png; }
demo() { am broadcast -a com.android.systemui.demo -e command $* >/dev/null; }
D() { demo enter; demo clock -e hhmm $(date +%H%M); demo battery -e level 100 -e plugged false; demo network -e wifi show -e level 4 -e fully true; demo network -e mobile hide; demo notifications -e visible false; }
sheet() { input keyevent 3; sleep 1.5; input swipe 60 1350 60 1350 800; sleep 1.3; }
D; input keyevent 3; sleep 4
screenrecord --bit-rate 40000000 --time-limit 8 /sdcard/st-fall.mp4 & sleep 3.5; input tap 400 1110; sleep 2; input keyevent 3; wait; sleep 1
sheet; input tap 360 1000; sleep 1.2; input tap 278 1155; sleep 3.5; input tap 492 1000; sleep 1.2; input tap 140 1155; sleep 1; input tap 360 1360; sleep 1; input keyevent 4; sleep 2.5
for i in 1 2 3 4; do demo clock -e hhmm $(date +%H%M); s sky$i; sleep 1.6; done
demo exit; settings delete global sysui_demo_allowed >/dev/null
