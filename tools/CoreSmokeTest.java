import com.underworld.mod.core.SaveCodec;
import com.underworld.mod.core.Simulation;
import java.util.Arrays;

/** Runs without Minecraft: simulates many days and checks that save/load is lossless. */
public class CoreSmokeTest {
    public static void main(String[] args) {
        for (long seed = 0; seed < 20; seed++) {
            Simulation a = Simulation.create(seed, 30);
            for (int i = 0; i < 1440 * 14; i++) a.step();
            byte[] saved = SaveCodec.save(a);
            Simulation b = SaveCodec.load(saved);
            check(Arrays.equals(saved, SaveCodec.save(b)), "round trip, seed " + seed);
            for (int i = 0; i < 1440 * 3; i++) { a.step(); b.step(); }
            check(Arrays.equals(SaveCodec.save(a), SaveCodec.save(b)), "reloaded city diverged, seed " + seed);
        }
        System.out.println("Core smoke test passed: 20 cities, 17 days each.");
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
