# Runs on the C11 with the picture version and the made-up apps installed. Leaves /sdcard/st-*.png.
s() { screencap -p /sdcard/st-$1.png; }
H() { input keyevent 3; sleep ${1:-2}; }
demo() { am broadcast -a com.android.systemui.demo -e command $* >/dev/null; }
sheet() { input swipe 60 1350 60 1350 800; sleep 1.3; }
settings put global sysui_demo_allowed 1
demo enter; demo clock -e hhmm $(date +%H%M); demo battery -e level 100 -e plugged false; demo network -e wifi show -e level 4 -e fully true; demo network -e mobile hide; demo notifications -e visible false
H 1; H 5; s home
# the list of apps
input tap 360 1420; sleep 2.5; s apps; H 2
# the second universe
input tap 360 830; sleep 6; s second; input tap 360 830; sleep 3
# the rings
input swipe 360 830 360 830 800; sleep 3; s rings; input keyevent 4; sleep 2
# the font page
sheet; input tap 222 1000; sleep 1.5; s font; input keyevent 4; sleep 1.5
