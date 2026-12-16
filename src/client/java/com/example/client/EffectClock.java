package com.example.client;

import java.util.ArrayList;
import java.util.UUID;

/** Client tick deadlines, one line per player and effect. */
final class EffectClock {
    static final class Line {
        final UUID player;
        final String effect;
        String prefix, text;
        long until;
        int seconds=-1;
        Line(UUID player,String effect){this.player=player;this.effect=effect;}
        void refresh(long now){
            int left=(int)((until-now+19)/20);
            if(left!=seconds){seconds=left;text=prefix+left+"s";}
        }
    }
    final ArrayList<Line> lines=new ArrayList<>();
    void hit(UUID player,String name,String effect,String title,int ticks,long now){
        if(ticks<=0)return;
        Line line=null;
        for(Line l:lines)if(l.player.equals(player)&&l.effect.equals(effect)){line=l;break;}
        if(line==null){
            if(lines.size()==64)lines.remove(0);
            line=new Line(player,effect);lines.add(line);
        }
        line.until=now+ticks;line.prefix=name+"  "+title+"  ~";line.seconds=-1;line.refresh(now);
    }
    void clear(UUID player){lines.removeIf(l->l.player.equals(player));}
    void tick(long now){
        for(int i=lines.size()-1;i>=0;i--){
            Line l=lines.get(i);
            if(now>=l.until)lines.remove(i);else l.refresh(now);
        }
    }
}
