#!/bin/bash
# Starts a real server and client with the mod in test mode: ci/selftest.sh <target>
T=$1; O=$PWD/ci-out; mkdir -p "$O"; R=builds/$T/run; mkdir -p "$R"
gradle -p builds/$T build --stacktrace > "$O/build.log" 2>&1; echo "build exit $?" | tee "$O/result.txt"
cp builds/$T/build/libs/*.jar "$O/" 2>/dev/null; [ -n "$(ls builds/$T/build/libs/*.jar 2>/dev/null)" ] || { tail -150 "$O/build.log"; exit 1; }
echo eula=true > $R/eula.txt; printf 'gamemode=creative\nforce-gamemode=true\nlevel-seed=villagewand\nonline-mode=false\nlevel-name=world\nspawn-protection=0\nmax-tick-time=-1\nallow-cheats=true\n' > $R/server.properties
timeout 900 gradle -p builds/$T runServer -PselfTest --stacktrace > "$O/server.log" 2>&1; grep SELFTEST "$O/server.log" | cut -c1-900 | tee -a "$O/result.txt"
mkdir -p $R/saves; rm -rf $R/saves/world; mv $R/world $R/saves/world; printf 'tutorialStep:none\nonboardAccessibility:false\nguiScale:2\nskipMultiplayerWarning:true\njoinedFirstServer:true\nmaxFps:60\nrenderDistance:10\nsimulationDistance:6\nsoundCategory_master:0.0\npauseOnLostFocus:false\npreferredGraphicsBackend:"opengl"\n' > $R/options.txt
export DISPLAY=:9 LIBGL_ALWAYS_SOFTWARE=1; Xvfb :9 -screen 0 1280x800x24 +extension GLX & sleep 3
timeout 900 gradle -p builds/$T runClient -PselfTest --stacktrace > "$O/client.log" 2>&1 & G=$!
seen=0; while kill -0 $G 2>/dev/null; do n=$(grep -c 'SELFTEST\] SHOT' "$O/client.log"); if [ "$n" -gt "$seen" ]; then import -window root "$O/shot$n.png"; seen=$n; fi; sleep .3; done
grep SELFTEST "$O/client.log" | cut -c1-400 | tee -a "$O/result.txt"; tail -c 60000 "$O/client.log" > "$O/c"; mv "$O/c" "$O/client.log"; tail -c 60000 "$O/server.log" > "$O/c"; mv "$O/c" "$O/server.log"
grep -q 'SERVER PASS' "$O/result.txt" && grep -q 'CLIENT DONE' "$O/result.txt"
