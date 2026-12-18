package dev.couchcraft.profile;

import dev.couchcraft.CouchConfig;
import dev.couchcraft.context.Layouts;
import dev.couchcraft.input.Gamepads;
import dev.couchcraft.input.PadController;
import java.nio.file.Files;

public final class ConsoleChecks {
    public static void main(String[] args) throws Exception {
        assert PadController.cursorPosition(480, 0, true) == 480;
        assert PadController.cursorPosition(480, 960, false) == 480;
        assert PadController.cursorPosition(480, 960, true) == 1440;
        assert Gamepads.seat(2) == 1 && Gamepads.seat(1) == 0;
        assert Gamepads.seat(0) == -1 && Gamepads.seat(3) == -1;
        for (int width : new int[]{1280, 1920, 1921, 3840}) {
            var views = Layouts.compute(2, width, 1080, CouchConfig.get().twoPlayerLayout());
            var left = views.getFirst();
            var right = views.getLast();
            assert views.size() == 2 && left.x() == 0 && left.height() == 1080;
            assert left.width() + Layouts.dividerThickness(1080) == right.x();
            assert right.x() + right.width() == width && right.height() == 1080;
            assert Layouts.compute(1, width, 1080, Layouts.TwoPlayer.STACKED).getFirst().width() == width;
        }
        var dir = Files.createTempDirectory("couch-test");
        try {
            Profiles.load(dir);
            assert Profiles.all().size() == 1;
            var player = Profiles.create("GuestA");
            var id = player.id();
            Profiles.markPlayed(player, "ps5-slot:2");
            Profiles.rename(player, "GuestB");
            Profiles.load(dir);
            var restored = Profiles.suggestFor("ps5-slot:2");
            assert restored.id().equals(id) && restored.name().equals("GuestB");
            assert Profiles.all().size() == 2;
            System.out.println("PASS console slots, viewport bounds, profile rename and disk reload");
        } finally {
            Files.deleteIfExists(dir.resolve("couchcraft-profiles.json"));
            Files.delete(dir);
        }
    }
}
