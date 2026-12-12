# torbult.sh <runs>: Torbjorn, hammer out, Molten Core (Q) then V 0.05 s later, at the lag up.sh set: shown / answered / refused / unshown
D="py -I tools/dev.py"
st(){ $D "pvp ownshots stats" "sleep 0.6" >/dev/null; grep OWNSHOTS run/client.log | tail -1 | grep -oE '[0-9]+ answered [0-9]+ refused [0-9]+ unshown [0-9]+' | tr -cs '0-9' ' '; }
$D "pvp ownshots ${OWN:-on}" "cmd kill @e[type=!player]" "cmd tp @s 0.5 -60 0.5 180 0" "cmd changehero torbjorn" "sleep 1.3" >/dev/null
for r in $(seq $1); do
  $D "cmd overcraft reset" "sleep 0.8" "key weapon_2 tap" "sleep 1" "cmd overcraft ult" "sleep 0.8" >/dev/null; a=($(st))
  $D "key ultimate tap" "sleep 0.05" "key quick_melee tap" "sleep 2" >/dev/null
  b=($(st)); echo "run $r: shown $((b[0]-a[0])) answered $((b[1]-a[1])) refused $((b[2]-a[2])) unshown $((b[3]-a[3]))"
done
