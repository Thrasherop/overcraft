# dvag.sh: D.Va's health over G presses (natural regen off): the mech hurt, G twice; then a pilot hurt, G, hurt in Minecraft mode, G
D="py -I tools/dev.py"
s(){ $D state | py -I -c "import sys,json;t=sys.stdin.read();d=json.loads(t[t.index('{'):]);print('$1:',('H' if d['heroMode'] else 'mc'),round(d['health'],1),'/',d['maxHealth'],end='  ')"; }
$D "cmd effect clear @s" "cmd gamemode survival" "cmd gamerule natural_health_regeneration false" "cmd changehero dva" "sleep 1.5" >/dev/null
s picked; $D "cmd damage @s 45 minecraft:out_of_world" "sleep 0.5" >/dev/null; s mech_hurt
$D "key hero_mode tap" "sleep 1" >/dev/null; s G1; $D "key hero_mode tap" "sleep 1" >/dev/null; s G2; echo
$D "cmd damage @s 60 minecraft:out_of_world" "sleep 1.5" >/dev/null; s wreck; $D "key jump tap" "sleep 2.5" >/dev/null; s ejected
$D "cmd damage @s 4 minecraft:out_of_world" "sleep 0.5" >/dev/null; s pilot_hurt; $D "key hero_mode tap" "sleep 1" >/dev/null; s G3
$D "cmd damage @s 3 minecraft:out_of_world" "sleep 0.5" >/dev/null; s mc_hurt; $D "key hero_mode tap" "sleep 1" >/dev/null; s G4; echo
