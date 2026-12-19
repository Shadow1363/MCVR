package org.vivecraft.client_vr.provider.psvr2;

/** Transform only Vivecraft's sampled room. The stream compositor retains the raw capture pose. */
final class QuestControls {
    private float c = 1, s, halfC = 1, halfS, tx, tz;
    private long downAt = -1, pointerAt;
    private boolean consumed, pending, stick;
    private Object screen;
    float u = .5f, v = .5f;

    boolean transform(float[] p, long now, boolean menu) {
        int buttons = (int)p[15];
        p[15] = buttons & 255;
        if ((buttons & 256) != 0) pending = true;
        if (p[7] == 1 && (buttons & SenseHand.MENU) != 0) {
            if (downAt == -1) downAt = now;
            if (!consumed && now - downAt >= 850_000_000L) pending = consumed = true;
        } else {
            downAt = -1;
            consumed = false;
        }
        boolean centered = false;
        if (pending) {
            // Horizontal projection of the head's local -Z ray.
            float fx = -2 * (p[3]*p[5] + p[6]*p[4]);
            float back = 1 - 2 * (p[3]*p[3] + p[4]*p[4]);
            if (fx*fx + back*back > .01f) {
                float x = menu ? 0 : c*p[0] + s*p[2] + tx;
                float z = menu ? 0 : c*p[2] - s*p[0] + tz;
                double yaw = Math.atan2(fx, back);
                c = (float)Math.cos(yaw);
                s = (float)Math.sin(yaw);
                halfC = (float)Math.cos(yaw / 2);
                halfS = (float)Math.sin(yaw / 2);
                tx = x - c*p[0] - s*p[2];
                tz = z - c*p[2] + s*p[0];
                pending = false;
                centered = true;
                screen = null;
                stick = false;
            }
        }
        rotate(p, 0);
        if (p[7] == 1) rotate(p, 8);
        if (p[18] == 1) rotate(p, 19);
        return centered;
    }

    private void rotate(float[] p, int i) {
        float x = p[i], z = p[i+2];
        p[i] = c*x + s*z + tx;
        p[i+2] = c*z - s*x + tz;
        float a = p[i+3], b = p[i+4], d = p[i+5], w = p[i+6];
        p[i+3] = halfC*a + halfS*d;
        p[i+4] = halfC*b + halfS*w;
        p[i+5] = halfC*d - halfS*a;
        p[i+6] = halfC*w - halfS*b;
    }

    void pointer(Object current, float rayX, float rayY, float dx, float dy, long now) {
        if (screen != current) {
            screen = current;
            u = v = .5f;
            stick = false;
            pointerAt = now;
        }
        float dt = Math.clamp((now - pointerAt) * 1e-9f, 0f, .05f);
        pointerAt = now;
        if (dx*dx + dy*dy > .001f) stick = true;
        if (stick) {
            u = Math.clamp(u + dx*dt*.65f, .001f, .999f);
            v = Math.clamp(v - dy*dt, .001f, .999f);
        } else if (rayX >= 0 && rayX <= 1 && rayY >= 0 && rayY <= 1) {
            u = rayX;
            v = rayY;
        }
    }
}
