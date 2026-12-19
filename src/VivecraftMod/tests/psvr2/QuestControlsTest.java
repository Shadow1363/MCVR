package org.vivecraft.client_vr.provider.psvr2;

public class QuestControlsTest {
    private static float[] sample(int buttons) {
        float[] p = new float[29];
        p[0] = 2; p[1] = 1.6f; p[2] = 3;
        p[4] = p[6] = (float)Math.sqrt(.5);
        p[7] = p[18] = 1;
        p[8] = p[19] = 1.5f;
        p[10] = 3.3f; p[21] = 2.7f;
        p[12] = p[14] = p[23] = p[25] = p[4];
        p[15] = buttons;
        return p;
    }
    static boolean near(float a, float b) { return Math.abs(a-b) < .0001f; }
    public static void main(String[] args) {
        QuestControls q = new QuestControls();
        float[] p = sample(64);
        assert !q.transform(sample(64), 0, true);
        assert q.transform(p, 900000000, true);
        assert near(p[0],0) && near(p[2],0) && near(p[1],1.6f);
        assert near(p[4],0) && near(p[6],1) && near(p[25],1);
        assert near(p[8],-.3f) && near(p[19],.3f) && near(p[21],-.5f);
        assert !q.transform(sample(64), 1900000000L, true);
        p = sample(258);
        assert new QuestControls().transform(p, 0, false);
        assert p[15]==2 && near(p[0],2) && near(p[2],3);
        q.pointer(q, -1,-1,0,0,0);
        assert q.u==.5f && q.v==.5f;
        q.pointer(q, .2f,.3f,0,0,1);
        assert q.u==.2f && q.v==.3f;
        q.pointer(q,-1,-1,1,1,50000001);
        assert q.u>.2f && q.v<.3f;
        q.pointer(p,.7f,.9f,0,0,60000001);
        assert q.u==.7f && q.v==.9f;
        System.out.println("PASS Quest room transform, held Menu, system recenter, ray and stick fallback");
    }
}
