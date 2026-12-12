# mobhit.sh <label> [weapon key]: one zombie hits the standing hero for 6 s at noon; each change of health printed
D="py -I tools/dev.py"
$D "cmd time set noon" "cmd kill @e[type=!player]" "cmd effect clear @s" "sleep 0.5" >/dev/null
[ -n "$2" ] && $D "key $2 tap" "sleep 0.8" >/dev/null
$D "cmd effect give @s minecraft:fire_resistance 30 0 true" "cmd summon zombie ~ ~ ~1.5 {PersistenceRequired:1b,equipment:{head:{id:\"minecraft:leather_helmet\",count:1}}}" >/dev/null
last=""; echo -n "$1:"; for i in $(seq 30); do h=$($D state | grep -oE '"health": [0-9.]*' | cut -d' ' -f2); [ "$h" != "$last" ] && echo -n " $h"; last=$h; sleep 0.15; done; echo
$D "cmd kill @e[type=zombie]" >/dev/null
