# torbover.sh <runs>: Torbjorn's rivet gun held 3 s in Overload at the lag up.sh set: shown / answered / refused / unshown
D="py -I tools/dev.py"
st(){ $D "pvp ownshots stats" "sleep 0.6" >/dev/null; grep OWNSHOTS run/client.log | tail -1 | grep -oE '[0-9]+ answered [0-9]+ refused [0-9]+ unshown [0-9]+' | tr -cs '0-9' ' '; }
$D "pvp ownshots on" "cmd kill @e[type=!player]" "cmd tp @s 0.5 -60 0.5 180 0" "cmd changehero torbjorn" "sleep 1.3" "key weapon_1 tap" "sleep 1" >/dev/null
for r in $(seq $1); do
  $D "cmd overcraft reset" "sleep 1" "key ability_2 tap" "sleep 0.7" >/dev/null; a=($(st))
  $D "key secondary_fire down" "sleep 3" "key secondary_fire up" "sleep 1" >/dev/null; b=($(st))
  echo "run $r ($($D state | grep -oE '"mode": [0-9]+')): shown $((b[0]-a[0])) answered $((b[1]-a[1])) refused $((b[2]-a[2])) unshown $((b[3]-a[3]))"
done
