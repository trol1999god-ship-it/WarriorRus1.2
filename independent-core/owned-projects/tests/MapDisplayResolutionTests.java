import java.util.Arrays;
import org.rabochaya.projects.MapDisplayResolution;

public final class MapDisplayResolutionTests {
    private static int checks;
    private static void check(boolean passed) {
        if (!passed) throw new AssertionError("reference resolution assertion " + checks);
        checks++;
    }
    public static void main(String[] args) {
        double[] ratios = {.5, .75, 1, 1.5, 2, 3, 4, 6, 8};
        for (int mode = 0; mode < ratios.length; mode++) {
            check(MapDisplayResolution.ratio(mode) == ratios[mode]);
        }
        check(MapDisplayResolution.ratio(-1) == 1);
        check(MapDisplayResolution.ratio(9) == 1);
        float[] densities = {1, 1.499f, 1.5f, 1.999f, 2, 2.999f, 3, 3.999f, 4};
        int[] defaults = {2, 2, 2, 2, 3, 3, 4, 4, 5};
        int[][] available = {{4,3,2,1},{4,3,2,1},{5,4,3,2,1},{5,4,3,2,1},
                {6,5,4,3,2},{6,5,4,3,2},{7,6,5,4,3,2},{7,6,5,4,3,2},{8,7,6,5,4,3,2}};
        for (int index = 0; index < densities.length; index++) {
            check(MapDisplayResolution.defaultMode(densities[index]) == defaults[index]);
            check(Arrays.equals(MapDisplayResolution.availableModes(densities[index]), available[index]));
        }
        check(MapDisplayResolution.title(2, 2).equals("Высокий"));
        check(MapDisplayResolution.title(3, 2).equals("Очень высокий"));
        check(MapDisplayResolution.title(1, 4).equals("Очень низкий"));
        check(MapDisplayResolution.description(2, 3).equals("1:1.5, по умолчанию"));
        System.out.println("MapDisplayResolutionTests: " + checks + " assertions");
    }
}
