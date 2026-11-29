package cn.nulladev.modularmagic.energy;

import cn.nulladev.modularmagic.ModularMagic;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import java.util.*;

/** Index only loaded lamps; spawn checks never load chunks or iterate every energy device. */
@EventBusSubscriber(modid=ModularMagic.MOD_ID)
public final class SpawnWard {
    private static final Map<ServerLevel,Set<BlockPos>> LOADED=new WeakHashMap<>();
    public static void add(ServerLevel level,BlockPos pos){
        if(level.getBlockEntity(pos) instanceof EnergyBlockEntity be&&be.kind().wardLamp())
            LOADED.computeIfAbsent(level,k->new HashSet<>()).add(pos.immutable());
    }
    public static void remove(ServerLevel level,BlockPos pos){var set=LOADED.get(level);if(set!=null)set.remove(pos);}
    public static boolean prevents(ServerLevel level,EntityType<?> type,MobSpawnType reason,Vec3 position){
        if(reason!=MobSpawnType.NATURAL&&reason!=MobSpawnType.CHUNK_GENERATION&&reason!=MobSpawnType.PATROL&&reason!=MobSpawnType.REINFORCEMENT)return false;
        var category=type.getCategory();
        if(category==MobCategory.MISC)return false;
        var expected=category==MobCategory.MONSTER?EnergyContent.Kind.MONSTER_LAMP:EnergyContent.Kind.CREATURE_LAMP;
        int radius=EnergyConfig.WARD_RADIUS.get();
        for(var pos:LOADED.getOrDefault(level,Set.of())){
            if(pos.distToCenterSqr(position)>(double)radius*radius)continue;
            var be=EnergyWorld.device(level,pos);
            if(be!=null&&be.kind()==expected&&be.wardActive())return true;
        }
        return false;
    }
    @SubscribeEvent public static void placement(MobSpawnEvent.SpawnPlacementCheck event){
        if(prevents(event.getLevel().getLevel(),event.getEntityType(),event.getSpawnType(),Vec3.atCenterOf(event.getPos())))
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
    }
    @SubscribeEvent public static void position(MobSpawnEvent.PositionCheck event){
        if(prevents(event.getLevel().getLevel(),event.getEntity().getType(),event.getSpawnType(),event.getEntity().position()))
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }
    private SpawnWard(){}
}
