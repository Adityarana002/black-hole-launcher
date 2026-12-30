# bash oc.sh name : films opening the front planet's app and going home again, 30 frames a second
cd "$(dirname "$0")"; a() { MSYS_NO_PATHCONV=1 ../platform-tools/adb.exe "$@"; }
a shell 'input keyevent 3; sleep .8; input swipe 300 1120 380 1120 200; sleep 1.2; screenrecord --bit-rate 12000000 --time-limit 7 --size 360x800 /sdcard/bh.mp4 & sleep 2.4; input tap 360 1110; sleep 2.2; dumpsys window | grep mCurrentFocus | cut -c1-90; input swipe 360 1595 360 1050 110; wait' ; a pull /sdcard/bh.mp4 tmp/$1.mp4 >/dev/null; a shell rm /sdcard/bh.mp4
# every changed frame with its time
ffmpeg -v error -y -i tmp/$1.mp4 -vf "select='gt(scene,0.012)',showinfo" -f null - 2>&1 | grep -oE "pts_time:[0-9.]+" | tr '\n' ' ' | cut -c1-900; ffprobe -v error -show_entries packet=pts_time -of csv=p=0 tmp/$1.mp4 | sort -n | awk 'NR>1&&$1-p>.03{printf "%.2f+%d ",p,($1-p)*1000}{p=$1}'
