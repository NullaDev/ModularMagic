package cn.nulladev.modularmagic.client;

import cn.nulladev.modularmagic.spell.SpellDocument;
import com.google.gson.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Clipboard interchange for the assembly document; no file access or automatic item creation. */
public final class SpellJsonScreen extends Screen {
    private final WritingScreen parent;
    private final long revision;
    private String text;
    private MultiLineEditBox editor;
    private Component status=Component.empty();
    SpellJsonScreen(WritingScreen parent,String json,long revision){
        super(Component.translatable("gui.modularmagic.json.title"));this.parent=parent;this.revision=revision;
        text=pretty(json);
    }
    private static String pretty(String json){String formatted=new GsonBuilder().setPrettyPrinting().create().toJson(JsonParser.parseString(json));return formatted.length()<=SpellDocument.MAX_JSON?formatted:json;}
    private Component tr(String key){return Component.translatable("gui.modularmagic.json."+key);}
    @Override protected void init(){
        editor=addRenderableWidget(new MultiLineEditBox(font,16,66,width-32,Math.max(48,height-118),Component.empty(),title));
        editor.setCharacterLimit(SpellDocument.MAX_JSON);editor.setValue(text);editor.setValueListener(value->text=value);
        int gap=4,w=Math.min(100,(width-44)/4),x=(width-(w*4+gap*3))/2,y=height-28;
        addRenderableWidget(Button.builder(tr("paste"),b->{
            String clipboard=minecraft.keyboardHandler.getClipboard();
            if(clipboard.length()>SpellDocument.MAX_JSON){status=tr("too_large");return;}
            try{SpellDocument.fromJson(clipboard);clipboard=pretty(clipboard);}catch(RuntimeException ignored){}
            editor.setValue(clipboard);status=Component.empty();
        }).bounds(x,y,w,20).build());
        addRenderableWidget(Button.builder(tr("export"),b->{
            try{SpellDocument.fromJson(text);minecraft.keyboardHandler.setClipboard(text);status=tr("copied");}
            catch(RuntimeException e){status=tr("invalid");}
        }).bounds(x+w+gap,y,w,20).build());
        addRenderableWidget(Button.builder(tr("import"),b->{
            try{
                String json=SpellDocument.fromJson(text).toJson();
                cn.nulladev.modularmagic.spell.SpellImport.pack(json);
                minecraft.setScreen(parent);parent.importJson(json,revision);
            }catch(RuntimeException e){status=tr("gui.modularmagic.json.too_large".equals(e.getMessage())?"too_large":"invalid");}
        }).bounds(x+(w+gap)*2,y,w,20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.back"),b->onClose()).bounds(x+(w+gap)*3,y,w,20).build());
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        g.fill(0,0,width,height,0xff151b28);
        super.render(g,mx,my,partial);g.drawCenteredString(font,title,width/2,8,0xffe9e0ff);
        g.drawWordWrap(font,tr("help"),16,26,width-32,0xffbdc9db);
        g.drawString(font,font.plainSubstrByWidth(status.getString(),width-32),16,height-44,0xffffd792,false);
    }
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
