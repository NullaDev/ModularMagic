package cn.nulladev.modularmagic;

import cn.nulladev.modularmagic.energy.*;
import cn.nulladev.modularmagic.mana.ManaStorage;
import cn.nulladev.modularmagic.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.gametest.*;
import java.util.UUID;

@GameTestHolder(ModularMagic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WardGameTests {
    private static final long U=ManaStorage.SCALE;
    private static EnergyBlockEntity device(GameTestHelper h,EnergyContent.Kind kind,int x){
        var pos=h.absolutePos(new BlockPos(x,2,2));h.getLevel().setBlockAndUpdate(pos,EnergyContent.BLOCKS.get(kind).get().defaultBlockState());
        var be=(EnergyBlockEntity)h.getLevel().getBlockEntity(pos);EnergyWorld.add(h.getLevel(),pos);return be;
    }
    private static ServerPlayer player(GameTestHelper h){
        var p=net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),"WardTester"));
        p.getInventory().clearContent();p.setPos(h.absolutePos(new BlockPos(2,3,2)).getCenter());return p;
    }
    @GameTest(template="empty",batch="ward_categories") public static void lampCategoriesAndRegisteredSpawnEvents(GameTestHelper h){
        var lamp=device(h,EnergyContent.Kind.MONSTER_LAMP,2);var point=lamp.getBlockPos().getCenter();
        h.assertTrue(!SpawnWard.prevents(h.getLevel(),EntityType.ZOMBIE,MobSpawnType.NATURAL,point),"Unpowered lamps never suppress mobs");
        lamp.energy=10*U;lamp.tick();
        h.assertTrue(lamp.wardActive()&&lamp.getBlockState().getValue(EnergyBlock.ACTIVE)&&lamp.getBlockState().getLightEmission(h.getLevel(),lamp.getBlockPos())==15,"Paying upkeep lights the custom lamp at level 15");
        h.assertTrue(SpawnWard.prevents(h.getLevel(),EntityType.ZOMBIE,MobSpawnType.NATURAL,point)&&!SpawnWard.prevents(h.getLevel(),EntityType.COW,MobSpawnType.NATURAL,point),"Hostile lamp distinguishes spawning groups");
        h.assertTrue(SpawnWard.prevents(h.getLevel(),EntityType.ZOMBIE,MobSpawnType.NATURAL,point.add(64,0,0))&&!SpawnWard.prevents(h.getLevel(),EntityType.ZOMBIE,MobSpawnType.NATURAL,point.add(65,0,0)),"Spherical protection includes radius 64 but ends beyond it");
        var zombie=EntityType.ZOMBIE.create(h.getLevel());zombie.setPos(point);
        var event=new MobSpawnEvent.PositionCheck(zombie,h.getLevel(),MobSpawnType.NATURAL,null);NeoForge.EVENT_BUS.post(event);
        h.assertTrue(event.getResult()==MobSpawnEvent.PositionCheck.Result.FAIL,"The registered server spawn listener actually denies generation");
        for(var reason:new MobSpawnType[]{MobSpawnType.BREEDING,MobSpawnType.SPAWNER,MobSpawnType.SPAWN_EGG,MobSpawnType.COMMAND,MobSpawnType.CONVERSION})
            h.assertTrue(!SpawnWard.prevents(h.getLevel(),EntityType.ZOMBIE,reason,point),"Explicit spawning is untouched: "+reason);
        h.getLevel().removeBlock(lamp.getBlockPos(),false);
        h.assertTrue(!SpawnWard.prevents(h.getLevel(),EntityType.ZOMBIE,MobSpawnType.NATURAL,point),"Breaking a lamp immediately releases protection");
        var animal=device(h,EnergyContent.Kind.CREATURE_LAMP,2);animal.energy=10*U;animal.tick();
        for(var type:new EntityType<?>[]{EntityType.COW,EntityType.BAT,EntityType.SQUID,EntityType.COD})h.assertTrue(SpawnWard.prevents(h.getLevel(),type,MobSpawnType.NATURAL,point),"Creature lamp covers "+type);
        h.assertTrue(!SpawnWard.prevents(h.getLevel(),EntityType.ZOMBIE,MobSpawnType.NATURAL,point)&&!SpawnWard.prevents(h.getLevel(),EntityType.VILLAGER,MobSpawnType.NATURAL,point),"Animal light does not suppress monsters or miscellaneous entities");h.succeed();
    }
    @GameTest(template="empty",batch="ward_shutdown",timeoutTicks=40) public static void upkeepPauseAndUnloadStopProtection(GameTestHelper h){
        var lamp=device(h,EnergyContent.Kind.MONSTER_LAMP,2);var point=lamp.getBlockPos().getCenter();
        lamp.energy=EnergyMath.quarterUnits(EnergyConfig.WARD_UPKEEP.get(),h.getLevel().getGameTime()/5);lamp.tick();
        h.assertTrue(lamp.energy==0&&lamp.wardActive()&&lamp.extract(10*U,false)==0,"Lamp spends a quarter-second fee and never exports its upkeep buffer");
        h.runAfterDelay(6,()->{
            h.assertTrue(!lamp.wardActive()&&!lamp.getBlockState().getValue(EnergyBlock.ACTIVE)&&!SpawnWard.prevents(h.getLevel(),EntityType.ZOMBIE,MobSpawnType.NATURAL,point),"An exhausted lamp turns dark and releases protection");
            lamp.energy=10*U;lamp.tick();lamp.outputPaused=true;
            h.assertTrue(!SpawnWard.prevents(h.getLevel(),EntityType.ZOMBIE,MobSpawnType.NATURAL,point),"Pausing disables protection immediately");
            lamp.tick();h.assertTrue(!lamp.getBlockState().getValue(EnergyBlock.ACTIVE),"Paused lamp goes dark");
            lamp.outputPaused=false;lamp.tick();EnergyWorld.remove(h.getLevel(),lamp.getBlockPos());
            h.assertTrue(!SpawnWard.prevents(h.getLevel(),EntityType.ZOMBIE,MobSpawnType.NATURAL,point),"Unloaded lamps leave the spawn index");EnergyWorld.add(h.getLevel(),lamp.getBlockPos());h.succeed();
        });
    }
    @GameTest(template="empty",batch="ward_network",timeoutTicks=170) public static void realNetworkLightsSuccessiveStreetLamps(GameTestHelper h){
        var tank=device(h,EnergyContent.Kind.TANK,0);var root=device(h,EnergyContent.Kind.RESONATOR,1);root.resonanceUpgrades=1;
        var first=device(h,EnergyContent.Kind.MONSTER_LAMP,4);var relay=device(h,EnergyContent.Kind.RESONATOR,7);relay.resonanceUpgrades=1;
        var second=device(h,EnergyContent.Kind.CREATURE_LAMP,10);
        h.assertTrue(ResonanceNetwork.bind(root,first)==null&&ResonanceNetwork.bind(root,relay)==null&&ResonanceNetwork.bind(relay,second)==null,"The same amethyst network accepts lamps as appliance leaves");
        h.assertTrue(!first.wardActive()&&!second.wardActive(),"Unpowered road begins dark");tank.energy=10000*U;
        h.runAfterDelay(20,()->h.assertTrue(first.wardActive()&&!second.wardActive(),"The first light receives aether before the downstream light"));
        h.runAfterDelay(140,()->{h.assertTrue(first.wardActive()&&second.wardActive()&&tank.energy<10000*U,"Real network propagation eventually lights both lamps and debits storage");h.succeed();});
    }
    @GameTest(template="empty",batch="ward_receiver") public static void amethystReceiverAutomaticallyChargesOnceWithinItsOwnRange(GameTestHelper h){
        var p=player(h);var root=device(h,EnergyContent.Kind.RESONATOR,2);root.owner=p.getUUID();root.resonanceUpgrades=8;root.channel=7;root.energy=1000*U;
        var receiver=EnergyContent.AMETHYST_RECEIVER.toStack();var battery=ModContent.MANA_CONTAINERS.get("mana_container_basic").toStack();
        p.getInventory().setItem(0,receiver);p.getInventory().setItem(1,battery);p.getInventory().setItem(2,EnergyContent.AMETHYST_RECEIVER.toStack());
        EnergyWorld.supplyPlayer(p);long received=((ManaStorage)battery.getItem()).storedUnits(battery);
        h.assertTrue(received==EnergyMath.quarterUnits(50,h.getLevel().getGameTime()/5)&&root.energy+received==1000*U,"An unbound receiver uses its own lower rate once, conserving actual source energy");
        h.assertTrue(!EnergyLinkItem.data(receiver).hasUUID("Device")&&!EnergyLinkItem.data(receiver).hasUUID("Network"),"Automatic supply never creates a manual binding");
        p.setPos(root.getBlockPos().getCenter().add(17,0,0));EnergyWorld.supplyPlayer(p);
        h.assertTrue(((ManaStorage)battery.getItem()).storedUnits(battery)==received,"Outside 16 blocks no automatic supply is possible");
        p.setPos(root.getBlockPos().getCenter());root.owner=UUID.randomUUID();EnergyWorld.supplyPlayer(p);
        h.assertTrue(((ManaStorage)battery.getItem()).storedUnits(battery)==received,"Other players' networks cannot be drained");h.succeed();
    }
    @GameTest(template="empty",batch="ward_receiver_invalid") public static void automaticReceiverRejectsEmptyPausedDetachedAndAnchorSources(GameTestHelper h){
        var p=player(h);var root=device(h,EnergyContent.Kind.RESONATOR,2);root.owner=p.getUUID();root.resonanceUpgrades=1;
        var battery=ModContent.MANA_CONTAINERS.get("mana_container_basic").toStack();p.getInventory().setItem(0,EnergyContent.AMETHYST_RECEIVER.toStack());p.getInventory().setItem(1,battery);
        EnergyWorld.supplyPlayer(p);root.energy=1000*U;root.outputPaused=true;EnergyWorld.supplyPlayer(p);
        root.outputPaused=false;root.resonanceParent=root.getBlockPos().east(20);root.resonanceParentIdentity=UUID.randomUUID();EnergyWorld.supplyPlayer(p);
        var anchor=device(h,EnergyContent.Kind.ANCHOR,3);anchor.owner=p.getUUID();anchor.energy=1000*U;EnergyWorld.supplyPlayer(p);
        h.assertTrue(((ManaStorage)battery.getItem()).storedUnits(battery)==0,"Empty, paused, detached networks and personal anchors never power an automatic receiver");
        root.resonanceParent=null;root.resonanceParentIdentity=null;p.getInventory().setItem(1,ModContent.MANA_CONTAINERS.get("mana_container_basic").get().filledStack());long before=root.energy;EnergyWorld.supplyPlayer(p);
        h.assertTrue(root.energy==before,"A full container never drains or emits a fake transfer");h.succeed();
    }
}
