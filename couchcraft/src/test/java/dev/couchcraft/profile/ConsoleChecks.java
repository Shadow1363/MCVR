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
        assert Gamepads.seat(0) == -1 && Gamepads.seat(5) == -1;
        assert Gamepads.seat(4) == 3 && Gamepads.seat(3) == 2;
        for (int width : new int[]{1280, 1920, 1921, 3840}) {
            for (int count : new int[]{3,4}) {
                var split = Layouts.compute(count, width, 1081, Layouts.TwoPlayer.SIDE_BY_SIDE);
                assert split.size() == count;
                assert split.getFirst().width() == (count == 3 ? width : (width - Layouts.dividerThickness(1081)) / 2);
                for (var view : split) {
                    assert view.x() >= 0 && view.y() >= 0 && view.width() > 0 && view.height() > 0;
                    assert view.x() + view.width() <= width && view.y() + view.height() <= 1081;
                    for (var other : split) if (view != other) {
                        assert view.x()+view.width() <= other.x() || other.x()+other.width() <= view.x()
                            || view.y()+view.height() <= other.y() || other.y()+other.height() <= view.y();
                    }
                }
            }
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
            assert Profiles.all().size() == 3;
            var third = Profiles.all().get(1);
            var fourth = Profiles.all().get(2);
            Profiles.markPlayed(third, "ps5-slot:3");
            Profiles.markPlayed(fourth, "ps5-slot:4");
            var player = Profiles.create("GuestA");
            var id = player.id();
            Profiles.markPlayed(player, "ps5-slot:2");
            Profiles.rename(player, "GuestB");
            Profiles.load(dir);
            var restored = Profiles.suggestFor("ps5-slot:2");
            assert restored.id().equals(id) && restored.name().equals("GuestB");
            assert Profiles.all().size() == 4;
            assert Profiles.suggestFor("ps5-slot:3").id().equals(third.id());
            assert Profiles.suggestFor("ps5-slot:4").id().equals(fourth.id());
            System.out.println("PASS console slots, viewport bounds, profile rename and disk reload");
        } finally {
            Files.deleteIfExists(dir.resolve("couchcraft-profiles.json"));
            Files.delete(dir);
        }
    }
}
