# torbswap.sh <case> <runs>: Torbjorn at the lag up.sh set: shown / answered / refused / unshown (pvp ownshots stats)
#  gunhold: rivet gun out, left held 2.5 s, hammer (2) at 0.05 s   hammerhold: hammer out, left held 2.5 s, gun (1) at 0.05 s
#  swapmelee: gun out, 2 then V 0.15 s later                    samemelee: hammer out, V and 1 in one tick
D="py -I tools/dev.py"
st(){ $D "pvp ownshots stats" "sleep 0.6" >/dev/null; grep OWNSHOTS run/client.log | tail -1 | grep -oE '[0-9]+ answered [0-9]+ refused [0-9]+ unshown [0-9]+' | tr -cs '0-9' ' '; }
$D "pvp ownshots ${OWN:-on}" "cmd kill @e[type=!player]" "cmd tp @s 0.5 -60 0.5 180 0" "cmd changehero torbjorn" "sleep 1.3" >/dev/null
for r in $(seq $2); do
  case $1 in gunhold|swapmelee) first=weapon_1;; *) first=weapon_2;; esac
  $D "cmd overcraft reset" "sleep 0.8" "key $first tap" "sleep 1.5" >/dev/null; a=($(st))
  case $1 in
    gunhold) $D "key secondary_fire down" "sleep 0.05" "key weapon_2 tap" "sleep 2.45" "key secondary_fire up" "sleep 1.2" >/dev/null;;
    hammerhold) $D "key secondary_fire down" "sleep 0.05" "key weapon_1 tap" "sleep 2.45" "key secondary_fire up" "sleep 1.2" >/dev/null;;
    swapmelee) $D "key weapon_2 tap" "sleep 0.15" "key quick_melee tap" "sleep 1.5" >/dev/null;;
    samemelee) $D "key quick_melee tap" "key weapon_1 tap" "sleep 1.5" >/dev/null;;
  esac
  b=($(st)); echo "$1 run $r: shown $((b[0]-a[0])) answered $((b[1]-a[1])) refused $((b[2]-a[2])) unshown $((b[3]-a[3]))"
done
