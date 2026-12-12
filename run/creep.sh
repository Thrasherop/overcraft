# creep.sh <label>: a creeper 5 blocks east of the player; its distance to the player every 0.5 s for 5 s
D="py -I tools/dev.py"
$D "cmd kill @e[type=creeper]" "cmd tp @s 0.5 -60 0.5 90 0" "cmd summon creeper 5.5 -60 0.5" "sleep 0.3" >/dev/null
echo -n "$1: "
for i in $(seq 10); do
  $D "cmd execute as @e[type=creeper,limit=1] at @s run data get entity @s Pos" "sleep 0.45" >/dev/null
  grep "CHAT.*entity data: \[" run/client.log | tail -1 | py -I -c "import sys,re;m=re.findall(r'(-?[\d.]+)d',sys.stdin.read());x,y,z=map(float,m[:3]);print('%.1f'%(((x-0.5)**2+(z-0.5)**2)**0.5),end=' ')"
done; echo
$D "cmd kill @e[type=creeper]" >/dev/null
