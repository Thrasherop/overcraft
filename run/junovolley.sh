# junovolley.sh <runs>: Juno, left button held with a quick melee 0.1 s in: when her second volley starts (ammo below 168), in s after the press
D="py -I tools/dev.py"
$D "cmd kill @e[type=!player]" "cmd tp @s 0.5 -60 0.5 180 0" "cmd changehero juno" "sleep 1.3" >/dev/null
for r in $(seq $1); do for m in none melee; do
  $D "cmd overcraft reset" "sleep 1.5" >/dev/null
  t0=$(date +%s%N)
  if [ $m = melee ]; then $D "key secondary_fire down" "sleep 0.1" "key quick_melee tap" >/dev/null; else $D "key secondary_fire down" "sleep 0.1" >/dev/null; fi
  second=""
  while [ $(( ($(date +%s%N)-t0)/1000000 )) -lt 2000 ]; do
    a=$($D state | grep -oE '"primaryAmmo": [0-9-]+' | grep -oE '[0-9-]+$')
    if [ -n "$a" ] && [ "$a" -lt 168 ]; then second=$(( ($(date +%s%N)-t0)/1000000 )); break; fi
  done
  $D "key secondary_fire up" "sleep 0.5" >/dev/null
  echo "run $r $m: second volley by ${second:-none} ms"
done; done
