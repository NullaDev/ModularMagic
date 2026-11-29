package cn.nulladev.modularmagic;

import cn.nulladev.modularmagic.client.*;
import cn.nulladev.modularmagic.menu.WritingMenu;
import cn.nulladev.modularmagic.registry.ModContent;
import cn.nulladev.modularmagic.spell.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid=ModularMagic.MOD_ID,value=Dist.CLIENT)
public final class JsonClientSmoke {
    private static int ticks,stage,changed;
    private static volatile boolean ready,verified;
    private static String json,clipboard;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("modularmagic.alphaJsonSmoke"))return;
        var mc=Minecraft.getInstance();
        try{
            if(++ticks>2400)throw new IllegalStateException("JSON smoke timeout stage="+stage);
            if(mc.player==null||mc.getSingleplayerServer()==null||ticks-changed<15)return;
            if(stage==0){
                clipboard=mc.keyboardHandler.getClipboard();mc.options.pauseOnLostFocus=false;mc.options.guiScale().set(2);mc.resizeDisplay();
                var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                    var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);p.setGameMode(GameType.SURVIVAL);p.setInvulnerable(true);p.getInventory().clearContent();
                    var l=p.serverLevel();for(int x=-3;x<=3;x++)for(int z=-3;z<=4;z++)l.setBlockAndUpdate(new BlockPos(x,99,z),Blocks.STONE.defaultBlockState());
                    var pos=new BlockPos(0,100,0);l.setBlockAndUpdate(pos,ModContent.WRITING_TABLE.get().defaultBlockState());p.teleportTo(.5,100,2.5);
                    var original=SpellDocument.create("root/instant");original.insert(original.root.id,"trigger_type",0,"trigger/self_pos");original.insert(original.root.id,"action",0,"action/sound");
                    ((cn.nulladev.modularmagic.world.WritingTableBlockEntity)l.getBlockEntity(pos)).inventory().setItem(0,cn.nulladev.modularmagic.item.SpellCoreItem.write(original,SpellCompiler.compile(original,l.registryAccess())));
                    var next=SpellDocument.create("root/instant");next.insert(next.root.id,"trigger_type",0,"trigger/self_pos");var list=next.insert(next.root.id,"action",0,"action/list");next.insert(list.id,"children",0,"action/sound");next.insert(list.id,"children",1,"action/sound");json=next.toJson();
                    p.getInventory().setItem(0,ModContent.NODES.get("action/list").toStack());p.getInventory().setItem(1,ModContent.NODES.get("action/sound").toStack());
                    p.openMenu(new SimpleMenuProvider((n,inv,u)->new WritingMenu(n,inv,pos),Component.translatable("block.modularmagic.spell_writing_table")),b->b.writeBlockPos(pos));ready=true;
                });next();return;
            }
            if(stage==1&&ready&&mc.screen instanceof WritingScreen){press(mc,"JSON");next();return;}
            if(stage==2&&mc.screen instanceof SpellJsonScreen){
                require(mc.player.containerMenu instanceof WritingMenu,"JSON screen lost writing-table session");mc.keyboardHandler.setClipboard(json);press(mc,Component.translatable("gui.modularmagic.json.paste").getString());next();return;
            }
            if(stage==3&&mc.screen instanceof SpellJsonScreen){
                var box=(MultiLineEditBox)mc.screen.children().stream().filter(MultiLineEditBox.class::isInstance).findFirst().orElseThrow();require(SpellDocument.fromJson(box.getValue()).toJson().equals(json),"Paste did not populate JSON text");
                press(mc,Component.translatable("gui.modularmagic.json.export").getString());require(SpellDocument.fromJson(mc.keyboardHandler.getClipboard()).nodes().size()==5,"Export did not preserve the assembly");
                Screenshot.grab(mc.gameDirectory,"alpha-json-editor.png",mc.getMainRenderTarget(),message->{});next();return;
            }
            if(stage==4&&mc.screen instanceof SpellJsonScreen){press(mc,Component.translatable("gui.modularmagic.json.import").getString());next();return;}
            if(stage==5&&mc.screen instanceof WritingScreen screen&&screen.getMenu().document()!=null&&screen.getMenu().document().nodes().size()==5){
                require(mc.player.getInventory().countItem(ModContent.NODES.get("action/list").get())==0&&mc.player.getInventory().countItem(ModContent.NODES.get("action/sound").get())==0,"Server did not consume JSON import gems");
                Screenshot.grab(mc.gameDirectory,"alpha-json-imported.png",mc.getMainRenderTarget(),message->{});screen.onClose();next();return;
            }
            if(stage==6){var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);
                var table=(cn.nulladev.modularmagic.world.WritingTableBlockEntity)p.serverLevel().getBlockEntity(new BlockPos(0,100,0));
                require(cn.nulladev.modularmagic.item.SpellCoreItem.read(table.inventory().getItem(0)).nodes().size()==5,"Imported core did not persist");verified=true;
            });next();return;}
            if(stage==7&&verified){mc.keyboardHandler.setClipboard(clipboard);ModularMagic.LOGGER.info("ALPHA_JSON_SMOKE_SUCCESS: real JSON UI, clipboard and server material exchange verified");mc.stop();}
        }catch(Throwable e){if(clipboard!=null)mc.keyboardHandler.setClipboard(clipboard);ModularMagic.LOGGER.error("ALPHA_JSON_SMOKE_FAILED stage="+stage,e);mc.stop();}
    }
    private static void press(Minecraft mc,String text){var button=(Button)mc.screen.children().stream().filter(e->e instanceof Button b&&b.getMessage().getString().equals(text)).findFirst().orElseThrow();button.onPress();}
    private static void require(boolean condition,String text){if(!condition)throw new IllegalStateException(text);}
    private static void next(){stage++;changed=ticks;}
}
