package dev.couchcraft.profile;

import dev.couchcraft.CouchConfig;
import dev.couchcraft.skin.SkinFiles;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.util.Arrays;
import dev.couchcraft.context.Layouts;
import dev.couchcraft.input.Gamepads;
import dev.couchcraft.input.VoiceGain;
import dev.couchcraft.input.PadController;
import dev.couchcraft.input.SearchKeyboard;
import java.nio.file.Files;

public final class ConsoleChecks {
    public static void main(String[] args) throws Exception {
        var names = VoiceGain.profiles(java.util.List.of("PS5 system microphone (select DualSense in PS5 settings)"));
        assert names.size()==3 && VoiceGain.profiles(names).size()==3;
        assert VoiceGain.factor(null)==1 && VoiceGain.factor(names.get(1))==4;
        short[] sample = {0, 1, -1, 32767, -32768};
        assert VoiceGain.apply(sample, VoiceGain.factor(names.get(2)))==32768;
        assert Arrays.equals(sample, new short[]{0,16,-16,32767,-32768});
        System.out.println("PASS PS5 input profiles, silence and clipping");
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
        assert SearchKeyboard.hit(-1, 20) == -1 && SearchKeyboard.hit(200, 0) == -1;
        assert SearchKeyboard.hit(0, 100) == -1 && SearchKeyboard.hit(199, 99) == 43;
        for (int i=0; i<40; i++) assert SearchKeyboard.hit(i%10*20+10, i/10*20+10) == i;
        String query = "";
        for (int i : new int[]{37, 21, 14, 18, 35, 12}) query = SearchKeyboard.edit(query, i);
        assert query.equals("#stone");
        assert SearchKeyboard.edit(query, 41).equals("#ston");
        assert SearchKeyboard.edit(query, 42).isEmpty();
        assert SearchKeyboard.edit(query, 40).equals("#stone ");
        assert SearchKeyboard.edit("a".repeat(50), 10).length() == 50;
        assert SearchKeyboard.edit(query, 43).equals(query);
        assert SearchKeyboard.edit("", 37, true).equals("/");
        assert SearchKeyboard.edit("a".repeat(50), 10, true).length()==51;
        assert SearchKeyboard.edit("a".repeat(256), 10, true).length()==256;
        assert SearchKeyboard.edit("hello", 41, true).equals("hell");
        System.out.println("PASS creative keyboard hit testing, item tags, editing and length limits");
        checkSkinFiles();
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

    private static void checkSkinFiles() throws Exception {
        var dir = Files.createTempDirectory("mcvr-skin-test");
        try {
            for (int height : new int[]{32, 64, 48}) {
                var out = new ByteArrayOutputStream();
                ImageIO.write(new BufferedImage(64, height, BufferedImage.TYPE_INT_ARGB), "png", out);
                try {
                    var bytes = SkinFiles.read(new ByteArrayInputStream(out.toByteArray()));
                    assert height != 48;
                    SkinFiles.save(dir.resolve("guest_a.png"), bytes);
                    try (var stream = Files.newInputStream(SkinFiles.local(dir, "Guest_A"))) {
                        assert Arrays.equals(bytes, SkinFiles.read(stream));
                    }
                } catch (IOException e) {
                    if (height != 48) throw e;
                }
            }
            for (String bad : new String[]{"../test", "abc/def", "", "bad:name"}) {
                try { SkinFiles.local(dir, bad); throw new AssertionError(); }
                catch (IllegalArgumentException expected) {}
            }
            for (int size : new int[]{0, 12, 524289}) {
                try { SkinFiles.read(new ByteArrayInputStream(new byte[size])); throw new AssertionError(); }
                catch (IOException expected) {}
            }
            System.out.println("PASS named PNG, offline cache replacement, classic and legacy dimensions, invalid paths/data");
        } finally {
            Files.deleteIfExists(dir.resolve("guest_a.png"));
            Files.delete(dir);
        }
    }
}
