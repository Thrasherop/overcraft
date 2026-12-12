# spear.sh <label>: a zombie with an iron spear 1.5 blocks ahead; the player's place every 0.15 s for 4 s (how far each hit pushes)
D="py -I tools/dev.py"
$D "cmd kill @e[type=zombie]" "cmd tp @s 0.5 -60 0.5 0 0" "cmd effect give @s minecraft:resistance 30 4 true" "cmd summon zombie 0.5 -60 2.0 {equipment:{mainhand:{id:\"minecraft:iron_spear\",count:1}},Silent:1b}" "heard" >/dev/null
echo -n "$1: "
for i in $(seq 45); do $D state | py -I -c "import sys,json;t=sys.stdin.read();d=json.loads(t[t.index('{'):]);print('%.2f'%(d['z']-0.5),end=' ')"; sleep 0.1; done; echo
$D "heard" | grep -oE "(player|entity)\.[a-z_.]*hurt[a-z_.]*|spear[a-z_.]*|voice.pain" | sort | uniq -c | head -5
$D "cmd kill @e[type=zombie]" "cmd effect clear @s" >/dev/null
