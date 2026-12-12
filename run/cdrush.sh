# cdrush.sh <hero> <key> <field>: the ability's cooldown left 2 s after its use, without Rush and in it (dev rush)
D="py -I tools/dev.py"
$D "cmd kill @e[type=!player]" "cmd tp @s 0.5 -60 0.5 0 0" "cmd changehero $1" "sleep 1.3" >/dev/null
for m in none rush; do
  $D "cmd overcraft reset" "sleep 0.5" >/dev/null
  [ $m = rush ] && $D "rush 8" >/dev/null
  $D "key $2 tap" "sleep 0.3" >/dev/null; a=$($D state | grep -oE "\"$3\": [0-9.-]+" | grep -oE '[0-9.-]+$')
  sleep 2; b=$($D state | grep -oE "\"$3\": [0-9.-]+" | grep -oE '[0-9.-]+$')
  echo "$1 $2 $m: $3 $a -> $b after 2 s"
  $D "cmd tp @s 0.5 -60 0.5 0 0" "sleep 3" >/dev/null
done
