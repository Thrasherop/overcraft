# gp170.sh <hero> <seconds>: night, survival, Normal, four zombies and two skeletons with their AI 8-14 m off, aim held on the nearest,
# left button held and strafing; then health, mobs left, kill feed and chat deaths
D="py -I tools/dev.py"
$D "cmd changehero $1" "cmd gamemode survival" "cmd difficulty normal" "cmd time set midnight" "cmd kill @e[type=!player]" "sleep 1.3" \
  "cmd summon zombie ~8 ~ ~3" "cmd summon zombie ~-8 ~ ~5" "cmd summon zombie ~4 ~ ~12" "cmd summon zombie ~-3 ~ ~14" \
  "cmd summon skeleton ~10 ~ ~10" "cmd summon skeleton ~-10 ~ ~-8" "pvp aim mob" "sleep 0.5" >/dev/null
a=$($D state | grep -oE '"health": [0-9.]+')
end=$(( $(date +%s) + $2 ))
while [ $(date +%s) -lt $end ]; do
  $D "key secondary_fire down" "press key.keyboard.a down" "sleep 1.2" "press key.keyboard.a up" "press key.keyboard.d down" "sleep 1.2" "press key.keyboard.d up" "key secondary_fire up" "key reload tap" "sleep 0.4" >/dev/null
done
$D "pvp aim off" "screenshot gp170_$1.png" >/dev/null
echo "$1: $a -> $($D state | grep -oE '"(health|hero)": [^,}]*' | tr '\n' ' ') mobs left $($D 'ents Enemy' | tr '|' '\n' | grep -c 'minecraft:')"
