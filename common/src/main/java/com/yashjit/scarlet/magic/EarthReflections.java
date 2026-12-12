package com.yashjit.scarlet.magic;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.yashjit.scarlet.crown.CrownItem;
import com.yashjit.scarlet.entity.WanderingWitch;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.phys.Vec3;

final class EarthReflections {
    static final String TAG="scarlet.earth_reflection";
    private static final String WANDA="scarlet.earth_wanda";
    private static final Map<String,ResolvableProfile> SKINS=new HashMap<>();
    private EarthReflections() {}

    private static List<Mannequin> mirrors(ServerLevel l,BlockPos b) {
        return l.getEntitiesOfClass(Mannequin.class,EarthChamber.bounds(b),m->m.entityTags().contains(TAG));
    }
    static void clear(ServerLevel l,BlockPos b) {
        for(var mirror:mirrors(l,b)) {
            EarthTrial.dust(l,mirror.getEyePosition(),0x624565,12); mirror.discard();
        }
    }
    private static ResolvableProfile skin(String path) {
        return SKINS.computeIfAbsent(path,id->{
            var spec=new JsonObject(); spec.addProperty("texture","scarlet:entity/"+id);
            return ResolvableProfile.CODEC.parse(JsonOps.INSTANCE,spec).getOrThrow();
        });
    }
    static void update(ServerLevel l,BlockPos b,List<ServerPlayer> players) {
        var mirrors=mirrors(l,b);
        Set<String> present=new HashSet<>();
        List<LivingEntity> coven=new ArrayList<>(players);
        coven.addAll(l.getEntitiesOfClass(WanderingWitch.class,EarthChamber.bounds(b),
                w->w.isAlive() && players.stream().anyMatch(w::companion)));
        for(var member:coven) {
            boolean billy=member instanceof ServerPlayer p && CrownItem.isWiccan(p);
            String key="scarlet.earth_owner."+member.getStringUUID();
            present.add(key);
            if(mirrors.stream().noneMatch(m->m.entityTags().contains(key))) {
                var profile=member instanceof ServerPlayer p ? billy?skin("earth/demiurge"):ResolvableProfile.createResolved(p.getGameProfile())
                        : skin(((WanderingWitch)member).identity()==null?"coven/teal_1":"road/"+((WanderingWitch)member).identity().id);
                spawn(l,b,key,profile,Component.translatable(billy?"earth.demiurge":"earth.double",member.getDisplayName()),present.size()-1,!billy);
            }
            if(billy && present.add(WANDA) && mirrors.stream().noneMatch(m->m.entityTags().contains(WANDA))) {
                spawn(l,b,WANDA,skin("earth/scarlet_witch"),Component.translatable("earth.wanda"),-1,false);
            }
        }
        for(var m:mirrors) {
            if(present.stream().noneMatch(k->m.entityTags().contains(k))) { m.discard(); continue; }
            var nearest=players.stream().min(Comparator.comparingDouble(m::distanceToSqr)).orElse(null);
            if(nearest!=null) {
                float yaw=(float)Math.toDegrees(Math.atan2(m.getX()-nearest.getX(),nearest.getZ()-m.getZ()));
                m.setYRot(yaw); m.setYBodyRot(yaw); m.setYHeadRot(yaw);
            }
            EarthTrial.dust(l,m.position().add(0,.9,0),m.entityTags().contains(WANDA)?0xb3324d:0x725392,4);
        }
    }
    private static void spawn(ServerLevel l,BlockPos b,String tag,ResolvableProfile skin,Component name,int index,boolean shroud) {
        var m=EntityTypes.MANNEQUIN.create(l,EntitySpawnReason.MOB_SUMMONED);
        if(m==null) return;
        int x=index<0?3:Math.floorMod(index,5)*3-6;
        int z=index<0?-2:-4+Math.floorMod(index/5,3)*2;
        m.snapTo(Vec3.atBottomCenterOf(b.offset(x,1,z)),0,0);
        m.setComponent(DataComponents.PROFILE,skin);
        if(shroud) {
            var robe=Items.LEATHER_CHESTPLATE.getDefaultInstance();
            robe.set(DataComponents.DYED_COLOR,new DyedItemColor(0x291b35));
            m.setItemSlot(EquipmentSlot.CHEST,robe);
        }
        m.setNoGravity(true); m.addTag(TAG); m.addTag(tag);
        m.setCustomName(name); m.setCustomNameVisible(true);
        l.addFreshEntity(m);
    }
    static void tug(ServerLevel l,BlockPos b,ServerPlayer p) {
        for(var m:mirrors(l,b)) if(m.entityTags().contains(WANDA)) {
            var delta=m.position().subtract(p.position()).multiply(1,0,1);
            if(delta.lengthSqr()>2) {
                var force=delta.normalize().scale(.12);
                p.push(force.x,0,force.z); p.syncVelocity=true;
                for(int i=1;i<=6;i++) EarthTrial.dust(l,p.position().add(delta.scale(i/7.0)).add(0,1,0),0xa43a54,1);
            }
            break;
        }
    }
}
