package com.example.client;
import java.util.UUID;
public final class ClockTest {
 public static void main(String[] args){
    UUID a=UUID.randomUUID(),b=UUID.randomUUID();
    var clock=new EffectClock();
    clock.hit(a,"PlayerA","weak","Weakness",220,0);
    clock.tick(40);
    assert clock.lines.getFirst().text.equals("PlayerA  Weakness  ~9s");
    clock.hit(b,"PlayerB","weak","Weakness",220,40);
    clock.hit(a,"PlayerA","slow","Slowness",30,40);
    clock.hit(a,"PlayerA","weak","Weakness",220,60);
    assert clock.lines.size()==3 && clock.lines.getFirst().seconds==11;
    clock.tick(70);assert clock.lines.size()==2;
    clock.tick(260);assert clock.lines.size()==1&&clock.lines.getFirst().player.equals(a);
    clock.tick(280);assert clock.lines.isEmpty();
    clock.hit(a,"PlayerA","weak","Weakness",100,280);
    clock.hit(b,"PlayerB","slow","Slowness",100,280);
    clock.clear(a);assert clock.lines.size()==1&&clock.lines.getFirst().player.equals(b);
    clock.hit(a,"PlayerA","heal","Instant Health",0,300);assert clock.lines.size()==1;
    System.out.println("Timers, refresh, expiry, player isolation and removal passed");
 }
}
