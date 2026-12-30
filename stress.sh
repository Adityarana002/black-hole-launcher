# Runs on the phone: hurries the launcher through everything and checks it is still well. Never taps inside the panels or holds an app.
m() { dumpsys meminfo op.blackhole | awk '/TOTAL PSS/{print int($3/1024)" MB"}'; }
h() { am start -n op.blackhole/.Home >/dev/null 2>&1; sleep ${1:-.6}; }
logcat -b crash -c; P=$(pidof op.blackhole); h 3; echo "start pid $P, $(m)"
case $1 in
1) i=0; while [ $i -lt 14 ]; do input swipe 360 1300 360 500 60; input swipe 600 900 100 900 60; input swipe 360 500 360 1300 60; input swipe 150 1000 560 1080 80; input tap 360 806; input swipe 560 1080 150 1000 50; i=$((i+1)); done; h; echo "drawer and ring $(m)";;
2) i=0; while [ $i -lt 12 ]; do input swipe 100 10 100 800 90; input keyevent 4; input swipe 620 10 620 800 90; sleep .2; input keyevent 4; input swipe 620 400 620 900 90; input keyevent 4; i=$((i+1)); done; sleep 1; echo "panels $(m)";;
3) i=0; while [ $i -lt 7 ]; do input keyevent 26; sleep .8; input keyevent 26; sleep .9; input swipe 360 1300 360 500 120; sleep .7; i=$((i+1)); done; echo "lock $(m) $(dumpsys activity activities | grep -m1 topResumed | grep -o 'op.*/[.A-Za-z]*')";;
4) i=0; while [ $i -lt 8 ]; do for a in com.android.settings/.Settings com.android.deskclock/.DeskClock; do am start -n $a >/dev/null 2>&1; sleep .5; input keyevent 3; sleep .3; done; input tap 360 1124; sleep .3; input keyevent 3; sleep .3; input keyevent 187; sleep .2; input keyevent 3; i=$((i+1)); done; h; echo "apps $(m)";;
esac
sleep 2; Q=$(pidof op.blackhole); echo "end pid $Q $([ "$P" = "$Q" ] && echo same) $(m) front: $(dumpsys window | grep mCurrentFocus | sed 's/.*u0 //')"
logcat -d -b crash | grep -E "FATAL|Process|Exception" | head; logcat -d -b events | grep -E "am_anr" | grep blackhole | tail -3
