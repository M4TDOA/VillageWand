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
