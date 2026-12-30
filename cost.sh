# bash cost.sh [seconds] : processor use of the app and of screen drawing, in % of one core
MSYS_NO_PATHCONV=1 "$(dirname "$0")"/../platform-tools/adb.exe shell 'P=$(pidof op.blackhole); S=$(pidof surfaceflinger); G=$(pidof android.hardware.graphics.composer@2.4-service || pgrep -f composer | head -1)
t() { for p in $P $S $G; do awk "{print \$14+\$15}" /proc/$p/stat; done | tr "\n" " "; }
a=$(t); sleep '${1:-15}'; b=$(t); echo "$a | $b" | awk -v n='${1:-15}' "{printf \"app %.1f%%  drawing %.1f%%  composer %.1f%%\n\", (\$5-\$1)/n, (\$6-\$2)/n, (\$7-\$3)/n}"; dumpsys meminfo op.blackhole | grep -E "TOTAL PSS|TOTAL:" '
