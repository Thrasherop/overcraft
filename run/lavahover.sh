# lavahover.sh <height above lava top> <secs>: Cat in survival hovering over a 9x9 lava pool, y logged each 0.25 s
D="py -I tools/dev.py"
n=$(wc -l < run/client.log)
$D "cmd gamemode survival" "cmd difficulty peaceful" "cmd effect clear @s" "cmd overcraft reset" "cmd fill 16 -62 16 24 -61 24 lava" "cmd tp @s 20.5 $(py -I -c "print(-60+$1)") 20.5 0 0" "sleep 0.5" >/dev/null
for i in $(seq $(( $2 * 4 ))); do $D state | grep -oE '"(y|health|onGround)": [^,]*' | tr '\n' ' '; echo; sleep 0.15; done
tail -n +$n run/client.log | grep -oE "[A-Za-z0-9_]+ (tried to swim|burned|went up|walked into)[^\"]*" || echo "no death"
