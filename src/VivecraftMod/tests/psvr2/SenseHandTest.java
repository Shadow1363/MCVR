package org.vivecraft.client_vr.provider.psvr2;

import static org.vivecraft.client_vr.provider.psvr2.SenseHand.*;

public class SenseHandTest {
    public static void main(String[] args) {
        float[] frame = new float[FRAME];
        SenseHand left = new SenseHand(0), right = new SenseHand(1);
        frame[7] = frame[18] = 1;
        frame[15] = GRIP;
        frame[16] = .9f;
        left.update(frame, true, 0, false);
        right.update(frame, true, 0, false);
        assert left.tracked && right.tracked && !left.down(GRIP) && left.x == 0;
        frame[15] = 0;
        frame[16] = .15f;
        left.update(frame, true, 0, false);
        assert left.x == 0;
        frame[15] = GRIP | SQUARE;
        frame[16] = 1;
        frame[17] = 1;
        frame[26] = TRIGGER | CROSS;
        frame[28] = -1;
        left.update(frame, true, 0, false);
        right.update(frame, true, 0, false);
        assert left.down(GRIP) && left.down(SQUARE) && !left.down(TRIGGER);
        assert right.down(TRIGGER) && right.down(CROSS) && !right.down(GRIP);
        assert Math.abs(left.x - .7071f) < .001 && left.x == left.y && right.y == -1;
        right.routeArrow(true);
        assert !right.down(TRIGGER);
        frame[26] = 0;
        right.update(frame, true, 0, false);
        frame[26] = TRIGGER;
        right.update(frame, true, 0, false);
        assert right.down(TRIGGER);
        right.routeArrow(false);
        right.update(frame, true, 0, false);
        assert !right.down(TRIGGER);
        right.update(frame, true, 1, false);
        assert !right.down(TRIGGER) && right.y == 0;
        frame[26] = 0;
        right.update(frame, true, 1, false);
        frame[26] = TRIGGER;
        right.update(frame, true, 1, false);
        assert right.down(TRIGGER);
        frame[18] = 0;
        right.update(frame, true, 1, false);
        assert !right.tracked && !right.down(TRIGGER) && right.y == 0 && left.down(GRIP);
        frame[18] = 1;
        right.update(frame, true, 1, false);
        assert !right.down(TRIGGER);
        left.update(frame, true, 0, true);
        assert !left.down(SQUARE) && left.x == 0;
        left.update(frame, false, 0, false);
        assert !left.tracked && !left.down(GRIP);
        System.out.println("Sense hand input tests passed");
    }
}
