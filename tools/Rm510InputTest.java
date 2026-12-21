package com.example.myapplication;

public class Rm510InputTest {
    public static void main(String[] args) {
        Rm510Input input = new Rm510Input();
        byte[] p = {2,14,0,0, 0,4, 1,4, -1,3, 0,0, 0,8, -1,-1, 1,-128};
        input.accept(new byte[17],1);
        input.accept(new byte[18],2);
        Rm510Input invalid = new Rm510Input();
        invalid.accept(java.util.Arrays.copyOf(p,19),2);
        byte[] wrong = p.clone();
        wrong[1]=0;
        invalid.accept(wrong,2);
        assert !invalid.read(3,1).live;
        assert !input.read(3,1).live;
        input.accept(p,4);
        p[4]=10;
        p[16]=p[17]=0;
        input.accept(p,5);
        var v=input.read(6,1);
        assert java.util.Arrays.equals(v.raw,new int[]{1034,1025,1023,0,2048,65535});
        assert v.deflection(2)==1f/660 && v.deflection(-2)==-1f/660;
        assert v.deflection(6)==1f && v.deflection(-4)==1f;
        assert v.pressed==0 && v.seen==0x8001;
        assert input.read(1005,1).deflection(6)==0;
        assert v.live && v.status.contains("USB 4") && v.status.contains("RM510 2");
        assert v.details.contains("B0 B15") && v.details.contains("65535");
        assert v.details.replaceAll(" +"," ").contains("A0 1034 1024 1034 10");
        assert !input.read(1005,1).live && !input.read(7,-2).live;
        input.reset();
        assert !input.read(8,1).live && !input.read(8,1).details.contains("B15");
        input.accept(p,10);
        input.selectTest(1,11,1);
        p[16]=4;
        input.accept(p,12);
        p[16]=0;
        p[2]=1;
        input.accept(p,13);
        input.accept(new byte[8],14);
        input.androidButton(102,310,true);
        input.androidButton(102,310,false);
        String report=input.testReport().replaceAll(" +"," ");
        assert report.contains("C1 2 0004 0000 0001 1 102/310 ↓↑") : report;
        input.selectTest(5,15,1);
        p[17]=(byte)128;
        input.accept(p,16);
        assert input.testReport().replaceAll(" +"," ").contains("C 1 8000 8000");
        input.selectTest(-1,17,1);
        String frozen=input.testReport();
        input.accept(p,18);
        assert frozen.equals(input.testReport());
        input.reset();
        assert !input.testReport().contains("102/310");
        Rm510Input.Guide g = new Rm510Input.Guide();
        int[] a = {1024,1024,1024,1024,1024,1024};
        long t=0;
        for (int i=0; i<4; i++) g.sample(a,t+=100);
        a[0]=a[1]=1684;
        g.sample(a,t+=100);
        assert g.prompt().contains("нескольким");
        a[0]=a[1]=1024;
        for (int i=0; i<4; i++) g.sample(a,t+=100);
        a[0]=1684;
        g.sample(a,t+=100);
        g.sample(a,t+=500);
        assert g.prompt().startsWith("1/6");
        a[0]=1024;
        for (int i=0; i<4; i++) g.sample(a,t+=100);
        for (int k=0;k<6;k++) {
            if (k==1) {
                a[5]=364;
                g.sample(a,t+=100);
                assert g.prompt().contains("уже определена");
                a[5]=1024;
                for (int i=0; i<4; i++) g.sample(a,t+=100);
            }
            a[5-k]=k%2==0?364:1684;
            for (int i=0; i<4; i++) g.sample(a,t+=100);
            assert g.mapping()==null;
            a[5-k]=1024;
            for (int i=0; i<4; i++) g.sample(a,t+=100);
        }
        assert g.mapping().contains("Левый стик вправо  →  A5 (−)");
        assert g.mapping().contains("Правое колесо вправо  →  A0 (+)");
    }
}
