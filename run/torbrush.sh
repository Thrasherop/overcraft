# torbrush.sh: Torbjorn in Kitsune Rush (dev rush) and Overload, the hammer held 4 s at the lag up.sh set: shown vs answered
D="py -I tools/dev.py"
$D "pvp ownshots on" "pvp ownshots stats" "key weapon_2 tap" "sleep 1" "rush 8" "key ability_2 tap" "sleep 0.8" >/dev/null
$D state | grep -oE '"(rushed|mode)": [^,}]*' | tr '\n' ' '
$D "key secondary_fire down" "sleep 4" "key secondary_fire up" "sleep 1" "pvp ownshots stats" >/dev/null
sleep 1; grep OWNSHOTS run/client.log | tail -1 | cut -c60-200
