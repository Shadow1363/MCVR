package dev.couchcraft.gui;

import dev.couchcraft.context.MinigameCatalog.Game;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MinigameSettingsScreen extends Screen {
    private final Screen parent;
    private final Game game;
    private final Consumer<int[]> apply;
    private final Map<String,int[]> choices;
    private int[] values;
    private int slot=1;
    private String status="";
    public static Path file(Game game,int slot) {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/mcvr-minigames/"+game.id()+"-"+slot+".json");
    }
    public MinigameSettingsScreen(Screen parent,Game game,int[] values,Consumer<int[]> apply) {
        super(Component.literal("Minigame settings"));
        this.parent=parent;this.game=game;this.values=values.clone();this.apply=apply;
        choices=new LinkedHashMap<>(game.presets());
        for (int n=1;n<=3;n++) {
            int[] saved=game.read(file(game,n));
            if (saved!=null) choices.put("Saved "+n,saved);
        }
    }
    private String preset() {
        for (var e:choices.entrySet()) if (Arrays.equals(values,e.getValue())) return e.getKey();
        return "Custom";
    }
    private void button(String text,int x,int y,int w,Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x,y,w,20).build());
    }
    private int top(){return height/2-((game.settings().size()+1)/2*24+104)/2;}
    @Override protected void init() {
        int w=Math.min(350,width-16),x=(width-w)/2,y=top()+16,half=(w-4)/2;
        button("Preset: "+preset(),x,y,w,()->{
            var keys=new ArrayList<>(choices.keySet());
            values=choices.get(keys.get((keys.indexOf(preset())+1)%keys.size())).clone();status="";rebuildWidgets();
        });
        y+=24;
        for(int n=0;n<game.settings().size();n++) {
            int idx=n;
            var option=game.settings().get(n);
            int at=option.values().indexOf(values[n]);
            button(option.label()+": "+option.labels().get(at),x+n%2*(half+4),y+n/2*24,half,()->{
                values[idx]=option.values().get((at+1)%option.values().size());status="";rebuildWidgets();
            });
        }
        y+=(game.settings().size()+1)/2*24;
        button("Save slot: "+slot,x,y,half,()->{slot=slot%3+1;rebuildWidgets();});
        button(choices.containsKey("Saved "+slot)?"Replace slot "+slot:"Save preset",x+half+4,y,half,()->{
            try {
                game.save(file(game,slot),values);
                choices.put("Saved "+slot,values.clone());status="Saved to slot "+slot;
            } catch(IOException ex){status="Could not save preset";}
            rebuildWidgets();
        });
        button("Apply",x,y+24,half,()->apply.accept(values.clone()));
        button("Cancel",x+half+4,y+24,half,this::onClose);
    }
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);
        g.centeredText(font,game.title()+" · Settings",width/2,top(),0xFFFFFFFF);
        g.centeredText(font,status,width/2,top()+90+(game.settings().size()+1)/2*24,0xFF93CFFF);
    }
}
