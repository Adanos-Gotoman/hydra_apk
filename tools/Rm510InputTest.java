package com.example.myapplication;

public class Rm510InputTest {
    public static void main(String[] args) {
        Rm510Input input = new Rm510Input();
        byte[] p = {2,14,0,0, 0,4, 1,4, -1,3, 0,0, 0,8, -1,-1, 1,-128};
        input.accept(new byte[17],1);
        input.accept(new byte[18],2);
        assert !input.read(3,1).live;
        input.accept(p,4);
        p[4]=10;
        p[16]=p[17]=0;
        input.accept(p,5);
        var v=input.read(6,1);
        assert v.live && v.status.contains("USB 4") && v.status.contains("RM510 2");
        assert v.details.contains("B0 B15") && v.details.contains("65535");
        assert v.details.replaceAll(" +"," ").contains("A0 1034 1024 1034 10");
        assert !input.read(1005,1).live && !input.read(7,-2).live;
        input.reset();
        assert !input.read(8,1).live && !input.read(8,1).details.contains("B15");
    }
}
