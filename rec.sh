# bash rec.sh name seconds "phone commands" start length fps : films the phone and cuts it into a sheet
cd "$(dirname "$0")"; a() { MSYS_NO_PATHCONV=1 ../platform-tools/adb.exe "$@"; }
a shell "screenrecord --time-limit $2 --size 360x800 /sdcard/bh.mp4 & sleep 1.2; $3; wait" >/dev/null; a pull /sdcard/bh.mp4 tmp/$1.mp4 >/dev/null; a shell rm /sdcard/bh.mp4
ffmpeg -v error -y -ss $4 -t $5 -i tmp/$1.mp4 -vf "fps=$6,scale=225:-1,tile=8x2" -frames:v 1 tmp/$1.png
