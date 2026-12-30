# bash look.sh name start length fps : lays a film out, 18 frames in a row
cd "$(dirname "$0")"; ffmpeg -v error -y -ss $2 -t $3 -i tmp/$1.mp4 -vf "fps=$4,scale=110:-1,tile=18x${5:-2}" -frames:v 1 tmp/$1-$2.png
