# torb.sh on|off: Torbjorn at the added lag up.sh set: swap to the hammer, hold fire, melee, swap back, hold fire, melee, reload
D="py -I tools/dev.py"
$D "pvp ownshots $1" "heard" "pvp ownshots stats" >/dev/null
$D "key weapon_2 tap" "sleep 1" "key secondary_fire down" "sleep 1.5" "key secondary_fire up" "sleep 0.7" "key quick_melee tap" "sleep 1" \
   "key weapon_1 tap" "sleep 1" "key secondary_fire down" "sleep 1" "key secondary_fire up" "sleep 1.2" "key quick_melee tap" "sleep 1.3" "key reload tap" "sleep 2" >/dev/null
$D "pvp ownshots stats" | cut -c1-300
$D "heard" | py -I -c "import sys,re,collections;t=sys.stdin.read();print(collections.Counter(re.findall(r'(torbjorn[a-z_.]*|melee[a-z_.]*|quick[a-z_.]*) ->',t)))"
