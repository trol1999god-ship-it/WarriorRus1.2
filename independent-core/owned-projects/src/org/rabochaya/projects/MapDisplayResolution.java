package org.rabochaya.projects;

/** Display coefficients and density limits recovered from v26.1 ccc. */
public final class MapDisplayResolution {
    private static final double[] RATIOS = {.5, .75, 1, 1.5, 2, 3, 4, 6, 8};

    private MapDisplayResolution() {}

    public static double ratio(int mode) {
        return RATIOS[mode >= 0 && mode < RATIOS.length ? mode : 2];
    }

    public static int defaultMode(float density) {
        if (density >= 4) return 5;
        if (density >= 3) return 4;
        if (density >= 2) return 3;
        return 2;
    }

    public static int[] availableModes(float density) {
        int first = density >= 2 ? 2 : 1;
        int last = density >= 4 ? 8 : density >= 3 ? 7 : density >= 2 ? 6 : density >= 1.5f ? 5 : 4;
        int[] modes = new int[last - first + 1];
        for (int index = 0; index < modes.length; index++) modes[index] = last - index;
        return modes;
    }

    public static String title(float density, int mode) {
        double relative = density / ratio(mode);
        if (relative > 2) return "Очень высокий";
        if (relative >= 1.5) return "Высокий";
        if (relative < .66) return "Очень низкий";
        if (relative < 1) return "Низкий";
        return "Средний";
    }

    public static String description(float density, int mode) {
        String value = Double.toString(ratio(mode));
        if (value.endsWith(".0")) value = value.substring(0, value.length() - 2);
        return "1:" + value + (mode == defaultMode(density) ? ", по умолчанию" : "");
    }
}
