demo() { am broadcast -a com.android.systemui.demo -e command $* >/dev/null; }
settings put global sysui_demo_allowed 1; demo enter; demo clock -e hhmm $(date +%H%M); demo battery -e level 100 -e plugged false; demo network -e wifi show -e level 4 -e fully true; demo network -e mobile hide; demo notifications -e visible false
input keyevent 3; sleep 1.5; input swipe 60 1350 60 1350 800; sleep 1.3; input tap 492 1000; sleep 1.2; input tap 140 1155; sleep 1; input tap 360 1360; sleep 1; input tap 360 1000; sleep 1.2; input tap 114 1155; sleep 3; input keyevent 4; sleep 3
screenrecord --bit-rate 40000000 --time-limit 16 /sdcard/st-fall.mp4 & sleep 3
for i in 1 2 3; do input tap 300 1100 & input tap 420 1100 & input tap 200 1070; sleep 1.6; input keyevent 3; sleep 2; done; wait
demo exit; settings delete global sysui_demo_allowed >/dev/null
