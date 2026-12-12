package com.yashjit.scarlet.player;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import java.util.Set;

public final class MindspaceCommands {
    private MindspaceCommands() {}
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("mindspace");
        for (var action : Mindspace.Action.values()) {
            root.then(Commands.literal(action.name().toLowerCase(java.util.Locale.ROOT))
                    .executes(c -> Mindspace.act(c.getSource().getPlayerOrException(),action) ? 1 : 0));
        }
        root.then(Commands.literal("tp").then(Commands.argument("pos",BlockPosArgument.blockPos()).executes(c -> {
            var p = c.getSource().getPlayerOrException();
            var at = Vec3.atBottomCenterOf(BlockPosArgument.getBlockPos(c,"pos"));
            if (!allowed(p,at)) return refused(p);
            return p.teleportTo(p.level(),at.x,at.y,at.z,Set.of(),p.getYRot(),p.getXRot(),true) ? 1 : 0;
        })));
        root.then(Commands.literal("setblock").then(Commands.argument("from",BlockPosArgument.blockPos())
                .then(Commands.argument("block",IdentifierArgument.id()).executes(c -> edit(c,false)))));
        root.then(Commands.literal("fill").then(Commands.argument("from",BlockPosArgument.blockPos())
                .then(Commands.argument("to",BlockPosArgument.blockPos())
                        .then(Commands.argument("block",IdentifierArgument.id()).executes(c -> edit(c,true))))));
        dispatcher.register(root);
    }
    private static boolean allowed(ServerPlayer p, Vec3 at) {
        if (p.level().dimension()!=Mindspace.LEVEL) return false;
        var r = MindspaceData.get(p).rooms.get(p.getUUID());
        return r!=null && r.origin().isPresent() && Mindspace.contains(r,at);
    }
    private static int refused(ServerPlayer p) {
        p.sendSystemMessage(Component.translatable("mindspace.command_bounds"));
        return 0;
    }
    private static int edit(CommandContext<CommandSourceStack> c, boolean fill) throws CommandSyntaxException {
        var p=c.getSource().getPlayerOrException();
        var start=BlockPosArgument.getBlockPos(c,"from");
        var box=BoundingBox.fromCorners(start,fill ? BlockPosArgument.getBlockPos(c,"to") : start);
        for (int x : new int[]{box.minX(),box.maxX()}) for (int z : new int[]{box.minZ(),box.maxZ()}) {
            if (!allowed(p,new Vec3(x+0.5,box.minY(),z+0.5)) || !allowed(p,new Vec3(x+0.5,box.maxY(),z+0.5))) return refused(p);
        }
        var block=BuiltInRegistries.BLOCK.getOptional(IdentifierArgument.getId(c,"block"));
        if (block.isEmpty() || block.get() instanceof GameMasterBlock || (long)box.getXSpan()*box.getYSpan()*box.getZSpan()>32768) return refused(p);
        int count=0;
        for (var pos : BlockPos.betweenClosed(box.minX(),box.minY(),box.minZ(),box.maxX(),box.maxY(),box.maxZ())) {
            if (p.level().setBlockAndUpdate(pos,block.get().defaultBlockState())) count++;
        }
        c.getSource().sendSuccess(() -> Component.translatable("commands.fill.success",box.getXSpan()*box.getYSpan()*box.getZSpan()),false);
        return count;
    }
}
