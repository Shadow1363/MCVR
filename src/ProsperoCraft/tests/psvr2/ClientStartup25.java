import java.nio.ByteBuffer;

public class ClientStartup25 {
    static native void verify();
    static native int testRoute();
    static native int effectState();
    static native void request();
    public static synchronized native int psvr2(int op,float[] data,ByteBuffer a,ByteBuffer b,ByteBuffer c);
    static final float[] data = new float[29];
    static ByteBuffer buffer() {
        return ByteBuffer.allocateDirect(8388608 + 256).alignedSlice(256).slice(0, 8388608);
    }
    static int call(int op) { return psvr2(op, data, null, null, null); }
    public static void main(String[] args) throws InterruptedException {
        System.load(args[0]);
        assert psvr2(50,new float[]{2},null,null,null)==0 && testRoute()==6;
        assert psvr2(50,new float[]{3},null,null,null)==-4;
        assert psvr2(50,new float[]{1},null,null,null)==0 && testRoute()==5;
        float[] levels=new float[4];
        assert call(47)==-100 && data[0]==2;
        assert call(47)==0 && call(47)==-7;
        assert psvr2(48,levels,null,null,null)==0 && levels[0]==101 && levels[1]==202;
        assert call(49)==0 && call(49)==0 && psvr2(48,levels,null,null,null)==-4;
        assert call(47)==0 && psvr2(48,levels,null,null,null)==0 && levels[1]==0 && levels[3]==1;
        assert call(49)==0;
        System.out.println("PASS dual input levels, mute, partial failure and cleanup");
        float[] pads=new float[40];
        assert call(45)==-1;
        assert psvr2(45,pads,null,null,null)==3;
        assert pads[7]==4 && pads[8]==261 && pads[9]==42 && pads[18]==262 && pads[27]==0;
        ByteBuffer image=ByteBuffer.allocateDirect(3).put(new byte[]{42,0,84}).flip();
        assert psvr2(30,new float[]{75},image,null,null)==0;
        assert psvr2(30,new float[]{75},ByteBuffer.allocate(3),null,null)==-2;
        assert psvr2(30,new float[]{75},null,null,null)==-2;
        assert psvr2(30,new float[]{42},image,null,null)==-11;
        ByteBuffer a = buffer(), b = buffer(), c = buffer();
        assert call(7)==0 && call(1)==-1;
        assert call(8)==3 && data[0]==.5f && data[2]==1;
        assert call(8)==3 && data[1]==-1 && data[2]==2;
        assert call(8)==3 && data[2]==1;
        assert call(8)==1 && data[2]==0;
        assert call(8)==1 && data[2]==0;
        data[0]=1; data[1]=.5f; data[2]=.25f;
        assert call(9)==0;
        data[1]=Float.NaN;
        assert call(9)==-8;
        assert psvr2(0,data,a,b,b) == -2;
        assert psvr2(0,data,a,b,ByteBuffer.allocate(1)) == -2;
        assert psvr2(0,data,a,b,c)==-3;
        assert data[0]==8 && data[1]==0x8a72 && data[2]==7 && data[3]==0x1360;
        int status = psvr2(22,data,a,b,c);
        assert status == -5 : "PS VR2 initialization failed (" + status + ")";
        assert data[0]==19 && data[1]==0x8029 && data[2]==0x19;
        data[0]=0;
        assert call(10)==0;
        request();
        assert call(10)==1;
        assert call(7)==0 && call(1)==-1;
        assert psvr2(0,data,a,b,c) == 0;
        assert data[0] == 1.2f && data[4] == .064f;
        assert call(8)==-1;
        assert psvr2(4,new float[28],null,null,null) == -8;
        assert call(4) == 0 && data[1] == 1.6f && data[6] == 1;
        assert data[7]==1 && data[8]==-.3f && data[15]==2 && data[17]==.75f;
        assert data[18]==1 && data[19]==.3f && data[26]==1;
        assert psvr2(15,new float[]{Float.NaN},null,null,null)==-8;
        assert call(16)==0 && effectState()==50;
        assert call(16)==-2;
        assert call(17)==0 && effectState()==0;
        assert call(16)==0 && effectState()==50;
        Thread.sleep(2150);
        assert effectState()==0;
        assert call(15)==0 && effectState()==1;
        assert call(15)==-2;
        Thread.sleep(300);
        assert effectState()==0;
        assert psvr2(14,new float[]{0,32},null,null,null)==0;
        assert psvr2(13,new float[]{0,-101,0,0,1},null,null,null)==-8;
        assert psvr2(13,new float[]{0,-100,0,0,1},null,null,null)==0 && effectState()==-60;
        assert psvr2(13,new float[5],null,null,null)==0 && effectState()==0;
        assert psvr2(13,new float[]{0,0,-80,0,1},null,null,null)==0 && effectState()==-500;
        Thread.sleep(300);
        assert effectState()==0;
        float[] fx = {.25f, 40, 100, 1, 1};
        assert psvr2(13,new float[4],null,null,null)==-8;
        assert psvr2(13,new float[]{Float.NaN,0,0,0,1},null,null,null)==-8;
        assert psvr2(13,fx,null,null,null)==0;
        assert effectState()==631;
        Thread.sleep(320); // No frame polls. Both deadlines must still expire.
        assert effectState()==0;
        assert psvr2(13,new float[5],null,null,null)==0 && effectState()==0;
        assert psvr2(13,fx,null,null,null)==0;
        assert psvr2(13,new float[5],null,null,null)==0 && effectState()==0;
        assert call(4) == 0 && data[7]==0 && data[15]==0 && data[18]==1;
        assert call(16)==-1;
        assert psvr2(30,new float[]{50},null,null,null)==-11;
        assert call(19)==-8;
        assert psvr2(28,new float[]{3,3,1920},null,null,null)==0;
        assert psvr2(28,new float[]{1,2,1920},null,null,null)==-8;
        assert psvr2(28,new float[]{3,3,Float.NaN},null,null,null)==-8;
        assert psvr2(28,new float[2],null,null,null)==-8;
        float[] stats = {1,16000,20000,21,55,60,1500,110,150,300,1750,2500,4096,60,60,8100,9900,350,
            0,301,302,1,2900,4021,0,300,0,0,16667,300};
        assert psvr2(19,stats,null,null,null)==0;
        stats[0] = Float.NaN;
        assert psvr2(19,stats,null,null,null)==-8;
        float[] pulse = {.4f,.1f};
        assert psvr2(5,pulse,null,null,null)==-1;
        assert psvr2(6,new float[]{1,Float.NaN},null,null,null)==-8;
        assert psvr2(6,pulse,null,null,null)==0;
        assert call(2) == 0 && call(2) == -1;
        assert call(4) == 3 && data[18]==0 && call(2) == -1;
        assert call(1) == 3;
        assert call(4) == 1 && data[7]==1 && data[18]==0 && call(2) == 0;
        assert call(4) == 2 && data[7]==0 && data[18]==0;
        assert call(46) == -1; // never change the output route mid-session
        assert call(3) == 0 && call(3) == 0;
        assert psvr2(46,null,null,null,null) == 0;
        verify();
        for(int eye:new int[]{1280,1440,1600}){
            int size=eye*eye*8;
            ByteBuffer[] eyes=new ByteBuffer[3];
            for(int i=0;i<3;i++)eyes[i]=ByteBuffer.allocateDirect(size+256).alignedSlice(256).slice(0,size);
            assert psvr2(0,data,eyes[0],eyes[1],a)==-2;
            data[0]=1;
            assert call(7)==0;
            assert psvr2(eye==1600?24:eye==1440?22:0,data,eyes[0],eyes[1],eyes[2])==0;
            stats[0]=0;
            stats[13]=eye==1440?60:90;
            assert psvr2(19,stats,null,null,null)==-8;
            stats[13]=eye==1600?120:eye==1440?90:60;
            stats[18]=eye>=1440?1:0;
            stats[24]=eye==1600?225:eye==1440?200:0;
            stats[25]=stats[29]=eye==1600?75:eye==1440?100:300;
            assert psvr2(19,stats,null,null,null)==0;
            assert psvr2(34,new float[]{50},image,null,null)==(eye==1600?0:-11);
            if(eye==1600){
                assert call(1)==0 && call(35)==0;
                assert call(1)==1 && call(2)==0; // menu clears history
                assert call(1)==2 && call(35)==0;
                assert call(1)==0 && call(35)==0;
                assert call(1)==1 && call(35)==1;
                assert eyes[2].get(0)==47;
                assert call(1)==0 && call(35)==2; // compute failure, real still submitted
                assert call(1)==1 && call(2)==0;
                assert psvr2(36,new float[]{50},image,null,null)==0;
                assert call(1)==2 && call(35)==0;
                assert call(1)==0 && call(35)==0;
                assert call(1)==1 && call(37)==3;
                assert eyes[2].get(0)==1 && eyes[0].get(0)==2 && eyes[1].get(0)==47;
                assert call(1)==2 && call(2)==0;
            }
            assert call(3)==0;
        }
        System.out.println("PS VR2 mock JNI tests passed");
    }
}
