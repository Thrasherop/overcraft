# lwmelee.sh on|off: two Quick Melees at a zombie in reach, two at the air, at the lag up.sh set
D="py -I tools/dev.py"
$D "pvp ownshots $1" "heard" >/dev/null
$D "cmd kill @e[type=zombie]" "cmd tp @s 0.5 -60 0.5 0 0" "cmd summon zombie 0.5 -60 2.3 {NoAI:1b,Silent:1b}" "sleep 0.5" \
   "key quick_melee tap" "sleep 1.2" "key quick_melee tap" "sleep 1.2" "cmd kill @e[type=zombie]" "sleep 0.3" \
   "key quick_melee tap" "sleep 1.2" "key quick_melee tap" "sleep 1.2" "pvp ownshots stats" >/dev/null
grep OWNSHOTS run/client.log | tail -1 | cut -c60-200
$D "heard" | py -I -c "import sys,re,collections;t=sys.stdin.read();print(collections.Counter(re.findall(r'((?:melee|lifeweaver)[a-z_.0-9]*) ->',t)))"
