# junomelee.sh <runs>: Juno's rounds spent with the left button held 0.95 s, with a quick melee 0.1 s in and without (synced ammo)
D="py -I tools/dev.py"
ammo(){ $D state | grep -oE '"primaryAmmo": [0-9-]+' | grep -oE '[0-9-]+$'; }
$D "cmd kill @e[type=!player]" "cmd tp @s 0.5 -60 0.5 180 0" "cmd changehero juno" "sleep 1.3" >/dev/null
for r in $(seq $1); do for m in none melee; do
  $D "cmd overcraft reset" "sleep 1.5" >/dev/null; a=$(ammo)
  if [ $m = melee ]; then $D "key secondary_fire down" "sleep 0.1" "key quick_melee tap" "sleep 0.85" "key secondary_fire up" "sleep 0.3" >/dev/null
  else $D "key secondary_fire down" "sleep 0.95" "key secondary_fire up" "sleep 0.3" >/dev/null; fi
  b=$(ammo); echo "run $r $m: $a -> $b, spent $((a-b))"
done; done
