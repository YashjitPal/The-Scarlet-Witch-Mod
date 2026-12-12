package com.yashjit.scarlet.client.dev;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.magic.Spell;
import com.yashjit.scarlet.magic.Mastery;
import com.yashjit.scarlet.magic.MagicState;
import com.yashjit.scarlet.magic.Magic;
import com.yashjit.scarlet.magic.AgathaMagic;
import com.yashjit.scarlet.registry.ScarletDataComponents;
import com.yashjit.scarlet.registry.ScarletEntities;
import com.yashjit.scarlet.platform.Services;
import net.minecraft.world.entity.EntitySpawnReason;
import com.yashjit.scarlet.entity.*;
import com.yashjit.scarlet.magic.MindControl;
import com.yashjit.scarlet.magic.RoadWitch;
import com.yashjit.scarlet.registry.ScarletItems;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;

final class SalemShowcase {
    private static List<SalemWitch> coven;
    private static SalemWitch follower;
    private static List<SalemWitch> attackers;
    private static SalemWitch bystander;

    static void siphon(ServerPlayer player) {
        var level = player.level();
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.OFF_HAND, ScarletItems.AGATHA_BROOCH.get().getDefaultInstance());
        player.setHealth(8);
        player.setYRot(0);
        player.setXRot(0);
        attackers = new java.util.ArrayList<>();
        var brooch = player.getOffhandItem();
        brooch.set(ScarletDataComponents.SIPHON_CHARGE.get(),100);
        Services.PLAYER_DATA.setMagic(player,MagicState.DEFAULT);
        bystander = ScarletEntities.SALEM.get(SalemWitch.Member.OWL).get().create(level,EntitySpawnReason.EVENT);
        bystander.setNoAi(true);
        bystander.snapTo(player.position().add(0,0,2),180,0);
        level.addFreshEntity(bystander);
        Magic.handleCast(player,true,Spell.SIPHON.ordinal());
        check(!Magic.state(player).channeling() && AgathaMagic.charge(player)==100,"neutral cast preserves charge");
        for (var type : ScarletEntities.SALEM.values()) {
            var drained = type.get().create(level,EntitySpawnReason.EVENT);
            drained.setNoAi(true);
            double angle = attackers.size()*2*Math.PI/7;
            drained.snapTo(player.position().add(4*Math.sin(angle),0,4*Math.cos(angle)),180,0);
            drained.setYBodyRot(180);
            drained.setYHeadRot(180);
            drained.setHealth(12);
            level.addFreshEntity(drained);
            player.hurtServer(level,level.damageSources().mobAttack(drained),1);
            attackers.add(drained);
        }
        Magic.handleCast(player,true,Spell.SIPHON.ordinal());
        Magic.tick(player);
        for (var witch : attackers) check(((AgathaMagic.InnateMagic)(Object)witch).scarlet$remainingMagic()==144
                && witch.getHealth()==10, "simultaneous first pulse on "+witch.member);
        check(Mastery.xp(brooch)==7*36 && bystander.getHealth()==bystander.getMaxHealth(),"separate reserves and bystander");
        attackers.getFirst().snapTo(player.position().add(20,0,0),0,0);
        check(player.getHealth()>8,"siphon healing");
    }

    static void verifySiphon(ServerPlayer player) {
        var survivor = attackers.getFirst();
        check(survivor.getHealth()==10 && ((AgathaMagic.Ashen)(Object)survivor).scarlet$ashUntil()-player.level().getGameTime()>1100,
                "gray survivor after breaking one tether");
        check(attackers.stream().skip(1).noneMatch(Mob::isAlive) && Mastery.xp(player.getOffhandItem())==6*180+36
                && AgathaMagic.stolen(player,Spell.GLAMOUR),"independent depletion and theft");
        survivor.snapTo(player.position().add(0,0,3),0,0);
        Services.PLAYER_DATA.setMagic(player,MagicState.DEFAULT);
        Magic.handleCast(player,true,Spell.SIPHON.ordinal());
        check(!Magic.state(player).channeling(),"expired attacker cannot restart the drain");
        survivor.discard();
        bystander.discard();
        player.setGameMode(GameType.CREATIVE);
        Scarlet.LOG.info("Salem siphon verified: all seven, reserve transfer, healing, lethal depletion and Glamour theft");
    }

    static void eggs(ServerPlayer player) {
        var level = player.level();
        var ground = player.blockPosition().offset(0,-1,4);
        var area = new AABB(ground).inflate(2);
        int count = 0;
        for (var entry : ScarletItems.WITCH_EGGS) {
            var egg = entry.get();
            var id = BuiltInRegistries.ITEM.getKey(egg).getPath().replace("_spawn_egg","");
            var before = level.getEntitiesOfClass(Mob.class,area);
            var hit = new BlockHitResult(Vec3.atBottomCenterOf(ground.above()), Direction.UP, ground, false);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(egg));
            egg.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            var spawned = level.getEntitiesOfClass(Mob.class,area,w -> !before.contains(w));
            check(spawned.size()==1, "egg "+id);
            var mob = spawned.getFirst();
            if (mob instanceof SalemWitch salem) check(id.equals("salem_"+salem.member.id) && mob.typeHolder().is(MindControl.RESISTS),id);
            else check(mob instanceof WanderingWitch road && road.identity()==RoadWitch.byId(id),id);
            mob.discard();
            count++;
        }
        check(count==12,"egg roster");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    static void encounter(ServerPlayer player) {
        var center = player.blockPosition().offset(0,0,6);
        coven = SalemCoven.spawn(player.level(),center);
        check(coven.size()==7 && coven.stream().map(w -> w.member).distinct().count()==7,"natural roster");
        var leader = coven.getFirst();
        check(coven.stream().allMatch(w -> leader.coven().equals(w.coven()) && !w.canAttack(leader)),"coven identity");
        for (var w : coven) w.setNoAi(true);
        follower = coven.getLast();
        follower.snapTo(leader.position().add(12,0,0),0,0);
        follower.setNoAi(false);
    }

    static void verifyRegroup(ServerPlayer player) {
        check(follower.distanceToSqr(coven.getFirst()) < 70,"regroup: "+follower.distanceToSqr(coven.getFirst()));
        for (int i=0;i<coven.size();i++) {
            var w=coven.get(i);
            w.setNoAi(true);
            w.snapTo(player.position().add((i-3)*1.1,0,6+Math.abs(i-3)*0.28),180,0);
            w.setYHeadRot(180);
            w.setYBodyRot(180);
        }
    }

    static void release(ServerPlayer player) {
        player.setGameMode(GameType.SURVIVAL);
        player.setHealth(player.getMaxHealth());
        for (var witch : coven) witch.setNoAi(false);
    }
    static void verifyHunt(ServerPlayer player) {
        check(player.getHealth()<player.getMaxHealth() && coven.stream().anyMatch(w -> w.getTarget()==player),"hostile hunt");
        coven.forEach(Mob::discard);
        player.setGameMode(GameType.CREATIVE);
        Scarlet.LOG.info("Salem Seven verified: 12 eggs, seven identities, possession resistance, regrouping and hostile attack");
    }
    private static void check(boolean passed,String check) {
        if (!passed) throw new IllegalStateException("Salem check failed: "+check);
    }
}
