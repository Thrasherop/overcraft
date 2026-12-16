n=$(wc -l < run/client.log)
# catfall.sh <height> <stop>: Jetpack Cat in survival flies down by Crouch from <height> to about <stop> above the ground, hovers 1 s, then G (Minecraft mode)
D="py -I tools/dev.py"
st(){ $D state | grep -oE '"(y|health|heroMode|hero)": [^,]*' | tr '\n' ' '; }
fd(){ $D "cmd data get entity @s fall_distance" "sleep 0.3" >/dev/null; grep "has the following entity data" run/client.log | tail -1 | sed 's/.*data: //'; }
hm(){ $D state | grep -q '"heroMode": true'; }
$D "press key.keyboard.escape" "sleep 0.5" >/dev/null; $D state | grep -q '"screen": ""' || $D "press key.keyboard.escape" "sleep 0.5" >/dev/null
hm || $D "key hero_mode tap" "sleep 1" >/dev/null
$D "cmd gamemode survival" "cmd difficulty peaceful" "cmd effect clear @s" "cmd overcraft reset" "cmd tp @s 0.5 -60 0.5 0 0" "sleep 1" "cmd effect give @s instant_health 1 10" "sleep 0.6" "cmd tp @s 0.5 $((-60+$1)) 0.5 0 0" "sleep 1.2" >/dev/null
echo "at the top:    $(st) fall $(fd)"
$D "key crouch down" >/dev/null
for i in $(seq 80); do y=$($D state | grep -oE '"y": [-0-9.]+' | grep -oE '[-0-9.]+$'); py -I -c "import sys;sys.exit(0 if $y+60<=$2+1.2 else 1)" && break; done
$D "key crouch up" "sleep 1" >/dev/null
echo "hovering low:  $(st) fall $(fd)"
$D "key hero_mode tap" "sleep 1.5" >/dev/null
echo "1.5 s after G: $(st)"; tail -n +$n run/client.log | grep -oE "[A-Za-z0-9_]+ (fell from|hit the ground|died)[^\"]*" || echo "no death"
