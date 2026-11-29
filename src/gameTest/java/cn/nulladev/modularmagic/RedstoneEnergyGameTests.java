package cn.nulladev.modularmagic;

import cn.nulladev.modularmagic.energy.*;
import cn.nulladev.modularmagic.mana.ManaStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DaylightDetectorBlock;
import net.neoforged.neoforge.gametest.*;
import java.util.UUID;

@GameTestHolder(ModularMagic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RedstoneEnergyGameTests {
    private static final long U=ManaStorage.SCALE;
    private static EnergyBlockEntity device(GameTestHelper h,EnergyContent.Kind kind,int x){
        var pos=h.absolutePos(new BlockPos(x,2,2));h.getLevel().removeBlock(pos,false);h.getLevel().setBlockAndUpdate(pos,EnergyContent.BLOCKS.get(kind).get().defaultBlockState());
        var be=(EnergyBlockEntity)h.getLevel().getBlockEntity(pos);EnergyWorld.add(h.getLevel(),pos);return be;
    }
    @GameTest(template="empty",batch="redstone_ports") public static void activeDevicesStopTheirPortsAndActiveStateOnRedstone(GameTestHelper h){
        for(var kind:EnergyContent.Kind.values()){
            if(kind.tank())continue;
            var be=device(h,kind,2);be.energy=be.capacity();if(kind==EnergyContent.Kind.RESONATOR)be.resonanceUpgrades=1;
            var signal=be.getBlockPos().below();h.getLevel().setBlockAndUpdate(signal,Blocks.REDSTONE_BLOCK.defaultBlockState());
            long before=be.energy;be.tick();
            h.assertTrue(be.paused()&&be.receive(10*U,false)==0&&be.extract(10*U,false)==0&&be.energy==before,"Powered device must neither transfer nor consume energy: "+kind);
            h.assertTrue(!be.getBlockState().getValue(EnergyBlock.ACTIVE),"Powered device must look inactive: "+kind);
            h.getLevel().removeBlock(signal,false);h.assertTrue(!be.paused()&&!be.outputPaused,"Removing redstone restores the previous manual switch: "+kind);
        }h.succeed();
    }
    @GameTest(template="empty",batch="redstone_wards") public static void rootSignalImmediatelyDisablesBufferedBranchAndPreservesBindings(GameTestHelper h){
        var root=device(h,EnergyContent.Kind.RESONATOR,1);root.resonanceUpgrades=1;root.energy=1000*U;
        var relay=device(h,EnergyContent.Kind.RESONATOR,6);relay.resonanceUpgrades=1;relay.energy=1000*U;
        var lamp=device(h,EnergyContent.Kind.MONSTER_LAMP,10);lamp.energy=100*U;
        var machine=device(h,EnergyContent.Kind.MATERIALIZER,12);machine.energy=1000*U;
        h.assertTrue(ResonanceNetwork.bind(root,relay)==null&&ResonanceNetwork.bind(relay,lamp)==null&&ResonanceNetwork.bind(relay,machine)==null,"Bind a branched network");lamp.tick();
        var point=lamp.getBlockPos().getCenter();h.assertTrue(lamp.wardActive(),"Buffered lamp starts lit");
        long cached=lamp.energy,relayEnergy=relay.energy,machineEnergy=machine.energy;var network=ResonanceNetwork.root(relay);var parent=lamp.resonanceParentIdentity;
        var signal=root.getBlockPos().below();h.getLevel().setBlockAndUpdate(signal,Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.assertTrue(root.paused()&&relay.paused()&&lamp.paused()&&machine.paused(),"Root redstone reaches relays and all connected appliance leaves");
        h.assertTrue(!SpawnWard.prevents(h.getLevel(),EntityType.ZOMBIE,MobSpawnType.NATURAL,point),"Protection stops immediately despite cached energy");
        root.tick();relay.tick();lamp.tick();machine.tick();
        h.assertTrue(!lamp.getBlockState().getValue(EnergyBlock.ACTIVE)&&lamp.energy==cached&&relay.energy==relayEnergy&&machine.energy==machineEnergy,"Daytime shutdown preserves buffers and turns lamps dark");
        h.assertTrue(EnergyWorld.transfer(relay,lamp,100*U)==0&&parent.equals(lamp.resonanceParentIdentity),"No powered transfer or destructive unbinding");
        h.getLevel().removeBlock(signal,false);lamp.tick();
        h.assertTrue(lamp.wardActive()&&network.equals(ResonanceNetwork.root(relay))&&parent.equals(lamp.resonanceParentIdentity),"Nighttime resumes the exact saved network without rebinding");h.succeed();
    }
    @GameTest(template="empty",batch="redstone_daylight") public static void normalDaylightDetectorMakesLampsDarkByDayAndLitAtNight(GameTestHelper h){
        var lamp=device(h,EnergyContent.Kind.CREATURE_LAMP,2);lamp.energy=100*U;var sensor=lamp.getBlockPos().east();
        h.getLevel().setBlockAndUpdate(sensor.below(),Blocks.STONE.defaultBlockState());
        h.getLevel().setBlockAndUpdate(sensor,Blocks.DAYLIGHT_DETECTOR.defaultBlockState().setValue(DaylightDetectorBlock.POWER,15));
        long cached=lamp.energy;lamp.tick();h.assertTrue(!lamp.wardActive()&&!lamp.getBlockState().getValue(EnergyBlock.ACTIVE)&&lamp.energy==cached,"Normal daytime detector output suppresses lighting and upkeep");
        h.getLevel().setBlockAndUpdate(sensor,Blocks.DAYLIGHT_DETECTOR.defaultBlockState().setValue(DaylightDetectorBlock.POWER,0));lamp.tick();
        h.assertTrue(lamp.wardActive()&&lamp.getBlockState().getValue(EnergyBlock.ACTIVE),"Zero nighttime signal lights the lamp again");h.succeed();
    }
    @GameTest(template="empty",batch="redstone_loader") public static void worldAnchorReleasesTicketsWithoutSpendingAndResumesWhenUnpowered(GameTestHelper h){
        var anchor=device(h,EnergyContent.Kind.WORLD_ANCHOR,2);anchor.owner=UUID.randomUUID();anchor.loaderEnabled=true;anchor.energy=200*U;
        EnergyWorld.tickLoader(anchor);h.assertTrue(anchor.appliedRadius==0,"Enabled anchor initially holds its ticket");long energy=anchor.energy;
        var signal=anchor.getBlockPos().below();h.getLevel().setBlockAndUpdate(signal,Blocks.REDSTONE_BLOCK.defaultBlockState());anchor.tick();EnergyWorld.tickLoader(anchor);
        h.assertTrue(anchor.appliedRadius==-1&&anchor.energy==energy&&anchor.loaderEnabled,"Signal releases tickets immediately, freezes upkeep and preserves enable setting");
        h.getLevel().removeBlock(signal,false);EnergyWorld.tickLoader(anchor);
        h.assertTrue(anchor.appliedRadius==0&&anchor.energy<energy,"Removing signal resumes chunk loading and its real upkeep");EnergyWorld.release(anchor);h.succeed();
    }
    @GameTest(template="empty",batch="redstone_pulses") public static void poweringEitherEndCancelsInFlightEnergyExactlyOnce(GameTestHelper h){
        for(boolean powerSource:new boolean[]{true,false}){
            for(int x=0;x<=4;x++)h.setBlock(x,2,2,Blocks.AIR);
            var source=device(h,EnergyContent.Kind.EMITTER,0);var target=device(h,EnergyContent.Kind.CONDENSER,4);source.energy=1000*U;source.target=target.getBlockPos();source.targetIdentity=target.identity;
            h.assertTrue(source.startPulse()&&source.pulseAmount==100*U,"Begin one real pulse");
            var signal=(powerSource?source:target).getBlockPos().below();h.getLevel().setBlockAndUpdate(signal,Blocks.REDSTONE_BLOCK.defaultBlockState());source.tick();source.tick();
            h.assertTrue(source.pulseAmount==0&&source.energy==1000*U&&target.energy==0&&EnergyWorld.incoming(target)==0,"Redstone at either end refunds exactly once and frees the destination reservation");
            h.getLevel().removeBlock(signal,false);h.assertTrue(!source.paused()&&!target.paused(),"Signal removal leaves both ends usable");
        }h.succeed();
    }
    @GameTest(template="empty",batch="redstone_storage") public static void reservoirsIgnoreLocalAndUpstreamRedstoneWhileChargingContainers(GameTestHelper h){
        var root=device(h,EnergyContent.Kind.RESONATOR,0);root.resonanceUpgrades=1;
        var tanks=new java.util.ArrayList<EnergyBlockEntity>();
        for(var kind:EnergyContent.Kind.values()){
            if(!kind.tank())continue;
            h.getLevel().removeBlock(root.getBlockPos().below(),false);
            var tank=device(h,kind,4+tanks.size()*3);tank.energy=1000*U;tanks.add(tank);
            if(!kind.infinite())h.assertTrue(ResonanceNetwork.bind(root,tank)==null,"Storage can still receive from a resonance branch");
            h.getLevel().setBlockAndUpdate(root.getBlockPos().below(),Blocks.REDSTONE_BLOCK.defaultBlockState());
            h.getLevel().setBlockAndUpdate(tank.getBlockPos().below(),Blocks.REDSTONE_BLOCK.defaultBlockState());
            h.assertTrue(!tank.paused()&&!tank.redstoneInhibited(),"Storage ignores redstone on itself and its upstream: "+kind);
            if(!kind.infinite())h.assertTrue(tank.receive(10*U,false)==10*U,"Powered storage still receives aether: "+kind);
            h.assertTrue(tank.extract(10*U,false)==10*U,"Powered storage still supplies aether: "+kind);
            tank.battery=cn.nulladev.modularmagic.registry.ModContent.MANA_CONTAINERS.get("mana_container_basic").toStack();
        }
        h.runAfterDelay(6,()->{
            for(var tank:tanks)h.assertTrue(((ManaStorage)tank.battery.getItem()).storedUnits(tank.battery)>0,"Powered storage still charges its immersed container: "+tank.kind());
            h.getLevel().removeBlock(root.getBlockPos().below(),false);h.succeed();
        });
    }
    @GameTest(template="empty",batch="redstone_storage_pulse",timeoutTicks=50) public static void redstoneAtReservoirDoesNotCancelIncomingPulse(GameTestHelper h){
        for(int x=0;x<=4;x++)h.setBlock(x,2,2,Blocks.AIR);
        var emitter=device(h,EnergyContent.Kind.EMITTER,0);var tank=device(h,EnergyContent.Kind.TANK,4);emitter.energy=1000*U;emitter.target=tank.getBlockPos();emitter.targetIdentity=tank.identity;
        h.assertTrue(emitter.startPulse(),"Launch a real pulse toward storage");emitter.outputPaused=true;
        h.getLevel().setBlockAndUpdate(tank.getBlockPos().below(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.runAfterDelay(25,()->{h.assertTrue(tank.energy==100*U&&emitter.energy==900*U&&emitter.pulseAmount==0,"Storage accepts the pulse exactly once even while powered");h.succeed();});
    }
    @GameTest(template="empty",batch="redstone_production",timeoutTicks=110) public static void poweredDisruptorDoesNotGenerateAndRestartsAfterSignalRemoval(GameTestHelper h){
        for(int x=0;x<5;x++)for(int z=0;z<5;z++)h.setBlock(x,2,z,Blocks.STONE);
        var be=device(h,EnergyContent.Kind.DISRUPTOR,2);h.getLevel().setBlockAndUpdate(be.getBlockPos().above().west(),Blocks.WATER.defaultBlockState());h.getLevel().setBlockAndUpdate(be.getBlockPos().above().east(),Blocks.WATER.defaultBlockState());
        var signal=be.getBlockPos().below();h.getLevel().setBlockAndUpdate(signal,Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.runAfterDelay(45,()->{h.assertTrue(be.energy==0&&!be.getBlockState().getValue(EnergyBlock.ACTIVE),"Redstone prevents passive generation for a full cycle");h.getLevel().setBlockAndUpdate(signal,Blocks.STONE.defaultBlockState());
            h.runAfterDelay(45,()->{h.assertTrue(be.energy>0,"Passive generation resumes automatically");h.succeed();});});
    }
}
