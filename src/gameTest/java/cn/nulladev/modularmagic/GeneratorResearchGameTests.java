package cn.nulladev.modularmagic;

import cn.nulladev.modularmagic.energy.*;
import cn.nulladev.modularmagic.generator.*;
import cn.nulladev.modularmagic.research.*;
import cn.nulladev.modularmagic.spell.*;
import cn.nulladev.modularmagic.mana.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.*;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import java.util.*;

@GameTestHolder(ModularMagic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GeneratorResearchGameTests{
    private static final long U=ManaStorage.SCALE;
    @GameTest(template="empty",batch="generators") public static void anyEnchantmentAddsOneArmorBonusAndDurabilityStillMatters(GameTestHelper h){
        var registry=h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var plain=new ItemStack(Items.IRON_CHESTPLATE);
        h.assertTrue(GeneratorCatalog.armorYield(plain)==4000,"Plain iron chestplate keeps its base yield");
        for(var key:List.of(Enchantments.PROTECTION,Enchantments.UNBREAKING,Enchantments.BINDING_CURSE)){
            var stack=plain.copy();stack.enchant(registry.getOrThrow(key),1);
            h.assertTrue(GeneratorCatalog.armorYield(stack)==4400,"Every enchantment, including curses, adds the same 10 percent");
        }
        var multiple=plain.copy();multiple.enchant(registry.getOrThrow(Enchantments.PROTECTION),4);multiple.enchant(registry.getOrThrow(Enchantments.UNBREAKING),3);
        h.assertTrue(GeneratorCatalog.armorYield(multiple)==4400,"Levels and multiple enchantments never stack the bonus");
        multiple.setDamageValue(multiple.getMaxDamage()/2);
        h.assertTrue(GeneratorCatalog.armorYield(multiple)==2200,"The same bonus respects remaining durability");h.succeed();
    }
    @GameTest(template="empty",batch="generators") public static void equipmentScansAllStandsAndAlwaysRejectsNetheriteAndTurtleShells(GameTestHelper h){
        var b=machine(h,"equipment");var level=h.getLevel();
        var excluded=List.of(Items.NETHERITE_HELMET,Items.NETHERITE_CHESTPLATE,Items.NETHERITE_LEGGINGS,Items.NETHERITE_BOOTS,Items.TURTLE_HELMET);
        var original=GeneratorCatalog.ARMOR_YIELDS.get();var configured=new ArrayList<String>(original);
        for(var item:excluded)configured.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item)+"=999");
        try{
            GeneratorCatalog.ARMOR_YIELDS.set(configured);
            for(var item:excluded)h.assertTrue(GeneratorCatalog.armorYield(new ItemStack(item))==0,"Forbidden armor stays rejected even in legacy/custom configs");
            var rejected=new ArmorStand(level,b.getBlockPos().getX()+.5,b.getBlockPos().getY()+1,b.getBlockPos().getZ()+.5);
            rejected.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.TURTLE_HELMET));rejected.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.NETHERITE_CHESTPLATE));level.addFreshEntity(rejected);
            var outside=new ArmorStand(level,b.getBlockPos().getX()+3.5,b.getBlockPos().getY(),b.getBlockPos().getZ()+.5);
            outside.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));level.addFreshEntity(outside);
            b.generator.tick();h.assertTrue(b.energy==0&&!outside.getItemBySlot(EquipmentSlot.CHEST).isEmpty(),"Excluded and out-of-range armor is never consumed");
            for(int i=0;i<2;i++){
                var stand=new ArmorStand(level,b.getBlockPos().getX()+i+.5,b.getBlockPos().getY(),b.getBlockPos().getZ()+.5);
                stand.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));level.addFreshEntity(stand);
                b.generator.cooldown=0;b.generator.retry=0;b.generator.tick();
                h.assertTrue(stand.getItemBySlot(EquipmentSlot.CHEST).isEmpty(),"Every nearby stand is eligible without binding");
            }
            h.assertTrue(b.energy==8000*U&&!rejected.getItemBySlot(EquipmentSlot.HEAD).isEmpty()&&!rejected.getItemBySlot(EquipmentSlot.CHEST).isEmpty(),"Only allowed armor contributes energy");
        }finally{GeneratorCatalog.ARMOR_YIELDS.set(original);}
        h.succeed();
    }
    @GameTest(template="empty",batch="generators") public static void enchantedArmorNeedsRoomForItsBonusAndHonorsPause(GameTestHelper h){
        var b=machine(h,"equipment");var level=h.getLevel();
        var stack=new ItemStack(Items.IRON_CHESTPLATE);stack.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.BINDING_CURSE),1);
        var stand=new ArmorStand(level,b.getBlockPos().getX()+.5,b.getBlockPos().getY()+1,b.getBlockPos().getZ()+.5);stand.setItemSlot(EquipmentSlot.CHEST,stack);level.addFreshEntity(stand);
        b.energy=b.capacity()-4000*U;b.generator.tick();
        h.assertTrue(!stand.getItemBySlot(EquipmentSlot.CHEST).isEmpty()&&b.energy==b.capacity()-4000*U,"The base yield fitting is not enough when the enchanted bonus will not fit");
        b.energy=0;b.outputPaused=true;b.generator.retry=0;b.generator.tick();h.assertTrue(!stand.getItemBySlot(EquipmentSlot.CHEST).isEmpty(),"Paused machines preserve enchanted armor");
        b.outputPaused=false;b.generator.tick();h.assertTrue(stand.getItemBySlot(EquipmentSlot.CHEST).isEmpty()&&b.energy==4400*U,"An unbound cursed armor piece is consumed exactly once with its bonus");h.succeed();
    }
    @GameTest(template="empty",batch="generators") public static void musicScansUnboundJukeboxesAndHonorsRangeCapacityPauseAndCooldown(GameTestHelper h){
        var b=machine(h,"music");var level=h.getLevel();
        // Playing jukeboxes emit redstone; keep them away from the machine's pause input.
        var first=b.getBlockPos().east(2);var second=b.getBlockPos().west(2);var outside=b.getBlockPos().east(3);
        for(var p:List.of(first,second,outside)){level.setBlock(p,Blocks.JUKEBOX.defaultBlockState(),2);((JukeboxBlockEntity)level.getBlockEntity(p)).setItem(0,new ItemStack(Items.MUSIC_DISC_CAT));}
        b.energy=b.capacity();b.generator.tick();b.energy=0;b.outputPaused=true;b.generator.tick();
        h.assertTrue(!((JukeboxBlockEntity)level.getBlockEntity(first)).getItem(0).isEmpty()&&!((JukeboxBlockEntity)level.getBlockEntity(second)).getItem(0).isEmpty(),"Full or paused machines leave all records intact");
        b.outputPaused=false;b.generator.tick();long value=b.generator.rule().yield(0)*U;
        h.assertTrue(b.energy==value,"One unbound jukebox supplies exactly one record per cycle");b.generator.tick();h.assertTrue(b.energy==value,"Cooldown prevents immediate consumption of the other record");
        b.generator.cooldown=0;b.generator.tick();h.assertTrue(b.energy==2*value,"The second unbound jukebox is discovered automatically");
        h.assertTrue(((JukeboxBlockEntity)level.getBlockEntity(first)).getItem(0).isEmpty()&&((JukeboxBlockEntity)level.getBlockEntity(second)).getItem(0).isEmpty()&&!((JukeboxBlockEntity)level.getBlockEntity(outside)).getItem(0).isEmpty(),"In-range records are consumed and the out-of-range record remains");h.succeed();
    }
    @GameTest(template="empty",batch="generators") public static void lavaOnlyDrainsCauldronsBelowUnobstructedStalactites(GameTestHelper h){
        var b=machine(h,"lava");var level=h.getLevel();
        var source=b.getBlockPos().west();var pot=b.getBlockPos().east(3);
        level.setBlock(source,Blocks.LAVA.defaultBlockState(),2);
        level.setBlock(pot,Blocks.LAVA_CAULDRON.defaultBlockState(),2);
        var tip=pot.above(2);
        level.setBlock(tip.above(),Blocks.STONE.defaultBlockState(),2);
        level.setBlock(tip,Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION,net.minecraft.core.Direction.UP),2);
        b.generator.tick();
        h.assertTrue(b.energy==0&&level.getBlockState(source).is(Blocks.LAVA)&&level.getBlockState(pot).is(Blocks.LAVA_CAULDRON),"Lava sources and pots below upward dripstone are ignored");
        level.setBlock(tip,level.getBlockState(tip).setValue(PointedDripstoneBlock.TIP_DIRECTION,net.minecraft.core.Direction.DOWN),2);
        level.setBlock(pot.above(),Blocks.STONE.defaultBlockState(),2);b.generator.retry=0;b.generator.tick();
        h.assertTrue(b.energy==0&&level.getBlockState(pot).is(Blocks.LAVA_CAULDRON),"Blocked drip paths cannot supply the generator");
        level.setBlock(pot.above(),Blocks.AIR.defaultBlockState(),2);b.generator.retry=0;b.generator.tick();
        h.assertTrue(b.energy==b.generator.rule().yield(0)*U&&level.getBlockState(pot).is(Blocks.CAULDRON),"A pot three blocks away drains once in the expanded range");
        h.assertTrue(level.getBlockState(source).is(Blocks.LAVA)&&level.getBlockState(tip).is(Blocks.POINTED_DRIPSTONE),"The source and dripstone remain intact");h.succeed();
    }
    @GameTest(template="empty",batch="generators") public static void lavaLeavesBareCauldronsAndHonorsCapacityAndPause(GameTestHelper h){
        var b=machine(h,"lava");var level=h.getLevel();var pot=b.getBlockPos().east();
        level.setBlock(pot,Blocks.LAVA_CAULDRON.defaultBlockState(),2);b.generator.tick();
        h.assertTrue(b.energy==0&&level.getBlockState(pot).is(Blocks.LAVA_CAULDRON),"A full cauldron without dripstone is ignored");
        level.setBlock(pot.above(2),Blocks.STONE.defaultBlockState(),2);
        level.setBlock(pot.above(),Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION,net.minecraft.core.Direction.DOWN),2);
        b.generator.retry=0;b.energy=b.capacity();b.generator.tick();
        h.assertTrue(level.getBlockState(pot).is(Blocks.LAVA_CAULDRON),"Full generators leave lava in the cauldron");
        b.energy=0;b.outputPaused=true;b.generator.tick();
        h.assertTrue(b.energy==0&&level.getBlockState(pot).is(Blocks.LAVA_CAULDRON),"Paused generators leave lava in the cauldron");h.succeed();
    }
    private static EnergyBlockEntity machine(GameTestHelper h,String id){var p=h.absolutePos(new BlockPos(2,2,2));h.getLevel().removeBlock(p,false);h.getLevel().setBlockAndUpdate(p,EnergyContent.BLOCKS.get(EnergyContent.Kind.GENERATOR).get().defaultBlockState());var b=(EnergyBlockEntity)h.getLevel().getBlockEntity(p);b.generator.ruleId=id;b.generator.cooldown=0;EnergyWorld.add(h.getLevel(),p);return b;}
    private static ItemEntity drop(GameTestHelper h,EnergyBlockEntity b,ItemStack stack){var p=b.getBlockPos().above().getCenter();var e=new ItemEntity(h.getLevel(),p.x,p.y,p.z,stack);e.setNoGravity(true);h.getLevel().addFreshEntity(e);return e;}
    private static ServerPlayer player(GameTestHelper h){var p=net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),"RuneTester"));p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.getInventory().clearContent();p.setPos(h.absolutePos(new BlockPos(2,3,2)).getCenter());return p;}
    @GameTest(template="empty",batch="generators") public static void railsConsumeOnlyWhatFitsAndHaveOrdinaryPlacementFee(GameTestHelper h){
        var b=machine(h,"rails");long value=b.generator.rule().yield(0);b.energy=b.capacity()-2*value*U;var rails=drop(h,b,new ItemStack(Items.POWERED_RAIL,5));b.generator.tick();h.assertTrue(rails.getItem().getCount()==3&&b.energy==b.capacity(),"Only two real rails fit; remaining three must survive");h.assertTrue(cn.nulladev.modularmagic.spell.billing.CostRules.evaluate(cn.nulladev.modularmagic.spell.billing.CostRules.snapshot().get("action/set_block"),Map.of())==200,"Rails use the ordinary configured placement fee");h.succeed();}
    @GameTest(template="empty",batch="generators") public static void fullAndPausedMachinesNeverEatInputs(GameTestHelper h){var b=machine(h,"water");var p=b.getBlockPos().east();h.getLevel().setBlockAndUpdate(p,Blocks.WATER.defaultBlockState());b.energy=b.capacity();b.generator.tick();h.assertTrue(h.getLevel().getBlockState(p).is(Blocks.WATER)&&b.generator.signal==15,"Full machine must leave water intact");b.energy=0;b.outputPaused=true;b.generator.tick();h.assertTrue(h.getLevel().getBlockState(p).is(Blocks.WATER)&&b.generator.signal==0,"Paused machine leaves water intact");b.outputPaused=false;b.generator.tick();h.assertTrue(h.getLevel().getBlockState(p).isAir()&&b.energy==100*U,"Water input is removed once and yields configured aether");h.succeed();}
    @GameTest(template="empty",batch="generators") public static void snowUsesItsChunkAndRequiresFullFirstCooldown(GameTestHelper h){var b=machine(h,"snow");b.generator.placed();var box=b.generator.bounds();var chunk=new net.minecraft.world.level.ChunkPos(b.getBlockPos());h.assertTrue(box.minX==chunk.getMinBlockX()&&box.maxX==chunk.getMaxBlockX()+1&&box.minZ==chunk.getMinBlockZ()&&box.maxZ==chunk.getMaxBlockZ()+1,"Snow field is exactly its chunk, including negative chunk coordinates");b.generator.tick();h.assertTrue(b.energy==0&&b.generator.cooldown==b.generator.rule().period.get()-1,"Placement must wait the complete snow cycle");var saved=b.generator.save();b.generator.load(saved);h.assertTrue(b.generator.cooldown==b.generator.rule().period.get()-1,"Saving must not reset cooldown");h.succeed();}
    @GameTest(template="empty",batch="generators") public static void chorusReallyReturnsToItsGrowingState(GameTestHelper h){var b=machine(h,"chorus");var p=b.getBlockPos().east().above();h.getLevel().setBlock(p.below(),Blocks.END_STONE.defaultBlockState(),2);h.getLevel().setBlock(p,Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE,5),2);b.generator.tick();h.assertTrue(h.getLevel().getBlockState(p).getValue(ChorusFlowerBlock.AGE)==0&&b.energy==1600*U,"Dead flowers become young flowers");h.succeed();}
    @GameTest(template="empty",batch="generators") public static void tntEventCapturesBeforeExplosionButCannotSkipCooldown(GameTestHelper h){var b=machine(h,"tnt");var p=b.getBlockPos().above().getCenter();var t=new PrimedTnt(h.getLevel(),p.x,p.y,p.z,null);t.setFuse(1);h.getLevel().addFreshEntity(t);h.runAfterDelay(2,()->{h.assertTrue(t.isRemoved()&&b.energy==8000*U&&!b.isRemoved(),"Even a last-tick TNT is intercepted before explosion");var next=new PrimedTnt(h.getLevel(),p.x,p.y,p.z,null);next.setFuse(40);h.assertTrue(!b.generator.captureTnt(next)&&!next.isRemoved(),"TNT continues its fuse during the 10-second cooldown");b.generator.cooldown=0;b.energy=b.capacity();h.assertTrue(!b.generator.captureTnt(next),"A full cache cannot disarm TNT");b.energy=0;b.outputPaused=true;h.assertTrue(!b.generator.captureTnt(next),"Paused generators cannot act as free TNT disposal");h.succeed();});}
    @GameTest(template="empty",batch="generators") public static void cureFailsWithoutReplacingOrReleasingTheZombie(GameTestHelper h){
        var b=machine(h,"curing");var p=b.getBlockPos().above().getCenter();var z=new ZombieVillager(EntityType.ZOMBIE_VILLAGER,h.getLevel());z.setPos(p);z.setNoAi(true);z.setInvulnerable(true);z.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,1200));h.getLevel().addFreshEntity(z);var id=z.getUUID();var apple=drop(h,b,new ItemStack(Items.GOLDEN_APPLE));
        b.generator.tick();h.assertTrue(!z.isConverting()&&!z.hasEffect(MobEffects.WEAKNESS)&&apple.isRemoved()&&b.generator.reserved==1200000*U,"The device consumes apple and weakness without starting vanilla conversion");
        b.outputPaused=true;int before=b.generator.cureRemaining;b.generator.tick();h.assertTrue(b.generator.cureRemaining==before,"Redstone pauses the device's own timer");
        var saved=b.generator.save();b.generator.cureRemaining=0;b.generator.load(saved);h.assertTrue(b.generator.cureRemaining==before&&b.generator.reserved==1200000*U,"The entire pending cycle survives saving");
        b.outputPaused=false;b.generator.cureRemaining=1;b.generator.tick();h.assertTrue(!z.isConverting()&&z.isAlive()&&id.equals(z.getUUID())&&b.energy==1200000*U&&b.generator.reserved==0,"Completion keeps the exact zombie and produces energy once");
        b.generator.retry=0;b.generator.cooldown=0;var spare=drop(h,b,new ItemStack(Items.GOLDEN_APPLE));b.generator.tick();h.assertTrue(!spare.isRemoved()&&b.energy==1200000*U,"A new cycle needs fresh weakness");h.succeed();
    }
    @GameTest(template="empty",batch="generators") public static void ordinaryCuringIsUnaffected(GameTestHelper h){
        var z=new ZombieVillager(EntityType.ZOMBIE_VILLAGER,h.getLevel());z.setPos(h.absolutePos(new BlockPos(1,2,1)).getCenter());z.setNoAi(true);z.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,1200));h.getLevel().addFreshEntity(z);var p=player(h);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.GOLDEN_APPLE));z.interact(p,net.minecraft.world.InteractionHand.MAIN_HAND);h.assertTrue(z.isConverting()&&p.getMainHandItem().isEmpty(),"A player's ordinary golden apple still starts vanilla curing");h.succeed();
    }
    @GameTest(template="empty",batch="generators") public static void brokenCuringDeviceReleasesItsClaimWithoutStartingConversion(GameTestHelper h){
        var b=machine(h,"curing");var z=new ZombieVillager(EntityType.ZOMBIE_VILLAGER,h.getLevel());z.setPos(b.getBlockPos().above().getCenter());z.setNoAi(true);z.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,1200));h.getLevel().addFreshEntity(z);drop(h,b,new ItemStack(Items.GOLDEN_APPLE));b.generator.tick();h.getLevel().removeBlock(b.getBlockPos(),false);h.assertTrue(z.isAlive()&&!z.isConverting()&&!z.getPersistentData().contains("ModularMagicCure"),"Breaking the device only discards its pending cycle, with no vanilla cure left running");h.succeed();
    }
    @GameTest(template="empty",batch="generators")
    public static void comparatorsFollowRemainingCooldown(GameTestHelper h) {
        for (String id : GeneratorCatalog.RULES.keySet()) {
            var b = machine(h, id);
            var state = b.getBlockState();
            int period = b.generator.rule().period.get();
            b.generator.cooldown = period;
            h.assertTrue(state.getAnalogOutputSignal(h.getLevel(), b.getBlockPos()) == (period == 0 ? 0 : 15),
                    "Full cooldown must output strength 15 when enabled: " + id);
            if (period >= 15) {
                b.generator.cooldown = period / 2;
                h.assertTrue(state.getAnalogOutputSignal(h.getLevel(), b.getBlockPos()) == 8,
                        "Half the cooldown must round up to strength 8: " + id);
                b.generator.cooldown = 1;
                h.assertTrue(state.getAnalogOutputSignal(h.getLevel(), b.getBlockPos()) == 1,
                        "One remaining tick must output strength 1: " + id);
            }
            b.generator.cooldown = 0;
            b.energy = b.capacity();
            b.generator.signal = 15;
            h.assertTrue(state.getAnalogOutputSignal(h.getLevel(), b.getBlockPos()) == 0,
                    "A finished cooldown must output strength 0 even with a full buffer: " + id);
        }
        h.succeed();
    }
    @GameTest(template="empty",batch="generators") public static void everyNodeHasFiniteStructurallyValidResearchAndKnowledgeMapping(GameTestHelper h){for(var t:NodeCatalog.all()){var d=ResearchCatalog.reference(t.id());h.assertTrue(d.structuralErrors().isEmpty(),"Invalid research structure: "+t.id()+" "+d.structuralErrors());h.assertTrue(d.nodes().stream().anyMatch(n->n.template.equals(t.id())),"Missing research target "+t.id());h.assertTrue(ResearchCatalog.all().stream().anyMatch(k->k.nodes().contains(t.id())),"Unmapped node "+t.id());var copy=SpellDocument.fromJson(d.toJson());h.assertTrue(ResearchCatalog.equivalent(copy.root,d.root),"Round-trip changed the research");}h.succeed();}
    @GameTest(template="empty",batch="generators") public static void puzzleInkIsPaidOnceAndVirtualPiecesCannotBeMultiplied(GameTestHelper h){var p=player(h);var pos=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlockAndUpdate(pos,ResearchContent.TABLE.get().defaultBlockState());ResearchCatalog.get("K00").nodes().forEach(n->ResearchKnowledge.learn(p,n));ResearchKnowledge.save(p,"observed:K01","yes");ResearchKnowledge.save(p,"active","K01");var m=new ResearchMenu(3,p.getInventory(),pos,false);m.supplies.setItem(0,ResearchNoteItem.create("K01",false));m.supplies.setItem(1,ResearchContent.INK.toStack());int cost=m.inkCost;m.apply(m.revision,"{\"op\":\"start\"}");h.assertTrue(m.paid&&m.supplies.getItem(1).getDamageValue()==cost,"One ink payment starts the course");m.removed(p);var reopened=new ResearchMenu(4,p.getInventory(),pos,false);h.assertTrue(!reopened.paid&&reopened.document==null&&m.supplies.getItem(1).getDamageValue()==cost,"An unfinished attempt clears progress and keeps its spent ink spent");h.assertTrue(reopened.slots.size()==46&&reopened.getCarried().isEmpty(),"Supplies and backpack slots must stay separate from virtual research pieces");h.succeed();}
    @GameTest(template="empty",batch="generators") public static void knowledgeAddsFocusWithoutGivingFreeKnowledgeOnDeath(GameTestHelper h){var p=player(h);double before=PlayerFocus.maximum(p);ResearchCatalog.get("K01").nodes().forEach(n->ResearchKnowledge.learn(p,n));h.assertTrue(PlayerFocus.maximum(p)==before+.5,"A complete knowledge group adds its configured focus bonus");h.assertTrue(!ResearchKnowledge.knows(p,"effect/damage"),"Research does not grant unrelated pieces");h.succeed();}
}
