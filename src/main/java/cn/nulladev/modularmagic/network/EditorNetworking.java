package cn.nulladev.modularmagic.network;

import cn.nulladev.modularmagic.ModularMagic;
import cn.nulladev.modularmagic.menu.WritingMenu;
import cn.nulladev.modularmagic.spell.SpellDocument;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class EditorNetworking {
    public record Import(int container,long revision,String document) implements CustomPacketPayload {
        public static final Type<Import> TYPE=new Type<>(ModularMagic.id("editor_import"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Import> CODEC=new StreamCodec<>() {
            public Import decode(RegistryFriendlyByteBuf b){return new Import(b.readVarInt(),b.readLong(),cn.nulladev.modularmagic.spell.SpellImport.unpack(b.readByteArray(cn.nulladev.modularmagic.spell.SpellImport.MAX_PACKET)));}
            public void encode(RegistryFriendlyByteBuf b,Import p){b.writeVarInt(p.container);b.writeLong(p.revision);b.writeByteArray(cn.nulladev.modularmagic.spell.SpellImport.pack(p.document));}
        };
        @Override public Type<Import> type(){return TYPE;}
    }
    public record FocusSnapshot(double value, double maximum, boolean tripped) implements CustomPacketPayload {
        public static final Type<FocusSnapshot> TYPE = new Type<>(ModularMagic.id("focus_snapshot"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FocusSnapshot> CODEC = new StreamCodec<>() {
            public FocusSnapshot decode(RegistryFriendlyByteBuf buf) { return new FocusSnapshot(buf.readDouble(), buf.readDouble(), buf.readBoolean()); }
            public void encode(RegistryFriendlyByteBuf buf, FocusSnapshot value) { buf.writeDouble(value.value); buf.writeDouble(value.maximum); buf.writeBoolean(value.tripped); }
        };
        @Override public Type<FocusSnapshot> type() { return TYPE; }
    }
    public record Edit(int container, long revision, String command) implements CustomPacketPayload {
        public static final Type<Edit> TYPE = new Type<>(ModularMagic.id("editor_edit"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Edit> CODEC = new StreamCodec<>() {
            public Edit decode(RegistryFriendlyByteBuf buf) { return new Edit(buf.readVarInt(), buf.readLong(), buf.readUtf(32768)); }
            public void encode(RegistryFriendlyByteBuf buf, Edit value) {
                buf.writeVarInt(value.container); buf.writeLong(value.revision); buf.writeUtf(value.command, 32768);
            }
        };
        @Override public Type<Edit> type() { return TYPE; }
    }

    public record Snapshot(int container, long revision, String document, boolean complete, String status) implements CustomPacketPayload {
        public static final Type<Snapshot> TYPE = new Type<>(ModularMagic.id("editor_snapshot"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Snapshot> CODEC = new StreamCodec<>() {
            public Snapshot decode(RegistryFriendlyByteBuf buf) {
                return new Snapshot(buf.readVarInt(), buf.readLong(), buf.readUtf(SpellDocument.MAX_JSON), buf.readBoolean(), buf.readUtf(16384));
            }
            public void encode(RegistryFriendlyByteBuf buf, Snapshot value) {
                buf.writeVarInt(value.container); buf.writeLong(value.revision);
                buf.writeUtf(value.document, SpellDocument.MAX_JSON); buf.writeBoolean(value.complete); buf.writeUtf(value.status, 16384);
            }
        };
        @Override public Type<Snapshot> type() { return TYPE; }
    }

    private EditorNetworking() {}
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("2");
        registrar.playToServer(Import.TYPE,Import.CODEC,(packet,context)->context.enqueueWork(()->{
            if(context.player().containerMenu instanceof WritingMenu menu&&menu.containerId==packet.container())
                menu.importJson(packet.revision(),packet.document());
        }));
        registrar.playToClient(cn.nulladev.modularmagic.research.ResearchNetworking.Knowledge.TYPE,cn.nulladev.modularmagic.research.ResearchNetworking.Knowledge.CODEC,(packet,context)->context.enqueueWork(()->context.player().setData(cn.nulladev.modularmagic.research.ResearchKnowledge.DATA,packet.data())));
        registrar.playToClient(NodeVisual.TYPE, NodeVisual.CODEC, (packet, context) -> context.enqueueWork(() -> packet.handle(context.player().level())));
        registrar.playToClient(EnergyVisual.TYPE, EnergyVisual.CODEC,
                (packet, context) -> context.enqueueWork(() -> packet.show(context.player().level())));
        registrar.playToClient(FocusSnapshot.TYPE, FocusSnapshot.CODEC, (packet, context) -> context.enqueueWork(() -> {
            context.player().setData(cn.nulladev.modularmagic.mana.PlayerFocus.CLIENT_MAX, packet.maximum());
            context.player().setData(cn.nulladev.modularmagic.mana.PlayerFocus.VALUE, packet.value());
            context.player().setData(cn.nulladev.modularmagic.mana.PlayerFocus.TRIPPED, packet.tripped());
        }));
        registrar.playToClient(CastVisual.TYPE, CastVisual.CODEC, (packet, context) ->
                context.enqueueWork(() -> packet.handle(context.player().level())));
        registrar.playToServer(Edit.TYPE, Edit.CODEC, (packet, context) -> context.enqueueWork(() -> {
            if (context.player().containerMenu instanceof WritingMenu menu && menu.containerId == packet.container())
                menu.apply(packet.revision(), packet.command());
            else if(context.player().containerMenu instanceof cn.nulladev.modularmagic.research.ResearchMenu research && research.containerId==packet.container())research.apply(packet.revision(),packet.command());
        }));
        registrar.playToClient(Snapshot.TYPE, Snapshot.CODEC, (packet, context) -> context.enqueueWork(() -> {
            if (context.player().containerMenu instanceof WritingMenu menu && menu.containerId == packet.container())
                menu.receive(packet);
            else if(context.player().containerMenu instanceof cn.nulladev.modularmagic.research.ResearchMenu research && research.containerId==packet.container())research.receive(packet);
            else if(context.player().containerMenu instanceof cn.nulladev.modularmagic.crafting.EnchantingMenu enchanting&&enchanting.containerId==packet.container())enchanting.receive(packet);
        }));
    }
}
