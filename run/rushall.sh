# rushall.sh [rush]: every hero holds the left button 3 s at a zombie, at the lag up.sh set, with Kitsune Rush (dev rush) if
# "rush" is given: what the client showed against what the server answered and refused (pvp ownshots stats)
D="py -I tools/dev.py"
$D "pvp ownshots on" "cmd effect clear @s" "cmd time set noon" >/dev/null
for h in ${HEROES:-sigma dva kiriko lucio jetpack_cat mercy lifeweaver ana sombra brigitte illari juno sojourn pharah tracer cassidy junkrat torbjorn ashe widowmaker moira}; do
  $D "cmd kill @e[type=!player]" "cmd tp @s 0.5 -60 0.5 0 0" "cmd changehero $h" "sleep 1.3" "cmd summon zombie 0.5 -60 12.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Invulnerable:1b}" >/dev/null
  [ "$1" = rush ] && $D "rush 6" >/dev/null
  $D "sleep 0.3" "pvp ownshots stats" "sleep 0.3" "key secondary_fire down" "sleep 3" "key secondary_fire up" "sleep 1.2" "pvp ownshots stats" "sleep 0.6" >/dev/null
  echo "$h: $(grep OWNSHOTS run/client.log | tail -1 | grep -oE '[0-9]+ answered [0-9]+ refused [0-9]+ unshown [0-9]+, -?[0-9]+ ms ahead')"
done
