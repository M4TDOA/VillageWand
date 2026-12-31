#!/bin/bash
# Starts a real server and client with the mod in test mode: ci/selftest.sh <target>
T=$1; O=$PWD/ci-out; mkdir -p "$O"; R=builds/$T/run; mkdir -p "$R"
gradle -p builds/$T build --stacktrace > "$O/build.log" 2>&1; echo "build exit $?" | tee "$O/result.txt"
cp builds/$T/build/libs/*.jar "$O/" 2>/dev/null; [ -n "$(ls builds/$T/build/libs/*.jar 2>/dev/null)" ] || { tail -150 "$O/build.log"; exit 1; }
echo eula=true > $R/eula.txt; printf 'gamemode=creative\nforce-gamemode=true\nlevel-seed=villagewand\nonline-mode=false\nlevel-name=world\nspawn-protection=0\nmax-tick-time=-1\nallow-cheats=true\n' > $R/server.properties
timeout 420 gradle -p builds/$T runServer -PselfTest=server --stacktrace > "$O/server.log" 2>&1; grep SELFTEST "$O/server.log" | cut -c1-900 | tee -a "$O/result.txt"
mkdir -p $R/saves; rm -rf $R/saves/world; mv $R/world $R/saves/world; printf 'tutorialStep:none\nonboardAccessibility:false\nguiScale:2\nskipMultiplayerWarning:true\njoinedFirstServer:true\nmaxFps:60\nrenderDistance:10\nsimulationDistance:6\nsoundCategory_master:0.0\npauseOnLostFocus:false\npreferredGraphicsBackend:"opengl"\n' > $R/options.txt
export DISPLAY=:9 LIBGL_ALWAYS_SOFTWARE=1; Xvfb :9 -screen 0 1920x1080x24 +extension GLX & sleep 3
[ "$T" = neoforge-26.4.1 ] && export SDL_VIDEO_FORCE_EGL=1 EGL_PLATFORM=x11
timeout 480 gradle -p builds/$T runClient -PselfTest=client --stacktrace > "$O/client.log" 2>&1 & G=$!
(sleep 200; xwd -root -display :9 2>/dev/null | convert xwd:- "$O/root.png") & wait $G; cp $R/screenshots/shot*.png "$O/" 2>/dev/null; cp -r $R/crash-reports "$O/" 2>/dev/null
if [ "$T" = fabric-1.21.1 ]; then # pictures for the store pages
  cp $R/options.txt /tmp/o; rm -rf $R/saves/world $R/world $R/screenshots; printf 'level-type=minecraft\\:single_biome_surface\nlevel-seed=2026\n' >> $R/server.properties
  (timeout 120 gradle -p builds/$T runServer > /dev/null 2>&1); mv $R/world $R/saves/world; sed -i 's/renderDistance:10/renderDistance:12/' $R/options.txt
  timeout 1200 gradle -p builds/$T runClient -PselfTest=gallery > "$O/gallery.log" 2>&1; grep SELFTEST "$O/gallery.log" | cut -c1-200; mkdir -p "$O/gallery"; cp $R/screenshots/shot*.png "$O/gallery/"; tail -c 40000 "$O/gallery.log" > "$O/c"; mv "$O/c" "$O/gallery.log"
fi
grep SELFTEST "$O/client.log" | cut -c1-400 | tee -a "$O/result.txt"; tail -c 60000 "$O/client.log" > "$O/c"; mv "$O/c" "$O/client.log"; tail -c 60000 "$O/server.log" > "$O/c"; mv "$O/c" "$O/server.log"
grep -q 'SERVER PASS' "$O/result.txt" && grep -q 'CLIENT DONE' "$O/result.txt"
