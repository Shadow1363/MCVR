package dev.mcvr.organize;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.io.IOException;
import static dev.mcvr.organize.SortSettings.*;

final class OrganizerScreen extends Screen {
    private final Screen parent;
    private Rule[] slots;
    private Armor armor;
    private Bag bag;
    private boolean merge, strongest;
    private int editing=-1;
    private String error="";

    OrganizerScreen(Screen parent) {
        super(Component.literal("Organiz Inventory"));
        this.parent=parent;
        apply(SortSettings.current());
    }
    private void apply(SortSettings prefs) {
        slots=prefs.slots().toArray(Rule[]::new);
        armor=prefs.armor();
        bag=prefs.bag();
        merge=prefs.merge();
        strongest=prefs.strongest();
    }
    // Six rows of choices plus Back must fit even in a quarter-screen viewport.
    private int step() { return Math.clamp((height-32)/7,13,23); }
    private int top() { return Math.max(1,(height-30-7*step())/2); }
    private Button button(String text,int x,int y,int w,Runnable click) {
        return addRenderableWidget(Button.builder(Component.literal(text),b->click.run()).bounds(x,y,w,step()-2).build());
    }
    private void save() {
        try {
            new SortSettings(java.util.List.of(slots),armor,bag,merge,strongest).save();
            onClose();
        } catch(IOException ex) {
            error="Could not save. Check storage and try again.";
        }
    }
    @Override public void onClose() {
        if (editing>=0) { editing=-1; rebuildWidgets(); }
        else minecraft.gui.setScreen(parent);
    }
    @Override protected void init() {
        int w=Math.min(354,width-12),x=(width-w)/2,y=top()+29,col=(w-8)/3,half=(w-4)/2;
        if (editing>=0) {
            for (Rule rule:Rule.values()) {
                int i=rule.ordinal();
                var b=button((slots[editing]==rule?"• ":"")+rule.label,x+i%3*(col+4),y+i/3*step(),col,()->{
                    slots[editing]=rule;
                    onClose();
                });
                if (rule==slots[editing]) setInitialFocus(b);
            }
            button("Back",x,y+6*step(),w,this::onClose);
            return;
        }
        for (int i=0;i<9;i++) {
            int slot=i;
            button((i+1)+"  "+slots[i].label,x+i%3*(col+4),y+i/3*step(),col,()->{editing=slot;rebuildWidgets();});
        }
        y+=3*step();
        button("Armor • "+armor.label,x,y,half,()->{armor=Armor.values()[(armor.ordinal()+1)%3]; rebuildWidgets();});
        button("Bag • "+bag.label,x+half+4,y,half,()->{bag=Bag.values()[(bag.ordinal()+1)%3]; rebuildWidgets();});
        button("Merge stacks • "+(merge?"On":"Off"),x,y+step(),half,()->{merge=!merge;rebuildWidgets();});
        button("Gear • "+(strongest?"Strongest":"First found"),x+half+4,y+step(),half,()->{strongest=!strongest;rebuildWidgets();});
        y+=3*step();
        button("Reset",x,y,col,()->{apply(SortSettings.defaults());rebuildWidgets();});
        button("Cancel",x+col+4,y,col,this::onClose);
        button("Save",x+2*(col+4),y,col,this::save);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        super.extractRenderState(g,mx,my,delta);
        int y=top();
        g.centeredText(font,editing<0?"Organiz Inventory":"Hotbar slot "+(editing+1),width/2,y,0xFFFFFFFF);
        g.centeredText(font,editing<0?"Choose a slot. Changes apply when you press Sort.":"Keep protects this slot. Auto fills it for you.",width/2,y+14,0xFFB1D8FF);
        if (editing<0) g.centeredText(font,error.isEmpty()?"Armor upgrades preserve elytra and skip curses.":error,width/2,y+29+5*step()+(step()-9)/2,error.isEmpty()?0xFFCCCCCC:0xFFFF8888);
    }
}
