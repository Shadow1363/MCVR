import java.nio.ByteBuffer;

public class ClientStartup25 {
    static native void verify();
    public static synchronized native int psvr2(int op,float[] data,ByteBuffer a,ByteBuffer b,ByteBuffer c);
    static final float[] data = new float[7];
    static ByteBuffer buffer() {
        return ByteBuffer.allocateDirect(8388608 + 256).alignedSlice(256).slice(0, 8388608);
    }
    static int call(int op) { return psvr2(op, data, null, null, null); }
    public static void main(String[] args) {
        System.load(args[0]);
        ByteBuffer a = buffer(), b = buffer(), c = buffer();
        assert call(1) == -1;
        assert psvr2(0,data,a,b,b) == -2;
        assert psvr2(0,data,a,b,ByteBuffer.allocate(1)) == -2;
        assert psvr2(0,data,a,b,c) == -5;
        assert psvr2(0,data,a,b,c) == 0;
        assert data[0] == 1.2f && data[4] == .064f;
        assert call(1) == 0 && data[1] == 1.6f && data[6] == 1;
        assert call(1) == 0;
        assert call(2) == 0 && call(2) == -1;
        assert call(1) == 3 && call(2) == -1;
        assert call(1) == 3;
        assert call(1) == 1 && call(2) == 0;
        assert call(1) == 2;
        assert call(3) == 0 && call(3) == 0;
        verify();
        System.out.println("PS VR2 mock JNI tests passed");
    }
}
