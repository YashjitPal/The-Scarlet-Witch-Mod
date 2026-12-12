package com.yashjit.scarlet.client.magic;

import com.yashjit.scarlet.client.ScarletKeyMappings;
import com.yashjit.scarlet.network.MindspacePayload;
import com.yashjit.scarlet.platform.Services;
import com.yashjit.scarlet.player.Mindspace;
import com.yashjit.scarlet.player.Mindspace.Action;
import com.yashjit.scarlet.player.VisionForm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;

public final class MindspaceScreen extends Screen {
    public MindspaceScreen() { super(Component.translatable("mindspace.title")); }
    public static boolean open(Minecraft mc) {
        if (mc.player == null || mc.gui.screen() != null || mc.player.level().dimension() != Mindspace.LEVEL
                && VisionForm.worn(mc.player) == null) return false;
        mc.gui.setScreen(new MindspaceScreen());
        return true;
    }
    private boolean inside() { return minecraft.level != null && minecraft.level.dimension() == Mindspace.LEVEL; }
    private boolean blank() { return (Mindspace.cell(minecraft.player.getZ())/Mindspace.SPACING & 1) != 0; }

    @Override protected void init() {
        int x = width/2-111, y = height/2-85;
        boolean in = inside();
        key(x,y+28,70,"tower",Action.TOWER,!in || blank());
        key(x+75,y+28,72,"suburbs",null,false);
        key(x+152,y+28,70,"blank",Action.BLANK,!in || !blank());
        var mode = minecraft.gameMode.getPlayerMode();
        key(x,y+70,70,"creative",Action.CREATIVE,in && mode!=GameType.CREATIVE);
        key(x+75,y+70,72,"survival",Action.SURVIVAL,in && mode!=GameType.SURVIVAL);
        key(x+152,y+70,70,"adventure",Action.ADVENTURE,in && mode!=GameType.ADVENTURE);
        var floors = new Action[]{Action.LOBBY,Action.FLOOR_1,Action.FLOOR_2,Action.FLOOR_3};
        for (int i=0;i<4;i++) key(x+i*56,y+110,53,"floor"+i,floors[i],in && !blank());
        key(x,y+143,108,"home",Action.HOME,in);
        key(x+114,y+143,108,"return",Action.RETURN,in);
    }
    private void key(int x,int y,int w,String label,Action action,boolean enabled) {
        var button=addRenderableWidget(Button.builder(Component.translatable("mindspace."+label), b -> {
            if (action != null) Services.NETWORK.sendToServer(new MindspacePayload(action));
            onClose();
        }).bounds(x,y,w,18).build());
        button.active=enabled;
        if (action==null) button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("mindspace.suburbs_later")));
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean keyPressed(KeyEvent event) {
        if (ScarletKeyMappings.SHOWRUNNER.matches(event)) { onClose(); return true; }
        return super.keyPressed(event);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float partial) {
        int x=width/2-111,y=height/2-85;
        g.fill(x-8,y-17,x+230,y+170,0xF117232D);
        g.fill(x-8,y-17,x+230,y-15,0xFF8BE3E8);
        g.fill(x-7,y-15,x-5,y+170,0xFF456878);
        g.text(font,title,x,y-9,0xFFFFDE94,false);
        g.text(font,Component.translatable("mindspace.environment"),x,y+15,0xFFB5D5DD,false);
        g.text(font,Component.translatable("mindspace.mode"),x,y+57,0xFFB5D5DD,false);
        g.text(font,Component.translatable("mindspace.lift"),x,y+97,0xFFB5D5DD,false);
        super.extractRenderState(g,mouseX,mouseY,partial);
        if (inside()) {
            int layoutX=x+(blank() ? 152 : 0);
            g.fill(layoutX+3,y+44,layoutX+67,y+46,0xFF85DBE4);
            int modeX=switch(minecraft.gameMode.getPlayerMode()) {
                case CREATIVE -> x; case SURVIVAL -> x+75; case ADVENTURE -> x+152; default -> -1000;
            };
            g.fill(modeX+3,y+86,modeX+67,y+88,0xFF85DBE4);
        }
    }
}
