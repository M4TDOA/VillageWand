set -x
mkdir -p out && cd out
curl -s https://meta.fabricmc.net/v2/versions/loader | jq -r '.[0:2]' > v.txt
g(){ echo "== $1"; curl -s "$1/maven-metadata.xml" | grep -oP '(?<=<version>)[^<]+' | grep -E "${2:-.}" | tail -${3:-6}; }
{ g https://maven.fabricmc.net/net/fabricmc/fabric-loom . 10
F=https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api
g $F '1.20.1$' 2; g $F '1.21.1$' 2; g $F '26.4' 4
N=https://maven.neoforged.net/releases/net/neoforged
g $N/neoforge '^21\.1\.' 2; g $N/neoforge '^26\.4' 4; g $N/moddev-gradle . 4
g https://maven.minecraftforge.net/net/minecraftforge/forge '^1.20.1-47' 40
curl -s https://services.gradle.org/versions/current; } >> v.txt
U=$(curl -s https://piston-meta.mojang.com/mc/game/version_manifest_v2.json | jq -r '.versions[]|select(.id=="26.4.1").url')
curl -s $U | jq '.javaVersion' >> v.txt
curl -s $(curl -s $U | jq -r .downloads.client.url) -o /tmp/c.jar
unzip -l /tmp/c.jar | awk '{print $4}' | grep -E 'client/gui/(screens/Screen|Gui|components/(Abstract|Button|Tooltip))|/ItemStack.class|InteractionResult|/Identifier|CreativeModeTabs|CommandSourceStack' > classes.txt
for c in client.gui.screens.Screen client.gui.GuiGraphicsExtractor client.gui.GuiGraphics client.gui.components.Button 'client.gui.components.Button$Builder' client.gui.components.AbstractSliderButton client.gui.components.AbstractWidget client.gui.components.Renderable client.gui.components.Tooltip client.Minecraft client.player.LocalPlayer client.multiplayer.ClientPacketListener client.multiplayer.ClientLevel world.item.Item 'world.item.Item$Properties' world.item.ItemStack world.item.component.CustomData world.InteractionResult resources.Identifier world.entity.player.Player server.level.ServerPlayer world.entity.Entity world.level.block.Block world.level.Level world.level.BlockGetter server.level.ServerLevel commands.CommandSourceStack commands.Commands commands.arguments.blocks.BlockStateParser 'commands.arguments.blocks.BlockStateParser$BlockResult' core.particles.ParticleTypes core.registries.BuiltInRegistries core.Registry world.level.LevelHeightAccessor nbt.CompoundTag world.item.CreativeModeTabs; do
javap -protected -cp /tmp/c.jar "net.minecraft.$c" > "javap_$c.txt" 2>&1; done
unzip -l /tmp/c.jar | grep -oP 'assets/minecraft/blockstates/\K[a-z0-9_]+(?=\.json)' > blocks_26.4.1.txt
unzip -p /tmp/c.jar data/minecraft/recipe/oak_chest_boat.json > recipe.txt
for v in 1.20.1 1.21.1; do U=$(curl -s https://piston-meta.mojang.com/mc/game/version_manifest_v2.json | jq -r --arg v $v '.versions[]|select(.id==$v).url'); curl -s $(curl -s $U | jq -r .downloads.client.url) -o /tmp/$v.jar; unzip -l /tmp/$v.jar | grep -oP 'assets/minecraft/blockstates/\K[a-z0-9_]+(?=\.json)' > blocks_$v.txt; done
for c in client.gui.Gui client.renderer.texture.DynamicTexture client.renderer.texture.TextureManager client.renderer.RenderPipelines client.gui.GuiPipelines client.gui.GuiPipeline world.InteractionHand world.phys.BlockHitResult world.level.BlockGetter core.HolderLookup server.MinecraftServer world.item.Items; do javap -protected -cp /tmp/c.jar "net.minecraft.$c" | head -400 > "javap_$c.txt" 2>&1; done
javap -cp /tmp/c.jar com.mojang.blaze3d.platform.NativeImage > javap_NativeImage.txt
grep -hE 'blit\(' javap_client.gui.GuiGraphicsExtractor.txt > blit.txt
unzip -l /tmp/c.jar | grep -oE 'net/minecraft/client/gui/Gui[A-Za-z]*\.class|assets/minecraft/items/(compass|stick|brush).json|assets/minecraft/models/item/(brush|stick).json' > misc.txt
unzip -p /tmp/c.jar assets/minecraft/items/stick.json assets/minecraft/models/item/stick.json pack.mcmeta version.json >> misc.txt
A=$(curl -s https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml | grep -oP '(?<=<version>)[^<]+26.4.1' | tail -1)
curl -s "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$A/fabric-api-$A.jar" -o /tmp/fa.jar; mkdir -p /tmp/fa; (cd /tmp/fa; unzip -qo ../fa.jar; for j in META-INF/jars/*.jar; do unzip -qo "$j" -d all; done)
(cd /tmp/fa/all; find . -name '*.class' | grep -E 'creativetab|itemgroup|CommandRegistration|TickEvents|gametest' | sort) > fabric_classes.txt
for c in net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldBuilder net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext; do javap -cp /tmp/fa/all:/tmp/c.jar $c; done > fabric_api.txt 2>&1
unzip -l /tmp/c.jar | grep -oE 'net/minecraft/client/renderer/texture/[A-Za-z$]*\.class' | sort > tex.txt
P=net.minecraft.client.renderer.texture
for c in $(sed 's/\.class//; s#/#.#g' tex.txt | grep -E 'Provider|Handle|Dynamic|TextureManager|Native|Simple|Skin'); do javap -protected -cp /tmp/c.jar "$c"; done > texjavap.txt 2>&1
grep -rl registerProvider <(true) ; mkdir -p /tmp/cx; (cd /tmp/cx && unzip -qo ../c.jar 'net/minecraft/client/*'); grep -rl registerProvider /tmp/cx | head -20 > users.txt
for f in $(head -4 users.txt); do echo "#### $f"; javap -p -c "$f" | grep -B14 'registerProvider' | head -60; done > users_code.txt
B=https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-client-gametest-api-v1; V=$(grep -A4 -h 'fabric-client-gametest-api-v1' <(curl -s "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$A/fabric-api-$A.pom") | grep -oP '(?<=<version>)[^<]+' | head -1); echo "gt $V" > gt.txt; curl -s $B/maven-metadata.xml | tail -12 >> gt.txt
