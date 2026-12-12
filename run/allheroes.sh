# allheroes.sh: every hero picked in turn, at a zombie 6 blocks ahead: fire, both abilities; the zombie's health after, and new errors
D="py -I tools/dev.py"
$D "cmd effect clear @s" "cmd gamemode survival" "cmd time set noon" "cmd gamerule natural_health_regeneration true" "cmd difficulty normal" >/dev/null
for h in sigma dva kiriko lucio jetpack_cat mercy lifeweaver ana sombra brigitte illari juno sojourn pharah tracer cassidy junkrat torbjorn ashe widowmaker moira; do
  $D "cmd kill @e[type=zombie]" "cmd tp @s 0.5 -60 0.5 0 0" "cmd changehero $h" "sleep 1.2" "cmd summon zombie 0.5 -60 6.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b}" "sleep 0.3" >/dev/null
  $D "key secondary_fire down" "sleep 1.2" "key secondary_fire up" "sleep 0.3" "key ability_1 tap" "sleep 1" "key ability_2 tap" "sleep 1.5" >/dev/null
  $D "cmd execute as @e[type=zombie,limit=1] run data get entity @s Health" "sleep 0.3" >/dev/null
  hp=$(grep "CHAT" run/client.log | tail -1 | grep -oE "[0-9.]+f$|Found no|No entity" )
  st=$($D state | py -I -c "import sys,json;t=sys.stdin.read();d=json.loads(t[t.index('{'):]);print(d['hero'],'H' if d['heroMode'] else 'mc','hp',round(d['health'],1),'/',d['maxHealth'])")
  echo "$h: zombie ${hp:-dead} | $st"
done
