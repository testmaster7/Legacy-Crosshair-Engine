package com.example.client;

import java.util.ArrayList;
import java.util.Comparator;

/** One display pixel across, clockwise starting at twelve o'clock. */
final class Arc {
    final int radius;
    final int[] x,y;
    private record Point(int x,int y) {
        double angle(){ double a=Math.atan2(x,-y);return a<0?a+2*Math.PI:a; }
    }
    Arc(int radius){
        this.radius=radius;
        ArrayList<Point> points=new ArrayList<>();
        for(int u=0;u<=radius;u++){
            int v=(int)Math.round(Math.sqrt(radius*radius-u*u));
            if(u>v)break;
            for(int i=-1;i<=1;i+=2)for(int j=-1;j<=1;j+=2){
                if(u==0&&i<0)continue;
                points.add(new Point(i*u,j*v));
                if(u!=v)points.add(new Point(j*v,i*u));
            }
        }
        points.sort(Comparator.comparingDouble(Point::angle));
        x=new int[points.size()];y=new int[x.length];
        for(int i=0;i<x.length;i++){x[i]=points.get(i).x;y[i]=points.get(i).y;}
    }
    int length(float remaining){
        if(remaining<=0)return 0;
        return Math.clamp((int)Math.ceil((1-remaining)*x.length),1,x.length);
    }
}
