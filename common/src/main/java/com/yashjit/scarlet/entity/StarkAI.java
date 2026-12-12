package com.yashjit.scarlet.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class StarkAI extends PathfinderMob {
    public enum Identity {
        JARVIS("jarvis",2,68,7,64), FRIDAY("friday",-12,68,6,128),
        EDITH("edith",12,78,3,256), DUM_E("dum_e",-15,68,-12,512),
        U("u",-9,68,-13,1024), ULTRON("ultron",-6,98,-5,2048);

        public final String id;
        public final int x,y,z,installed;
        Identity(String id,int x,int y,int z,int installed) {
            this.id=id; this.x=x; this.y=y; this.z=z; this.installed=installed;
        }
    }
    public final Identity identity;
    public StarkAI(EntityType<? extends StarkAI> type,Level world,Identity identity) {
        super(type,world);
        this.identity=identity;
    }
    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED,.24).add(Attributes.MAX_HEALTH,20);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(2,new RandomStrollGoal(this,.7,150) {
            @Override protected @Nullable Vec3 getPosition() {
                if (!hasHome()) return null;
                var home=getHomePosition();
                for (int i=0;i<6;i++) {
                    var p=home.offset(random.nextInt(5)-2,0,random.nextInt(5)-2);
                    double height=level().getBlockFloorHeight(p);
                    if (height<0 || height>.25 || !level().getBlockState(p.above()).isAir()) continue;
                    var at=Vec3.atBottomCenterOf(p).add(0,height,0);
                    if (level().noCollision(StarkAI.this,getDimensions(getPose()).makeBoundingBox(at))) return at;
                }
                return null;
            }
        });
        goalSelector.addGoal(3,new LookAtPlayerGoal(this,Player.class,6,.35F));
        goalSelector.addGoal(4,new RandomLookAroundGoal(this));
    }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide() && hasHome()) {
            var home=getHomePosition();
            if (outsideStation(position())) {
                getNavigation().stop();
                teleportTo(home.getX()+.5,home.getY()+Math.clamp(level().getBlockFloorHeight(home),0,1),home.getZ()+.5);
                setDeltaMovement(Vec3.ZERO);
                resetFallDistance();
            }
        }
    }
    private boolean outsideStation(Vec3 point) {
        var home=getHomePosition();
        double radius=identity==Identity.ULTRON ? 2.4 : 4.5;
        return Math.abs(point.x-home.getX()-.5)>radius || Math.abs(point.z-home.getZ()-.5)>radius
                || point.y<home.getY()-.25 || point.y>home.getY()+1.25;
    }
    public void settle(BlockPos station) {
        setHomeTo(station,3);
        setPersistenceRequired();
        setPermanentlyInvulnerable(true);
        setCustomName(getType().getDescription());
    }
    @Override public boolean canUsePortal(boolean ignorePassenger) { return false; }
    @Override public boolean canTeleport(Level from,Level to) { return from==to; }
    @Override public @Nullable Entity teleport(TeleportTransition transition) {
        if (hasHome()) {
            var target=PositionMoveRotation.calculateAbsolute(PositionMoveRotation.of(this),
                    PositionMoveRotation.of(transition),transition.relatives());
            if (level()!=transition.newLevel() || outsideStation(target.position())) return null;
        }
        return super.teleport(transition);
    }
    @Override public boolean canBeLeashed() { return false; }
    @Override public boolean startRiding(Entity vehicle,boolean force,boolean notify) { return false; }
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand) {
        if (hand!=InteractionHand.MAIN_HAND) return super.mobInteract(player,hand);
        if (player instanceof ServerPlayer serverPlayer) {
            getLookControl().setLookAt(player,35,30);
            serverPlayer.sendOverlayMessage(Component.translatable("mindspace.ai.speaks",getName(),
                    Component.translatable("mindspace.ai."+identity.id)));
        }
        return InteractionResult.SUCCESS;
    }
}
