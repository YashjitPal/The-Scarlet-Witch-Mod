package com.yashjit.scarlet.client.dev;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.entity.WanderingWitch;
import com.yashjit.scarlet.entity.CovenRitual;
import com.yashjit.scarlet.magic.*;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.registry.*;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.effect.MobEffects;

final class RoadShowcase {
    private static WanderingWitch actor;
    private static Zombie foe;
    private RoadShowcase() {}

    static void craftBlade(ServerPlayer player) {
        var input = net.minecraft.world.item.crafting.CraftingInput.of(1,3,java.util.List.of(
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.WITHER_ROSE), new ItemStack(Items.STICK)));
        var recipe = player.level().recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,input,player.level()).orElseThrow();
        var blade = recipe.value().assemble(input);
        require(blade.is(ScarletItems.THORN_BLADE.get()) && blade.is(net.minecraft.tags.ItemTags.SWORDS),"craftable sword");
        player.setItemInHand(InteractionHand.MAIN_HAND,blade);
    }

    static void strikeWithBlade(ServerPlayer player) {
        var level = player.level();
        var target = EntityTypes.COW.create(level,EntitySpawnReason.EVENT);
        target.setNoAi(true);
        target.snapTo(player.position().add(0,0,2),180,0);
        level.addFreshEntity(target);
        player.setYRot(0);
        player.setXRot(10);
        player.attack(target);
        require(target.getHealth()<target.getMaxHealth() && player.getMainHandItem().getDamageValue()>0,"blade melee and durability");
        target.damageCooldownTime=0;
        Services.PLAYER_DATA.setMagic(player,MagicState.DEFAULT);
        Magic.handleCast(player,true,Spell.GREEN_BIND.ordinal());
        require(target.hasEffect(MobEffects.SLOWNESS),"cast Green Bind while armed");
        target.discard();
        Scarlet.LOG.info("Thorn Blade verified: crafting, melee, durability and casting while drawn");
    }

    static void check(ServerPlayer p,RoadWitch witch) {
        if (actor!=null && actor.level()==p.level()) actor.discard();
        if (foe!=null && foe.level()==p.level()) foe.discard();
        var level=p.level();
        var focus=switch(witch) {
            case ALICE -> ScarletItems.WU_AMULET.get(); case JEN -> ScarletItems.KALE_VIAL.get();
            case LILIA -> ScarletItems.CALDERU_DECK.get(); case RIO -> ScarletItems.VIDAL_FLOWER.get();
        };
        p.setItemInHand(InteractionHand.OFF_HAND,focus.getDefaultInstance());
        p.setItemInHand(InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);
        require(RoadWitch.worn(p)==witch && Mastery.rank(p)==Mastery.MAX_RANK,"focus and mastery");
        foe=EntityTypes.HUSK.create(level,EntitySpawnReason.EVENT);
        foe.addTag("scarlet_road_study"); foe.setNoAi(true);
        foe.snapTo(p.position().add(0,0,4.5),180,0);
        level.addFreshEntity(foe);
        p.setYRot(0);p.setXRot(5);
        for (var spell:witch.wheel) {
            Services.PLAYER_DATA.setMagic(p,MagicState.DEFAULT);
            Magic.select(p,spell.ordinal());
            require(Magic.state(p).selectedSpell()==spell,"wheel "+spell);
            Magic.handleCast(p,true,spell.ordinal());
            require(Magic.state(p).readyAt(spell)>level.getGameTime(),"cast "+spell);
            foe.setHealth(foe.getMaxHealth()); foe.setInvulnerableTime(0);
        }
        for (var other:RoadWitch.values()) if (other!=witch)
            require(!WiccanSpells.permits(p,other.wheel.getFirst()),"foreign spell");
        for (var side:Direction.Plane.HORIZONTAL) level.setBlockAndUpdate(p.blockPosition().relative(side,2),
                Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.LIT,true));
        actor=ScarletEntities.WANDERING_WITCH.get().create(level,EntitySpawnReason.EVENT);
        actor.identify(witch); actor.setNoAi(true); actor.addTag("scarlet_road_study");
        actor.snapTo(p.position().add(0,0,1),180,0);level.addFreshEntity(actor);
        var offering=switch(witch) { case ALICE -> Items.COPPER_INGOT; case JEN -> Items.HONEY_BOTTLE;
            case LILIA -> Items.PAPER; case RIO -> Items.WITHER_ROSE; };
        p.setItemInHand(InteractionHand.MAIN_HAND,offering.getDefaultInstance());
        actor.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
        require(actor.recruited() && CovenRitual.allied(p,actor),"coven "+witch);
        p.setItemInHand(InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);
        actor.snapTo(p.position().add(0,0,4.6),180,0);
        actor.setYBodyRot(180);actor.setYHeadRot(180);
        foe.discard();
        foe=EntityTypes.HUSK.create(level,EntitySpawnReason.EVENT);
        foe.addTag("scarlet_road_study"); foe.setNoAi(true);
        foe.snapTo(p.position().add(-1.3,0,6.6),170,0);
        level.addFreshEntity(foe);
        foe.removeAllEffects();foe.setHealth(foe.getMaxHealth());foe.clearFire();
        switch(witch) {
            case ALICE -> {
                RoadMagic.cast(level,actor,Spell.WARDING_VERSE,actor);
                var arrow = new net.minecraft.world.entity.projectile.arrow.Arrow(level,foe,Items.ARROW.getDefaultInstance(),null);
                var hit = level.damageSources().arrow(arrow,foe);
                require(actor.hasEffect(MobEffects.ABSORPTION) && !actor.hurtServer(level,hit,3),"ward intercepts");
                require(actor.hurtServer(level,hit,3),"ward consumed");
            }
            case JEN -> {
                p.setHealth(9); RoadMagic.cast(level,actor,Spell.HEALING_DRAUGHT,p); require(p.getHealth()==18,"triage");
                RoadMagic.cast(level,actor,Spell.SLEEPING_MIST,foe);
                RoadMagic.cast(level,actor,Spell.CAUSTIC_SPLASH,foe);
                require(foe.hasEffect(MobEffects.WEAKNESS),"mist and splash");
            }
            case LILIA -> {
                RoadMagic.cast(level,actor,Spell.ACE_OF_SWORDS,foe);
                float first = foe.getMaxHealth()-foe.getHealth();
                foe.damageCooldownTime=0;
                RoadMagic.cast(level,actor,Spell.ACE_OF_SWORDS,foe);
                require(foe.getMaxHealth()-foe.getHealth()>first*2,"foreseen sword");
                RoadMagic.cast(level,actor,Spell.DEATH_REVERSED,actor);
                actor.hurtServer(level,level.damageSources().magic(),1000);require(actor.isAlive() && actor.getHealth()==8,"reprieve");}
            case RIO -> {
                actor.hurtServer(level,level.damageSources().mobAttack(foe),4);
                actor.setHealth(8);
                float before=foe.getHealth();
                boolean cast=RoadMagic.cast(level,actor,Spell.REAPING_TOUCH,foe);
                require(cast && before-foe.getHealth()>14 && actor.getHealth()==16,
                        "reap cast="+cast+" sight="+actor.hasLineOfSight(foe)+" enemy="+foe.getHealth()+"/"+before+
                                " rio="+actor.getHealth()+" immunity="+foe.getInvulnerableTime());
            }
        }
        Services.PLAYER_DATA.setMagic(p,MagicState.DEFAULT.withSelected(witch.wheel.getFirst().ordinal()));
        Scarlet.LOG.info("Road witch verified: {} (six player casts, affinity, recruitment and signature effect)",witch);
    }

    static void visual(ServerPlayer p,RoadWitch witch) {
        var spell=switch(witch) {case ALICE -> Spell.WARDING_VERSE; case JEN -> Spell.HEALING_DRAUGHT;
            case LILIA -> Spell.THREE_OF_PENTACLES;case RIO -> Spell.GREEN_BIND;};
        RoadMagic.cast(p.level(),actor,spell,witch==RoadWitch.RIO ? foe : actor);
    }

    static void engage(ServerPlayer player) {
        foe.removeAllEffects(); foe.damageCooldownTime=0; foe.clearFire();
        foe.setHealth(foe.getMaxHealth());
        actor.setNoAi(false);
        if (actor.identity()==RoadWitch.RIO) ((AgathaMagic.InnateMagic)(Object)actor).scarlet$setRemainingMagic(0);
        actor.setTarget(foe);
    }

    static void verifyCombat(ServerPlayer player,RoadWitch witch) {
        require(foe.getHealth()<foe.getMaxHealth(), "companion combat AI "+witch);
        Scarlet.LOG.info("Road companion combat verified: {}",witch);
    }

    static void harvest(ServerPlayer player) {
        var level = player.level();
        actor.setTarget(null);
        actor.setNoAi(true);
        actor.snapTo(player.position().add(0,0,4.6),180,0);
        actor.setYBodyRot(180);
        actor.setYHeadRot(180);
        var healthy = harvestTarget(player, 50, 4);
        var wounded = harvestTarget(player, 49, -4);
        try {
            actor.hurtServer(level,level.damageSources().mobAttack(healthy),1);
            RoadMagic.cast(level,actor,Spell.DEATHS_HARVEST,actor);
            require(healthy.getHealth()==32 && wounded.getHealth()==49, "Harvest spares bystanders");
            actor.hurtServer(level,level.damageSources().mobAttack(wounded),1);
            RoadMagic.cast(level,actor,Spell.DEATHS_HARVEST,actor);
            require(healthy.getHealth() == 32 && wounded.getHealth() == 17,
                    "Harvest at and below half health: "+healthy.getHealth()+", "+wounded.getHealth());
        } finally {
            healthy.discard();
            wounded.discard();
        }
    }

    private static LivingEntity harvestTarget(ServerPlayer player, float health, int offset) {
        var target = EntityTypes.COW.create(player.level(), EntitySpawnReason.EVENT);
        target.setNoAi(true);
        target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
        target.snapTo(actor.position().add(offset,0,0),0,0);
        player.level().addFreshEntity(target);
        target.setHealth(health);
        return target;
    }

    static WanderingWitch actorForPortrait(ServerPlayer player) {
        var subjects = player.level().getEntitiesOfClass(WanderingWitch.class, player.getBoundingBox().inflate(10),
                witch -> witch.isAlive() && witch.entityTags().contains("scarlet_road_study"));
        require(subjects.size() == 1, "summoned portrait subject");
        return subjects.getFirst();
    }

    static void portrait(ServerPlayer player, String form) {
        var subject = actorForPortrait(player);
        require(subject.identity() == RoadWitch.RIO && subject.rioForm().id.equals(form), "summoned Rio form " + form);
        subject.snapTo(player.position().add(0, 0, 4), 180, 0);
        subject.setYBodyRot(180);
        subject.setYHeadRot(180);
    }

    static void checkDeath(ServerPlayer p) {
        require(RoadWitch.NATURAL_VISITORS.equals(java.util.List.of(RoadWitch.ALICE, RoadWitch.JEN, RoadWitch.LILIA)),
                "natural visitor roster");
        var level = p.level();
        var previousFocus = p.getOffhandItem();
        var previousState = Magic.state(p);
        var previousCorruption = Services.PLAYER_DATA.corruption(p);
        var previousMode = p.gameMode();
        var previousHead = p.getItemBySlot(EquipmentSlot.HEAD);
        var npc = ScarletEntities.WANDERING_WITCH.get().create(level, EntitySpawnReason.EVENT);
        try {
            p.setItemSlot(EquipmentSlot.HEAD, ScarletItems.WICCAN_CROWN.get().getDefaultInstance());
            Services.PLAYER_DATA.setMagic(p, MagicState.DEFAULT);
            Magic.handleCast(p, true, Spell.DEMIURGE.ordinal());
            require(WiccanSpells.ascended(p), "Demiurge comparison");
            float demiurge = Magic.maxEnergy(p);
            p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            require(Magic.maxEnergy(p) == 490, "Rio rank X reserve");
            p.setGameMode(GameType.SURVIVAL);
            require(Magic.maxEnergy(p) == 400 && Magic.maxEnergy(p) > demiurge, "Rio rank I reserve");

            p.setItemInHand(InteractionHand.OFF_HAND, ScarletItems.AGATHA_BROOCH.get().getDefaultInstance());
            Services.PLAYER_DATA.setCorruption(p, previousCorruption.withOpened());
            Services.PLAYER_DATA.setMagic(p, MagicState.DEFAULT);
            p.getOffhandItem().set(ScarletDataComponents.SIPHON_CHARGE.get(), 65);
            p.removeAllEffects();
            p.setYRot(0);
            p.setXRot(0);
            npc.setNoAi(true);
            npc.identify(RoadWitch.RIO);
            npc.snapTo(p.position().add(0, 0, 3), 180, 0);
            level.addFreshEntity(npc);
            verifyImmune(p, npc);
            npc.discard();
            var visitor = com.yashjit.scarlet.entity.WanderingCoven.visitRio(level,p);
            require(visitor!=null && visitor.identity()==RoadWitch.RIO && visitor.getTarget()==null
                    && com.yashjit.scarlet.entity.WanderingCoven.visitRio(level,p)==null, "solitary Rio encounter");
            visitor.discard();
            CovenShowcase.withGuest(p, "RoadGuest", guest -> {
                guest.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
                guest.setGameMode(GameType.SURVIVAL);
                guest.snapTo(p.position().add(0, 0, 3), 180, 0);
                var flower = ScarletItems.VIDAL_FLOWER.get().getDefaultInstance();
                flower.set(ScarletDataComponents.MASTERY.get(), 240);
                guest.setItemInHand(InteractionHand.OFF_HAND, flower);
                com.yashjit.scarlet.player.RioForm.updateHealth(guest);
                require(guest.getMaxHealth()==60,"playable Rio vitality");
                guest.setHealth(58);
                verifyImmune(p, guest);
                var vial = ScarletItems.KALE_VIAL.get().getDefaultInstance();
                vial.set(ScarletDataComponents.MASTERY.get(), 120);
                guest.setItemInHand(InteractionHand.OFF_HAND, vial);
                com.yashjit.scarlet.player.RioForm.updateHealth(guest);
                require(guest.getMaxHealth()==20 && guest.getHealth()==20,"removing Rio vitality");
                guest.damageCooldownTime = 0;
                float before = guest.getHealth();
                p.hurtServer(level,level.damageSources().playerAttack(guest),1);
                Magic.handleCast(p, true, Spell.SIPHON.ordinal());
                Magic.tick(p);
                require(Magic.state(p).channeling(Spell.SIPHON) && guest.getHealth() < before
                        && Mastery.xp(vial) == 84 && Mastery.xp(p.getOffhandItem()) == 36, "ordinary siphon pulse");
                guest.setItemInHand(InteractionHand.OFF_HAND, flower);
                guest.damageCooldownTime = 0;
                before = guest.getHealth();
                Magic.tick(p);
                require(!Magic.state(p).channeling() && guest.getHealth() == before && Mastery.xp(flower) == 240
                        && Mastery.xp(p.getOffhandItem()) == 36, "flower ends an active siphon before its next pulse");
                checkSharedMastery(p,guest);
            });
            verifyRoadTheft(p);
            Scarlet.LOG.info("Rio verified: natural roster, reserve above Demiurge, player and NPC immunity, Darkhold and mid-siphon switch");
        } finally {
            if (!npc.isRemoved()) npc.discard();
            p.setGameMode(previousMode);
            p.setHealth(p.getMaxHealth());
            p.setItemInHand(InteractionHand.OFF_HAND, previousFocus);
            p.setItemSlot(EquipmentSlot.HEAD, previousHead);
            Services.PLAYER_DATA.setCorruption(p, previousCorruption);
            Services.PLAYER_DATA.setMagic(p, previousState);
        }
    }

    private static void verifyRoadTheft(ServerPlayer agatha) {
        var level=agatha.level();
        agatha.setItemInHand(InteractionHand.OFF_HAND,ScarletItems.AGATHA_BROOCH.get().getDefaultInstance());
        CovenShowcase.withGuest(agatha,"WitchGuest",guest -> {
            guest.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
            guest.setGameMode(GameType.SURVIVAL);
            guest.setItemInHand(InteractionHand.OFF_HAND,ScarletItems.KALE_VIAL.get().getDefaultInstance());
            guest.snapTo(agatha.position().add(0,0,3),180,0);
            stealFrom(agatha,guest);
            require(AgathaMagic.stolen(agatha,Spell.HEALING_DRAUGHT) && !AgathaMagic.stolen(agatha,Spell.MOONWATER),
                    "rank I player only grants known spells");
        });
        for (var witch : RoadWitch.NATURAL_VISITORS) {
            var npc=ScarletEntities.WANDERING_WITCH.get().create(level,EntitySpawnReason.EVENT);
            npc.identify(witch);
            npc.setNoAi(true);
            npc.snapTo(agatha.position().add(0,0,3),180,0);
            level.addFreshEntity(npc);
            stealFrom(agatha,npc);
            npc.discard();
            for (var spell:witch.wheel) require(WiccanSpells.permits(agatha,spell) && AgathaMagic.stolen(agatha,spell)
                    && AgathaMagic.wheel(agatha,true).contains(spell),"stolen "+spell);
        }
        require(!WiccanSpells.permits(agatha,Spell.THORN_KNIFE),"no stolen Death magic");
        Services.PLAYER_DATA.setMagic(agatha,MagicState.DEFAULT);
        agatha.setHealth(8);
        Magic.select(agatha,Spell.HEALING_DRAUGHT.ordinal());
        Magic.handleCast(agatha,true,Spell.HEALING_DRAUGHT.ordinal());
        require(agatha.getHealth()>8 && Magic.state(agatha).selectedSpell()==Spell.HEALING_DRAUGHT,"cast stolen Healing Draught");
        Scarlet.LOG.info("Verified Road theft: 18 distinct NPC spells, ranked player knowledge and cast from brooch");
    }

    private static void stealFrom(ServerPlayer agatha, LivingEntity victim) {
        agatha.setHealth(agatha.getMaxHealth());
        agatha.hurtServer(agatha.level(),agatha.level().damageSources().mobAttack(victim),1);
        agatha.setYRot(0);
        agatha.setXRot(0);
        victim.setHealth(1);
        victim.damageCooldownTime=0;
        Services.PLAYER_DATA.setMagic(agatha,MagicState.DEFAULT);
        Magic.handleCast(agatha,true,Spell.SIPHON.ordinal());
        Magic.tick(agatha);
        require(!victim.isAlive(),"lethal siphon on "+victim.getName().getString());
    }

    private static void checkSharedMastery(ServerPlayer host, ServerPlayer guest) {
        var flower = ScarletItems.VIDAL_FLOWER.get().getDefaultInstance();
        host.setItemInHand(InteractionHand.OFF_HAND,flower);
        flower.set(ScarletDataComponents.MASTERY.get(),108);
        var guestFlower = guest.getOffhandItem();
        int initial = Mastery.xp(guestFlower);
        var level = host.level();
        var cow = EntityTypes.COW.create(level,EntitySpawnReason.EVENT);
        cow.setNoAi(true);
        cow.snapTo(host.position().add(0,0,2),0,0);
        level.addFreshEntity(cow);
        Services.PLAYER_DATA.setMagic(host,MagicState.DEFAULT);
        Magic.handleCast(host,true,Spell.GREEN_BIND.ordinal());
        require(Magic.state(host).readyAt(Spell.GREEN_BIND)>level.getGameTime() && Mastery.xp(flower)==108,"cast without mastery");
        cow.hurtServer(level,level.damageSources().playerAttack(host),100);
        require(Mastery.rank(host)==2 && Mastery.xp(flower)==120 && Mastery.xp(guestFlower)==initial+12,"two flowers and animal death");
        var nether = level.getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        guest.teleportTo(nether,2,80,2,java.util.Set.of(),0,0,false);
        var zombie = EntityTypes.ZOMBIE.create(nether,EntitySpawnReason.EVENT);
        zombie.snapTo(guest.position(),0,0);
        nether.addFreshEntity(zombie);
        guest.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
        zombie.hurtServer(nether,nether.damageSources().playerAttack(guest),100);
        require(Mastery.xp(flower)==132 && Mastery.xp(guestFlower)==initial+12,"cross-dimensional kill by another character");
        var stray = EntityTypes.COW.create(nether,EntitySpawnReason.EVENT);
        stray.snapTo(guest.position(),0,0);
        nether.addFreshEntity(stray);
        stray.hurtServer(nether,nether.damageSources().fall(),100);
        require(Mastery.xp(flower)==132,"uncredited death");
        guest.teleportTo(level,host.getX()+1,host.getY(),host.getZ(),java.util.Set.of(),0,0,false);
        guest.hasChangedDimension();
        guest.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        guest.damageCooldownTime=0;
        boolean hit = guest.hurtServer(level,level.damageSources().playerAttack(host),100);
        require(guest.isDeadOrDying() && Mastery.xp(flower)==144,"player death counted once: hit="+hit
                +" health="+guest.getHealth()+" xp="+Mastery.xp(flower));
        Scarlet.LOG.info("Rio shared mastery verified: casting, two flowers, animal, cross-dimensional zombie, uncredited death and PvP");
    }

    static void checkDemiurge(ServerPlayer player) {
        var crown = player.getItemBySlot(EquipmentSlot.HEAD);
        long now = player.level().getGameTime();
        var spell = Spell.DEMIURGE;
        Services.PLAYER_DATA.setMagic(player, MagicState.DEFAULT);
        require(Magic.check(player, spell, now) == Magic.Refusal.LOCKED, "beginner crown");
        crown.set(ScarletDataComponents.MASTERY.get(), 4800);
        Magic.handleCast(player, true, spell.ordinal());
        var active = Magic.state(player);
        require(active.demiurgeUntil() == now + 1800 && WiccanSpells.unlocked(player, Spell.RUNIC_DOMAIN), "rank IX form");
        var json = com.mojang.serialization.JsonOps.INSTANCE;
        var saved = MagicState.CODEC.encodeStart(json, active).getOrThrow().getAsJsonObject();
        require(MagicState.CODEC.parse(json, saved).getOrThrow().demiurgeUntil() == now + 1800, "timed relog");
        saved.addProperty("demiurge_until", now);
        Services.PLAYER_DATA.setMagic(player, MagicState.CODEC.parse(json, saved).getOrThrow());
        Magic.tick(player);
        require(Magic.state(player).demiurgeUntil() == 0 && !WiccanSpells.permits(player, Spell.RUNIC_DOMAIN), "expiry");
        Services.PLAYER_DATA.setMagic(player, active);
        crown.set(ScarletDataComponents.MASTERY.get(), 6400);
        Magic.tick(player);
        var sustained = Magic.state(player);
        require(sustained.demiurgeUntil() == MagicState.SUSTAINED_DEMIURGE, "mastery promotion");
        var restored = MagicState.CODEC.parse(json, MagicState.CODEC.encodeStart(json, sustained).getOrThrow()).getOrThrow();
        Services.PLAYER_DATA.setMagic(player, restored);
        Magic.spend(player, 1000, now);
        Magic.tick(player);
        require(WiccanSpells.ascended(player) && Magic.check(player, spell, now) == Magic.Refusal.NONE, "sustained at zero energy");
        Magic.handleCast(player, true, spell.ordinal());
        require(!WiccanSpells.ascended(player) && Magic.check(player, spell, now) == Magic.Refusal.COOLDOWN, "manual dismissal");
        Services.PLAYER_DATA.setMagic(player, MagicState.DEFAULT);
        Magic.handleCast(player, true, spell.ordinal());
        require(Magic.state(player).demiurgeUntil() == MagicState.SUSTAINED_DEMIURGE, "rank X cast");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        Magic.tick(player);
        require(Magic.state(player).demiurgeUntil() == 0, "unequip");
        Scarlet.LOG.info("Demiurge verified: 90 seconds at IX, sustained at X, relog, expiry, voluntary dismissal and crown removal");
    }

    private static void verifyImmune(ServerPlayer agatha, LivingEntity rio) {
        var level = agatha.level();
        long now = level.getGameTime();
        agatha.setHealth(agatha.getMaxHealth());
        agatha.damageCooldownTime = 0;
        float start = agatha.getHealth();
        var source = ScarletDamageTypes.spell(level, ScarletDamageTypes.CHAOS_BOLT, agatha);
        if (rio instanceof WanderingWitch npc) {
            float hp = npc.getHealth();
            require(npc.getTarget()==null && !RoadMagic.cast(level,npc,Spell.THORN_KNIFE,agatha), "neutral Rio");
            require(!npc.hurtServer(level,source,1000) && npc.getHealth()==hp && npc.getTarget()==agatha, "NPC immunity and retaliation");
            require(!npc.hurtServer(level,level.damageSources().lava(),1000) && npc.getHealth()==hp, "environment immunity");
        }
        boolean cast = RoadMagic.cast(level, rio, Spell.THORN_KNIFE, agatha);
        require(cast && agatha.getHealth() == start - 14 && AgathaMagic.charge(agatha) == 65,
                "Death hits without charging Agatha: cast="+cast+" hp="+agatha.getHealth()+" start="+start
                        +" charge="+AgathaMagic.charge(agatha)+" pvp="+level.isPvpAllowed()+" sight="+rio.hasLineOfSight(agatha));
        Magic.spend(agatha, Magic.energy(agatha, now) - 30, now);
        require(rio.hurtServer(level, source, 2) == (rio instanceof ServerPlayer) && agatha.getHealth() == start - 14
                && Magic.energy(agatha, now) == 30, "ordinary damage without Darkhold leech");
        float before = rio.getHealth();
        Magic.handleCast(agatha, true, Spell.SIPHON.ordinal());
        require(!Magic.state(agatha).channeling() && AgathaMagic.charge(agatha) == 65
                && Magic.energy(agatha, now) == 30 && rio.getHealth() == before, "rejected siphon preserves charge and health");
    }

    private static void require(boolean result,String message) {
        if (!result) throw new IllegalStateException("Road witch check failed: "+message);
    }
}
