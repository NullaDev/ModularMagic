package cn.nulladev.modularmagic;

import cn.nulladev.modularmagic.energy.*;
import cn.nulladev.modularmagic.mana.ManaStorage;
import cn.nulladev.modularmagic.registry.ModContent;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Disposable client scene: real network propagation, custom models and receiver particles. */
@EventBusSubscriber(modid=ModularMagic.MOD_ID,value=Dist.CLIENT)
public final class WardClientSmoke {
    private static int ticks,stage,changed;
    private static volatile boolean ready;
    private static final BlockPos TANK=new BlockPos(-4,100,0);
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("modularmagic.wardSmoke"))return;
        var mc=Minecraft.getInstance();if(mc.player==null||mc.getSingleplayerServer()==null)return;
        if(++ticks>1800){ModularMagic.LOGGER.error("WARD_CLIENT_SMOKE_TIMEOUT stage={}",stage);mc.stop();return;}
        try{
            if(stage==0){
                stage=1;mc.options.hideGui=true;mc.options.pauseOnLostFocus=false;
                var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                    var player=mc.getSingleplayerServer().getPlayerList().getPlayer(id);var level=player.serverLevel();player.setGameMode(GameType.CREATIVE);player.getInventory().clearContent();
                    level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,level.getServer());level.setDayTime(18000);level.setWeatherParameters(6000,0,false,false);
                    for(int x=-7;x<=20;x++)for(int z=-4;z<=16;z++)for(int y=99;y<=107;y++)level.setBlock(new BlockPos(x,y,z),(y==99?(z>=3&&z<=6?Blocks.POLISHED_ANDESITE:Blocks.DEEPSLATE_TILES):Blocks.AIR).defaultBlockState(),3);
                    level.setBlock(TANK,EnergyContent.BLOCKS.get(EnergyContent.Kind.TANK).get().defaultBlockState(),3);
                    var tank=(EnergyBlockEntity)level.getBlockEntity(TANK);tank.owner=id;EnergyWorld.add(level,TANK);
                    var rootPos=TANK.east();level.setBlock(rootPos,EnergyContent.BLOCKS.get(EnergyContent.Kind.RESONATOR).get().defaultBlockState(),3);
                    var upstream=(EnergyBlockEntity)level.getBlockEntity(rootPos);upstream.owner=id;upstream.resonanceUpgrades=1;EnergyWorld.add(level,rootPos);
                    for(int i=0;i<4;i++){
                        var foot=new BlockPos(i*5,100,0);level.setBlock(foot,EnergyContent.BLOCKS.get(EnergyContent.Kind.RESONATOR).get().defaultBlockState(),3);
                        var relay=(EnergyBlockEntity)level.getBlockEntity(foot);relay.owner=id;relay.resonanceUpgrades=1;EnergyWorld.add(level,foot);require(ResonanceNetwork.bind(upstream,relay)==null,"Relay binding");
                        for(int y=1;y<=3;y++)level.setBlock(foot.above(y),Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState(),3);
                        var lampPos=foot.above(4);level.setBlock(lampPos,EnergyContent.BLOCKS.get(i%2==0?EnergyContent.Kind.MONSTER_LAMP:EnergyContent.Kind.CREATURE_LAMP).get().defaultBlockState(),3);
                        var lamp=(EnergyBlockEntity)level.getBlockEntity(lampPos);lamp.owner=id;EnergyWorld.add(level,lampPos);require(ResonanceNetwork.bind(relay,lamp)==null,"Lamp binding");upstream=relay;
                    }
                    player.getInventory().setItem(0,EnergyContent.AMETHYST_RECEIVER.toStack());player.getInventory().setItem(1,ModContent.MANA_CONTAINERS.get("mana_container_basic").toStack());
                    player.teleportTo(7,102,13);player.getAbilities().flying=true;player.onUpdateAbilities();
                    ready=true;
                });changed=ticks;return;
            }
            if(!ready)return;
            var delta=new Vec3(6.5,103,0).subtract(mc.player.getEyePosition());
            mc.player.setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));mc.player.setXRot((float)-Math.toDegrees(Math.atan2(delta.y,Math.sqrt(delta.x*delta.x+delta.z*delta.z))));
            if(ticks-changed<40)return;
            if(stage==1){
                for(var kind:new EnergyContent.Kind[]{EnergyContent.Kind.MONSTER_LAMP,EnergyContent.Kind.CREATURE_LAMP})require(mc.getItemRenderer().getModel(EnergyContent.ITEMS.get(kind).toStack(),mc.level,mc.player,0)!=mc.getModelManager().getMissingModel(),"Custom lamp model missing");
                require(mc.getItemRenderer().getModel(EnergyContent.AMETHYST_RECEIVER.toStack(),mc.level,mc.player,0)!=mc.getModelManager().getMissingModel(),"Receiver model missing");
                shot(mc,"ward-road-unpowered.png");
                mc.getSingleplayerServer().execute(()->{var level=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()).serverLevel();var tank=(EnergyBlockEntity)level.getBlockEntity(TANK);tank.energy=100000*ManaStorage.SCALE;tank.changed();});
                stage=2;changed=ticks;
            }else if(stage==2){shot(mc,"ward-road-first-light.png");stage=3;changed=ticks;
            }else if(stage==3&&ticks-changed>=260){
                for(int i=0;i<4;i++)require(mc.level.getBlockState(new BlockPos(i*5,104,0)).getValue(EnergyBlock.ACTIVE),"Every street lamp must light through the actual network");
                shot(mc,"ward-road-powered.png");
                var receiver=mc.player.getInventory().getItem(0);var battery=mc.player.getInventory().getItem(1);
                require(receiver.is(EnergyContent.AMETHYST_RECEIVER.get())&&!EnergyLinkItem.data(receiver).hasUUID("Device"),"Receiver stays unbound");
                require(((ManaStorage)battery.getItem()).storedUnits(battery)>0,"Automatic receiver actually charged in the scene");
                mc.getSingleplayerServer().execute(()->{var level=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()).serverLevel();level.setBlock(TANK.east().north(),Blocks.DAYLIGHT_DETECTOR.defaultBlockState(),3);level.setDayTime(6000);});
                stage=4;changed=ticks;
            }else if(stage==4&&ticks-changed>=60){
                for(int i=0;i<4;i++)require(!mc.level.getBlockState(new BlockPos(i*5,104,0)).getValue(EnergyBlock.ACTIVE),"Daylight must shut down buffered lamps through the upstream resonator");
                shot(mc,"ward-road-daylight-off.png");
                mc.getSingleplayerServer().execute(()->mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()).serverLevel().setDayTime(18000));stage=5;changed=ticks;
            }else if(stage==5&&ticks-changed>=60){
                for(int i=0;i<4;i++)require(mc.level.getBlockState(new BlockPos(i*5,104,0)).getValue(EnergyBlock.ACTIVE),"Nightfall must restore all original bindings");
                shot(mc,"ward-road-night-restored.png");ModularMagic.LOGGER.info("WARD_CLIENT_SMOKE_PASSED: custom models, progressive lights, automatic supply and real daylight shutdown/resume");stage=6;changed=ticks;
            }else if(stage==6){mc.stop();stage=99;}
        }catch(Throwable failure){ModularMagic.LOGGER.error("WARD_CLIENT_SMOKE_FAILED stage="+stage,failure);stage=99;mc.stop();}
    }
    private static void shot(Minecraft mc,String name){Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),message->ModularMagic.LOGGER.info("WARD_SCREENSHOT: {}",message.getString()));}
    private static void require(boolean success,String message){if(!success)throw new IllegalStateException(message);}
}
