D="py -I tools/dev.py"; $D state | grep -q '"heroMode": true' || $D "key hero_mode tap" "sleep 1" >/dev/null
for i in 1 2 3; do $D state | grep -q '"screen": ""' && break; $D "press key.keyboard.escape" "sleep 0.6" >/dev/null; done
n=$(wc -l < run/client.log); $D "press key.keyboard.escape" "sleep 5" "screenshot menu_$1.png" >/dev/null; $D state | grep -oE '"screen": "[A-Za-z]*"'; echo "$1: $(tail -n +$n run/client.log | grep -c 'Another asset pack') warnings in 5 s of the menu"; $D "press key.keyboard.escape" >/dev/null
