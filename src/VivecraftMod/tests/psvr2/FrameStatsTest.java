package org.vivecraft.client_vr.provider.psvr2;

public class FrameStatsTest {
    public static void main(String[] args) {
        FrameStats stats = new FrameStats();
        long t = 1;
        for (int i=0;i<101;i++) assert stats.frame(false,t+=90_000_000L,0,0,0,0)==null;
        assert stats.frame(true,t+=10_000_000L,0,0,0,0)==null;
        for (int i=1;i<=300;i++) {
            stats.mirror(77_000);
            t += i<=280 ? 16_000_000L : 21_000_000L;
            float[] result=stats.frame(true,t,40_000,50_000,60_000,70_000);
            if (i<300) assert result==null;
            else {
                assert java.util.Arrays.equals(java.util.Arrays.copyOf(result,10),new float[]{1,16000,21000,20,40,50,60,70,77,300});
                assert result.length==30 && result[13]==60 && result[14]==0 && result[10]>=0 && result[10]<=result[11] && result[11]<=result[12];
                assert result[12]==(Runtime.getRuntime().maxMemory()>>20);
            }
        }
        for(int i=1;i<=300;i++) {
            float[] result=stats.frame(true,t+=16_666_667L,0,0,0,0);
            if(i==300) assert result[3]==0 && result[8]==0 && result[9]==0;
        }
        assert FrameStats.elapsedUs((1L<<36)-1000,500,36,2)==3;
        assert FrameStats.elapsedUs(1,1001,64,1)==1;
        stats.mode(90);
        assert stats.frame(false,t,0,0,0,0)==null;
        for(int i=1;i<=300;i++) {
            if(i%5==0) stats.gpu(i*10,200);
            float[] result=stats.frame(false,t+=i<=270?11_111_111L:11_111_112L,0,0,0,0);
            if(i==300) {
                assert result[3]==30 && result[13]==90 && result[14]==60;
                assert result[15]==1500 && result[16]==2850 && result[17]==200;
            }
        }
        // Every third TV update in tracked 90 Hz mode, with a fresh sample
        // window after a change. Lost tracking must immediately restore the TV.
        assert !stats.skipTV(true,true);
        assert stats.frame(false,t+=11_111_111L,0,0,0,0)==null;
        for(int i=1;i<=300;i++) {
            boolean skip=stats.skipTV(true,true);
            assert skip==(i%3!=0);
            if(!skip) { stats.acquire(300_000); stats.present(600_000); }
            stats.limit(1_000,120);
            stats.poll(2_000_000);
            stats.render(4_000_000);
            float[] report=stats.frame(false,t+=11_111_111L,0,0,0,0);
            if(i==300) assert java.util.Arrays.equals(java.util.Arrays.copyOfRange(report,18,30),
                new float[]{1,100,200,1,2000,4000,200,100,300,120,11111,100});
        }
        assert !stats.skipTV(true,false);
        assert !stats.skipTV(true,true);
        for(int i=0;i<5;i++) assert !stats.skipTV(false,true);
        stats.mode(120);
        assert !stats.skipTV(true,true);
        assert stats.frame(false,t,0,0,0,0)==null;
        for(int i=1;i<=300;i++) {
            assert stats.skipTV(true,true)==(i%4!=0);
            float[] row=stats.frame(false,t+=i<=250?8_333_333L:8_333_334L,0,0,0,0);
            if(i==300) assert row[3]==50 && row[13]==120 && row[24]==225;
        }
        assert !stats.skipTV(true,false) && !stats.skipTV(true,true);
        System.out.println("PASS native 120 Hz timing and 4:1 TV cadence");
        stats.mode(60);
        assert stats.rate()==60;
        for(int i=0;i<5;i++) assert !stats.skipTV(true,true);
        System.out.println("PASS TV cadence, restore on tracking loss, 60 Hz gating and per-stage times");
        stats.reset();
        assert stats.frame(false,t,0,0,0,0)==null;
        System.out.println("PASS timing boundaries, percentiles, mode changes and mirror counts");
    }
}
