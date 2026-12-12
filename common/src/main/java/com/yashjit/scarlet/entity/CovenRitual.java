package com.yashjit.scarlet.entity;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.player.AgathaForm;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CandleBlock;

public final class CovenRitual {
    private record Invitation(UUID host, GlobalPos circle, long until) {}
    private static final WeakHashMap<ServerPlayer, Invitation> INVITES = new WeakHashMap<>();
    private CovenRitual() {}

    public static boolean sharesCoven(ServerPlayer visitor,UUID owner) {
        var data=CovenData.get(visitor.level());
        UUID leader=data.leader(visitor);
        return leader!=null && leader.equals(data.homes.containsKey(owner) ? owner : data.guests.get(owner));
    }

    public static boolean allied(Entity a, Entity b) {
        if (!(a.level() instanceof ServerLevel level) || b == null) return false;
        var data = CovenData.get(level);
        UUID id = data.leader(a);
        return id != null && id.equals(data.leader(b));
    }

    private static boolean caster(ServerPlayer p) {
        return com.yashjit.scarlet.magic.Magic.canCast(p);
    }

    private static boolean lit(ServerLevel level, BlockPos center) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            var state = level.getBlockState(center.relative(side, 2));
            if (!state.is(BlockTags.CANDLES) || !state.getValue(CandleBlock.LIT)) return false;
        }
        return true;
    }

    private static BlockPos circle(ServerPlayer p) {
        var pos = p.blockPosition();
        for (BlockPos test : BlockPos.betweenClosed(pos.offset(-1,0,-1), pos.offset(1,0,1))) {
            if (lit(p.level(), test)) return test.immutable();
        }
        return null;
    }

    static void recruit(ServerPlayer p, WanderingWitch witch, ItemStack offering) {
        if (!caster(p)) { tell(p, "focus"); return; }
        if (witch.getTarget() != null || !witch.isAlive()) { tell(p, "angry"); return; }
        var role = witch.specialty();
        if (!offering.is(role.offering)) {
            tell(p, "offering", witch.ritualName(), role.label(), role.offering.getDefaultInstance().getHoverName());
            return;
        }
        BlockPos center = circle(p);
        if (center == null || !witch.blockPosition().closerThan(center, 3.5)) { tell(p, "circle"); return; }
        var data = CovenData.get(p.level());
        UUID id = p.getUUID();
        if (data.guests.containsKey(id)) { tell(p, "leader_only"); return; }
        data.homes.computeIfAbsent(id, key -> new CovenData.Home(GlobalPos.of(p.level().dimension(), center),
                p.getGameProfile().name() + "'s Coven"));
        boolean following = data.follow(witch.getUUID(), id);
        witch.recruit(p, following, center);
        data.setDirty();
        offering.consume(1, p);
        tell(p, following ? "recruited" : "recruited_guard", witch.getName(), role.label());
    }

    static int tell(ServerPlayer p, String key, Object... args) {
        p.sendSystemMessage(Component.translatable("coven.scarlet." + key, args));
        return 0;
    }

    private static Component action(String key, String command) {
        return Component.translatable("coven.scarlet." + key).withStyle(s -> s.withColor(0xA6E5D6)
                .withUnderlined(true).withClickEvent(new ClickEvent.RunCommand(command)));
    }

    static void orders(ServerPlayer p, WanderingWitch witch) {
        if (!p.getUUID().equals(witch.patron())) { tell(p, "leader_only"); return; }
        var line = Component.empty().append(witch.getName()).append("  ");
        for (var order : WanderingWitch.Order.values()) {
            line.append(action(order.key(), "/coven " + order.key() + " " + witch.getUUID())).append("  ");
        }
        p.sendSystemMessage(line);
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("coven");
        for (var order : WanderingWitch.Order.values()) {
            root.then(Commands.literal(order.key()).then(Commands.argument("witch", UuidArgument.uuid()).executes(c -> {
                var p = c.getSource().getPlayerOrException();
                var e = p.level().getEntity(UuidArgument.getUuid(c,"witch"));
                if (!(e instanceof WanderingWitch w) || !w.isAlive() || !p.getUUID().equals(w.patron()) || p.distanceToSqr(w)>64)
                    return tell(p, "nearby");
                return w.order(p, order);
            })));
        }
        root.then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player()).executes(c ->
                invite(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c,"player")))));
        root.then(Commands.literal("accept").executes(c -> accept(c.getSource().getPlayerOrException())));
        root.then(Commands.literal("leave").executes(c -> {
            var p = c.getSource().getPlayerOrException();
            var data = CovenData.get(p.level());
            if (data.guests.remove(p.getUUID()) == null) return tell(p, "guest_only");
            data.setDirty();
            tell(p, "left");
            return 1;
        }));
        root.then(Commands.literal("name").then(Commands.argument("name",StringArgumentType.greedyString()).executes(c -> {
            var p = c.getSource().getPlayerOrException();
            var data = CovenData.get(p.level());
            var home = data.homes.get(p.getUUID());
            if (home == null) return tell(p, "found_first");
            String name = StringArgumentType.getString(c,"name").strip();
            if (name.isEmpty() || name.length()>40) return tell(p, "name_length");
            data.homes.put(p.getUUID(), new CovenData.Home(home.circle(), name));
            data.setDirty();
            tell(p, "named", name);
            return 1;
        })));
        dispatcher.register(root);
    }

    private static int invite(ServerPlayer host, ServerPlayer guest) {
        var data = CovenData.get(host.level());
        var home = data.homes.get(host.getUUID());
        if (home == null) return tell(host, "found_first");
        if (!caster(host)) return tell(host, "focus");
        if (data.leader(guest) != null || guest == host) return tell(host, "already");
        var center = circle(host);
        if (center == null || guest.level()!=host.level() || !guest.blockPosition().closerThan(center,4)
                || guest.isSpectator() || !guest.isAlive()) return tell(host, "circle");
        INVITES.put(guest, new Invitation(host.getUUID(), GlobalPos.of(host.level().dimension(),center),host.level().getGameTime()+600));
        guest.sendSystemMessage(Component.translatable("coven.scarlet.invitation", host.getDisplayName(), home.name())
                .append(" ").append(action("accept","/coven accept")));
        tell(host, "invited", guest.getDisplayName());
        return 1;
    }

    private static int accept(ServerPlayer guest) {
        var invite = INVITES.get(guest);
        var level = guest.level();
        if (invite == null || level.getGameTime() >= invite.until()) return tell(guest, "expired");
        var host = level.getServer().getPlayerList().getPlayer(invite.host());
        var center = invite.circle().pos();
        var data = CovenData.get(level);
        if (host == null || !host.isAlive() || !guest.isAlive() || host.isSpectator() || guest.isSpectator() || !caster(host)
                || host.level()!=level || invite.circle().dimension()!=level.dimension() || !lit(level,center)
                || !host.blockPosition().closerThan(center,4) || !guest.blockPosition().closerThan(center,4))
            return tell(guest,"circle");
        if (data.leader(guest)!=null || !data.homes.containsKey(host.getUUID())) return tell(guest,"already");
        data.guests.put(guest.getUUID(), host.getUUID());
        data.setDirty();
        INVITES.remove(guest);
        String name = data.homes.get(host.getUUID()).name();
        tell(guest,"joined",guest.getDisplayName(), name);
        tell(host,"joined",guest.getDisplayName(), name);
        return 1;
    }
}
