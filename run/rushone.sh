# rushone.sh <hero> <rush|none> <runs>: that hero's left button held 3 s, per run: shown answered refused unshown (deltas)
D="py -I tools/dev.py"
st(){ $D "pvp ownshots stats" "sleep 0.6" >/dev/null; grep OWNSHOTS run/client.log | tail -1 | grep -oE '[0-9]+ answered [0-9]+ refused [0-9]+ unshown [0-9]+' | tr -cs '0-9' ' '; }
$D "cmd kill @e[type=!player]" "cmd tp @s 0.5 -60 0.5 0 0" "cmd changehero $1" "sleep 1.3" "cmd summon zombie 0.5 -60 12.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Invulnerable:1b}" >/dev/null
for r in $(seq $3); do
  [ "$2" = rush ] && $D "rush 6" >/dev/null
  a=($(st)); $D "sleep 0.3" "key secondary_fire down" "sleep 3" "key secondary_fire up" "sleep 1.2" >/dev/null; b=($(st))
  echo "$1 $2 run $r: shown $((b[0]-a[0])) answered $((b[1]-a[1])) refused $((b[2]-a[2])) unshown $((b[3]-a[3]))"
  $D "key reload tap" "sleep 2.5" >/dev/null
done
