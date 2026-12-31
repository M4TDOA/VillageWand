#!/bin/bash
# Pictures and a video from a real 1.21.1 game: ci/media.sh [gallery|video|all]
W=${1:-all}; T=fabric-1.21.1; O=$PWD/ci-out; mkdir -p "$O/gallery" "$O/frames"; R=builds/$T/run; mkdir -p $R/saves
echo eula=true > $R/eula.txt; printf 'gamemode=creative\nforce-gamemode=true\nlevel-type=minecraft\\:single_biome_surface\nlevel-seed=2026\nonline-mode=false\nlevel-name=world\nspawn-protection=0\nmax-tick-time=-1\n' > $R/server.properties
timeout 150 gradle -p builds/$T runServer > "$O/server.log" 2>&1; rm -rf $R/saves/world; mv $R/world $R/saves/world
opts() { printf 'tutorialStep:none\nonboardAccessibility:false\nguiScale:2\nskipMultiplayerWarning:true\njoinedFirstServer:true\nmaxFps:10\nprioritizeChunkUpdates:2\nentityShadows:false\nrenderClouds:"false"\nrenderDistance:%s\nsimulationDistance:6\nsoundCategory_master:0.0\npauseOnLostFocus:false\n' $1 > $R/options.txt; }
export DISPLAY=:9 LIBGL_ALWAYS_SOFTWARE=1; Xvfb :9 -screen 0 1920x1080x24 +extension GLX & sleep 3
if [ $W != video ]; then opts 10; timeout 2700 gradle -p builds/$T runClient -PselfTest=gallery > "$O/gallery.log" 2>&1; cp $R/screenshots/shot*.png "$O/gallery/"; rm -rf $R/screenshots; tail -c 40000 "$O/gallery.log" > "$O/c"; mv "$O/c" "$O/gallery.log"; fi
if [ $W != gallery ]; then opts 9; timeout 3000 gradle -p builds/$T runClient -PselfTest=video > "$O/video.log" 2>&1; ls $R/screenshots | wc -l
  ffmpeg -y -loglevel error -framerate 20 -pattern_type glob -i "$R/screenshots/shot1*.png" -vf scale=1280:720 -c:v libx264 -crf 20 -pix_fmt yuv420p -movflags +faststart "$O/video.mp4"; tail -c 40000 "$O/video.log" > "$O/c"; mv "$O/c" "$O/video.log"; fi
rm -rf "$O/frames"; ls -la "$O" "$O/gallery"
