D="py -I tools/dev.py"; ok(){ $D "screenclick 266 157" "sleep 1.2" >/dev/null; }
pick(){ $D state | grep -q '"heroMode": true' || $D "key hero_mode tap" "sleep 1" >/dev/null; $D "cmd changehero $1" "sleep 1.5" >/dev/null; }
pick jetpack_cat; for s in 7 5 4; do echo "== cat, crouch from 30, release at $s"; bash run/catfall.sh 30 $s; ok; done
pick juno; for i in 1 2 3; do echo "== juno, jump held from 30"; bash run/junofall.sh 30 5; ok; done
# still a real fall: G while high up
pick jetpack_cat; n=$(wc -l < run/client.log); $D "cmd tp @s 0.5 -35 0.5 0 0" "sleep 1" "key hero_mode tap" "sleep 2.5" >/dev/null; echo "== cat, G at 25 up: $(tail -n +$n run/client.log | grep -c 'fell from') death"; ok
pick jetpack_cat; $D "cmd overcraft reset" "cmd tp @s 0.5 -53 0.5 0 0" "sleep 1" "key hero_mode tap" "sleep 2" >/dev/null; echo "== cat, G at 7 up: $($D state | grep -oE '"health": [0-9.]+') (16 - 4 expected)"
