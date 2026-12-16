package com.example.client;
import java.util.HashSet;
public class ArcTest {
    public static void main(String[] args){
        for(int r=3;r<=240;r++){
            Arc a=new Arc(r);
            assert a.x[0]==0&&a.y[0]==-r;
            assert a.x[a.x.length/4]==r&&a.y[a.x.length/4]==0;
            HashSet<Integer> pixels=new HashSet<>();
            for(int i=0;i<a.x.length;i++){
                assert pixels.add(a.x[i]*1000+a.y[i]);
                int j=(i+1)%a.x.length;
                assert Math.abs(a.x[i]-a.x[j])<=1&&Math.abs(a.y[i]-a.y[j])<=1;
                assert Math.abs(Math.hypot(a.x[i],a.y[i])-r)<=.5;
            }
            int last=0;
            for(int n=10000;n>0;n--){
                int len=a.length(n/10000f);
                assert last<=len;
                last=len;
            }
            assert last==a.x.length&&a.length(0)==0;
        }
        System.out.println("Arc OK: clockwise, continuous, no duplicate inversions, full then hidden.");
    }
}
