package cn.nulladev.modularmagic.client;

import cn.nulladev.modularmagic.ModularMagic;
import cn.nulladev.modularmagic.energy.*;
import cn.nulladev.modularmagic.item.CoreWandItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid=ModularMagic.MOD_ID,value=Dist.CLIENT)
public final class GeneratorRangeOverlay {
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS)return;
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null||mc.options.hideGui||mc.player.isSpectator())return;
        if(!showsRange(mc.player.getMainHandItem())&&!showsRange(mc.player.getOffhandItem()))return;
        if(!(mc.hitResult instanceof BlockHitResult hit)
                ||!(mc.level.getBlockEntity(hit.getBlockPos()) instanceof EnergyBlockEntity be)
                ||be.kind()!=EnergyContent.Kind.GENERATOR||be.generator.rule()==null)return;
        var camera=event.getCamera().getPosition();
        var pose=event.getPoseStack();
        var buffers=mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-camera.x,-camera.y,-camera.z);
        LevelRenderer.renderLineBox(pose,buffers.getBuffer(RenderType.lines()),be.generator.bounds(),.35F,.9F,1F,.8F);
        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }
    private static boolean showsRange(ItemStack stack){
        return stack.getItem() instanceof CoreWandItem||stack.is(EnergyContent.LINK.get());
    }
    private GeneratorRangeOverlay(){}
}
