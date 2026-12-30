# bash film.sh name seconds "phone commands" start length fps [columns] : films at half size and lays the frames out, for judging movement
cd "$(dirname "$0")"; a() { MSYS_NO_PATHCONV=1 ../platform-tools/adb.exe "$@"; }
a shell "screenrecord --bit-rate 12000000 --time-limit $2 --size 360x800 /sdcard/bh.mp4 & sleep 1.2; $3; wait" >/dev/null 2>&1; a pull /sdcard/bh.mp4 tmp/$1.mp4 >/dev/null; a shell rm /sdcard/bh.mp4
ffmpeg -v error -y -ss $4 -t $5 -i tmp/$1.mp4 -vf "fps=$6,scale=180:-1,tile=${7:-10}x2" -frames:v 1 tmp/$1.png
