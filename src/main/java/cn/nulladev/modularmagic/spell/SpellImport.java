package cn.nulladev.modularmagic.spell;

import cn.nulladev.modularmagic.registry.ModContent;
import net.minecraft.world.item.ItemStack;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;

/** Plan an exchange on copies before committing any physical inventory changes. */
public final class SpellImport {
    public static final int MAX_PACKET=24576;
    public static byte[] pack(String json){
        if(json.length()>SpellDocument.MAX_JSON)throw new IllegalArgumentException("gui.modularmagic.json.too_large");
        try{
            var bytes=new ByteArrayOutputStream();
            try(var gzip=new GZIPOutputStream(bytes)){gzip.write(json.getBytes(StandardCharsets.UTF_8));}
            if(bytes.size()>MAX_PACKET)throw new IllegalArgumentException("gui.modularmagic.json.too_large");
            return bytes.toByteArray();
        }catch(IOException e){throw new IllegalArgumentException("gui.modularmagic.json.invalid",e);}
    }
    public static String unpack(byte[] bytes){
        if(bytes.length>MAX_PACKET)throw new IllegalArgumentException("gui.modularmagic.json.too_large");
        try(var gzip=new GZIPInputStream(new ByteArrayInputStream(bytes))){
            byte[] decoded=gzip.readNBytes(SpellDocument.MAX_JSON*3+1);
            if(decoded.length>SpellDocument.MAX_JSON*3)throw new IllegalArgumentException("gui.modularmagic.json.too_large");
            String json=new String(decoded,StandardCharsets.UTF_8);
            if(json.length()>SpellDocument.MAX_JSON)throw new IllegalArgumentException("gui.modularmagic.json.too_large");
            return json;
        }catch(IOException e){throw new IllegalArgumentException("gui.modularmagic.json.invalid",e);}
    }
    public static Map<String,Integer> difference(SpellDocument current,SpellDocument imported) {
        if(!current.root.template.equals(imported.root.template))
            throw new IllegalArgumentException("gui.modularmagic.json.root_mismatch");
        var counts=new LinkedHashMap<String,Integer>();
        current.nodes().forEach(n->counts.merge(n.template,-1,Integer::sum));
        imported.nodes().forEach(n->counts.merge(n.template,1,Integer::sum));
        counts.values().removeIf(n->n==0);
        return Map.copyOf(counts);
    }
    public static List<ItemStack> exchange(SpellDocument current,SpellDocument imported,List<ItemStack> inventory) {
        var difference=difference(current,imported);
        var result=new ArrayList<ItemStack>();inventory.forEach(s->result.add(s.copy()));
        for(var entry:difference.entrySet())if(entry.getValue()>0){
            int needed=entry.getValue();var item=ModContent.NODES.get(entry.getKey()).get();
            for(var stack:result)if(stack.is(item)){
                int taken=Math.min(needed,stack.getCount());stack.shrink(taken);needed-=taken;if(needed==0)break;
            }
            if(needed>0)throw new IllegalArgumentException("gui.modularmagic.json.missing_nodes");
        }
        for(var entry:difference.entrySet())if(entry.getValue()<0){
            var returned=new ItemStack(ModContent.NODES.get(entry.getKey()).get());int remaining=-entry.getValue();
            for(var stack:result)if(!stack.isEmpty()&&ItemStack.isSameItemSameComponents(stack,returned)){
                int moved=Math.min(remaining,Math.max(0,stack.getMaxStackSize()-stack.getCount()));stack.grow(moved);remaining-=moved;
            }
            for(int i=0;i<result.size()&&remaining>0;i++)if(result.get(i).isEmpty()){
                int moved=Math.min(remaining,returned.getMaxStackSize());result.set(i,returned.copyWithCount(moved));remaining-=moved;
            }
            if(remaining>0)throw new IllegalArgumentException("gui.modularmagic.json.inventory_full");
        }
        return result;
    }
    private SpellImport() {}
}
