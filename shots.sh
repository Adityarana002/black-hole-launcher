# bash shots.sh name "phone commands" [name "phone commands" ...] : runs each step and photographs the result
cd "$(dirname "$0")"; a() { MSYS_NO_PATHCONV=1 ../platform-tools/adb.exe "$@"; }
n=""; while [ $# -gt 1 ]; do a shell "$2"; a exec-out screencap -p > tmp/shot/$1.png; n="$n -i tmp/shot/$1.png"; k=$((k+1)); shift 2; done
f=""; for i in $(seq 0 $((k-1))); do f="$f[$i:v]scale=360:-1,pad=360:800[v$i];"; l="$l[v$i]"; done
[ $k -gt 1 ] && ffmpeg -v error -y $n -filter_complex "$f${l}hstack=$k" -frames:v 1 tmp/shot/sheet.png || cp tmp/shot/$1.png tmp/shot/sheet.png 2>/dev/null
a logcat -d -b crash | tail -${LINES_:-8}
