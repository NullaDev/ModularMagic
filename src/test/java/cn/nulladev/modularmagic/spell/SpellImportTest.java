package cn.nulladev.modularmagic.spell;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
final class SpellImportTest {
    @Test void exchangeCountsTemplatesRatherThanImportedIdentities(){
        var old=SpellDocument.create("root/instant");old.insert(old.root.id,"action",0,"action/sound");
        var next=SpellDocument.create("root/instant");var list=next.insert(next.root.id,"action",0,"action/list");
        next.insert(list.id,"children",0,"action/sound");next.insert(list.id,"children",1,"action/sound");
        assertEquals(Map.of("action/list",1,"action/sound",1),SpellImport.difference(old,next));
        assertEquals(Map.of("action/list",-1,"action/sound",-1),SpellImport.difference(next,old));
        assertTrue(SpellImport.difference(next,SpellDocument.fromJson(next.toJson())).isEmpty());
    }
    @Test void importingCannotChangeThePhysicalRootKind(){
        assertThrows(IllegalArgumentException.class,()->SpellImport.difference(SpellDocument.create("root/instant"),SpellDocument.create("root/charge")));
    }
    @Test void largeUnicodeDocumentsRoundTripWithinThePacketLimit(){
        String text="紫晶符文 JSON\n".repeat(5000);
        byte[] packet=SpellImport.pack(text);
        assertTrue(packet.length<SpellImport.MAX_PACKET);assertEquals(text,SpellImport.unpack(packet));
        assertThrows(IllegalArgumentException.class,()->SpellImport.pack("x".repeat(SpellDocument.MAX_JSON+1)));
        assertThrows(IllegalArgumentException.class,()->SpellImport.unpack(new byte[]{1,2,3}));
    }
}
