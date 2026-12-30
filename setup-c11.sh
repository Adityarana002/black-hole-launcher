# Turns on what Black Hole needs on the C11. All of it is for this one app and can be undone in Settings.
cd "$(dirname "$0")"; a() { MSYS_NO_PATHCONV=1 ../platform-tools/adb.exe "$@"; }
a shell 'P=op.blackhole
settings put secure enabled_accessibility_services $P/.Shade; settings put secure accessibility_enabled 1
cmd notification allow_listener $P/op.blackhole.Notes; cmd notification allow_dnd $P
appops set $P WRITE_SETTINGS allow; pm grant $P android.permission.WRITE_SECURE_SETTINGS
sleep 2; settings get secure enabled_accessibility_services; settings get secure enabled_notification_listeners; dumpsys accessibility | grep -E "Bound services|Enabled services" ; appops get $P WRITE_SETTINGS'
