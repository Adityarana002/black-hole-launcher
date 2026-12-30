# bash gestures-c11.sh ours|android|lineage : (android = Android's own swipes with our short line) who handles swipes from the bottom on the C11, and whose line shows there. "lineage" undoes it. Needs the USB cable; adb is root only while this runs.
cd "$(dirname "$0")"; a() { MSYS_NO_PATHCONV=1 ../platform-tools/adb.exe "$@"; }
C=com.android.launcher3/com.android.quickstep.TouchInteractionService
a root >/dev/null; sleep 2; a wait-for-device
[ "$1" = android ] && a shell "pm enable $C; content insert --uri content://lineagesettings/system --bind name:s:navigation_bar_hint --bind value:s:0"
[ "$1" = lineage ] && a shell "pm enable $C; content insert --uri content://lineagesettings/system --bind name:s:navigation_bar_hint --bind value:s:1"
[ "$1" = ours ] && a shell "pm disable $C; content insert --uri content://lineagesettings/system --bind name:s:navigation_bar_hint --bind value:s:1"
a unroot >/dev/null; sleep 2; a wait-for-device
a shell 'whoami; cmd package query-services --brief -a android.intent.action.QUICKSTEP_SERVICE | tail -1'
