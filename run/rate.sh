# rate.sh <hero> <seconds> <rush|none> <runs>: rounds the server spent with the left button held that long (synced ammo before/after)
D="py -I tools/dev.py"
ammo(){ $D state | grep -oE '"primaryAmmo": [0-9-]+' | grep -oE '[0-9-]+$'; }
$D "cmd kill @e[type=!player]" "cmd tp @s 0.5 -60 0.5 0 0" "cmd changehero $1" "sleep 1.3" >/dev/null
for r in $(seq $4); do
  [ "$3" = rush ] && $D "rush 6" >/dev/null
  $D "sleep 0.3" >/dev/null; a=$(ammo); $D "key secondary_fire down" "sleep $2" "key secondary_fire up" "sleep 0.4" >/dev/null; b=$(ammo)
  echo "$1 $3 ${2}s run $r: ammo $a -> $b, spent $((a-b))"
  $D "key reload tap" "sleep 2.5" >/dev/null
done
