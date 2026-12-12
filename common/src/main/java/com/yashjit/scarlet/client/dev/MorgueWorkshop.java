package com.yashjit.scarlet.client.dev;

import com.yashjit.scarlet.Scarlet;
import com.yashjit.scarlet.magic.*;
import com.yashjit.scarlet.registry.*;
import com.yashjit.scarlet.platform.Services;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

final class MorgueWorkshop {
    private static BlockPos cabinet;
    static void checkCatalog(ServerPlayer p) {
        var params=new CreativeModeTab.ItemDisplayParameters(p.level().enabledFeatures(),false,p.registryAccess());
        for(var category:List.of(ScarletCreativeTabs.ROAD,ScarletCreativeTabs.MINDSPACE,ScarletCreativeTabs.COSTUMES)) {
            var tab=category.get();
            tab.buildContents(params);
            for(var stack:tab.getDisplayItems()) {
                var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
                var variant=stack.get(net.minecraft.core.component.DataComponents.PAINTING_VARIANT);
                var id=variant==null?item:variant.unwrapKey().orElseThrow().identifier();
                var key=net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,id);
                check(p.level().recipeAccess().byKey(key).isPresent(),"Missing crafting recipe for "+id);
            }
            Scarlet.LOG.info("Verified {} entries and recipes in {}",tab.getDisplayItems().size(),tab.getDisplayName().getString());
        }
        var tube=ScarletBlocks.GROW_TUBE.get().asItem().getDefaultInstance();
        var grid=CraftingInput.of(3,1,List.of(tube,tube,Items.COPPER_INGOT.getDefaultInstance()));
        var result=p.level().recipeAccess().getRecipeFor(RecipeType.CRAFTING,grid,p.level()).orElseThrow().value().assemble(grid);
        check(result.is(ScarletBlocks.RADIAL_LIGHT.get().asItem()),"Radial light recipe");
    }
    private static void use(ServerPlayer p,BlockPos pos) {
        p.level().getBlockState(pos).useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false));
    }
    private static void check(boolean value,String message) {
        if(!value) throw new IllegalStateException(message);
    }
    static void setup(ServerPlayer p) {
        var l=p.level().getServer().overworld();
        cabinet=l.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,new BlockPos(8,0,8)).above(3);
        for(var at:BlockPos.betweenClosed(cabinet.offset(-5,-1,-4),cabinet.offset(5,-1,8)))
            l.setBlockAndUpdate(at,ScarletBlocks.MORGUE_SLATE.get().defaultBlockState());
        p.teleportTo(l,cabinet.getX()+.5,cabinet.getY(),cabinet.getZ()+4.5,Set.of(),180,0,true);
        p.resetFallDistance(); Services.PLAYER_DATA.setTrialClothing(p,TrialClothing.NONE);
        var wool=Items.WOOL.white().getDefaultInstance(); var thread=Items.STRING.getDefaultInstance();
        var dye=net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("light_gray_dye"));
        var grid=CraftingInput.of(3,3,List.of(
                thread,ItemStack.EMPTY,thread,
                wool,dye.getDefaultInstance(),wool,
                wool,wool,wool));
        var gown=l.recipeAccess().getRecipeFor(RecipeType.CRAFTING,grid,l).orElseThrow().value().assemble(grid);
        p.setItemSlot(EquipmentSlot.CHEST,gown);
        check(TrialClothing.visibleOn(p)==TrialClothing.MORGUE,"Gown failed to craft or equip");
        var panel=ScarletBlocks.MORGUE_STEEL.get().asItem().getDefaultInstance();
        grid=CraftingInput.of(3,3,List.of(panel,panel,panel,panel,ScarletBlocks.EXAMINATION_TRAY.get().asItem().getDefaultInstance(),
                panel,panel,Items.PISTON.getDefaultInstance(),panel));
        var result=l.recipeAccess().getRecipeFor(RecipeType.CRAFTING,grid,l).orElseThrow().value().assemble(grid);
        check(result.is(ScarletBlocks.MORGUE_CABINET.get().asItem()),"Cabinet recipe");
        var tab=ScarletCreativeTabs.ROAD.get();
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(l.enabledFeatures(),false,l.registryAccess()));
        check(tab.contains(result),"Missing creative cabinet");
        for(int x=-2;x<=2;x++) for(int y=0;y<=2;y++)
            l.setBlockAndUpdate(cabinet.offset(x,y,0),ScarletBlocks.MORGUE_STEEL.get().defaultBlockState());
        l.setBlockAndUpdate(cabinet,MorgueCabinet.state(false,Direction.SOUTH,MorgueCabinet.CLOSED));
        l.setBlockAndUpdate(cabinet.south(),Blocks.STONE.defaultBlockState()); use(p,cabinet);
        check(l.getBlockState(cabinet).getValue(MorgueCabinet.SLIDE)==0,"Cabinet extended through stone");
        l.removeBlock(cabinet.south(),false); use(p,cabinet);
        var lamp=cabinet.above(2); l.setBlockAndUpdate(lamp,ScarletBlocks.GROW_TUBE.get().defaultBlockState());
        check(l.getBlockState(lamp).getLightEmission()==14,"Lamp initially dark");
        use(p,lamp); check(l.getBlockState(lamp).getLightEmission()==0,"Lamp switch");
        use(p,lamp);
    }
    static boolean deliveryVisible(net.minecraft.client.Minecraft client) {
        return client.level!=null && cabinet!=null && client.level.getBlockState(cabinet.south()).is(ScarletBlocks.MORGUE_CARRIER.get());
    }
    static void inspect(ServerPlayer p) {
        var s=p.level().getBlockState(cabinet.south());
        check(s.is(ScarletBlocks.MORGUE_CARRIER.get()) && s.getValue(MorgueCabinet.SLIDE)==MorgueCabinet.LOADED,"Missing delivery");
        p.teleportTo(p.level(),cabinet.getX()+2.5,cabinet.getY(),cabinet.getZ()+3.5,Set.of(),0,0,true);
    }
    static void faceCabinet(ServerPlayer p) {
        p.teleportTo(p.level(),cabinet.getX()+2.2,cabinet.getY(),cabinet.getZ()+3.5,Set.of(),151,15,true);
    }
    static void finish(ServerPlayer p) {
        use(p,cabinet.south()); check(p.level().getBlockState(cabinet.south()).getValue(MorgueCabinet.SLIDE)==MorgueCabinet.EMPTY,"Bag did not unzip");
        use(p,cabinet); check(p.level().isEmptyBlock(cabinet.south()),"Tray failed to retract");
        p.level().setBlockAndUpdate(cabinet,MorgueCabinet.state(false,Direction.SOUTH,MorgueCabinet.LOADED));
        p.level().setBlockAndUpdate(cabinet.south(),MorgueCabinet.state(true,Direction.SOUTH,MorgueCabinet.LOADED));
        p.level().destroyBlock(cabinet,true); check(p.level().isEmptyBlock(cabinet.south()),"Orphaned tray");
        Scarlet.LOG.info("Verified standalone cabinet, obstruction, unzip, retraction, cleanup, light and crafted gown");
    }
}
