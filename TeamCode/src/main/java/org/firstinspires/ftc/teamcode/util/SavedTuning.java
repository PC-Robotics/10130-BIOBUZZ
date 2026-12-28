package org.firstinspires.ftc.teamcode.util;

import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.Tuned;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Keeps the numbers in Tuned on the robot, even after it's switched off.
 *
 * Each number is saved along with what the code said at the time. If the code says something
 * different now, you must have changed it by hand, so we use yours and drop the saved one.
 */
public class SavedTuning {
    private static final File FILE = AppUtil.getInstance().getSettingsFile("cj_tuned.txt");
    private static final String CODE = ".code";

    // Tuned the way it's written in the code, before any saved number goes in
    private static final Map<String, String> IN_CODE = readTuned();

    /** Puts the saved numbers into Tuned. Returns how many there are. */
    public static int load() {
        Properties file = readFile();
        int count = 0;
        for (Field field : Tuned.class.getFields()) {
            String name = field.getName();
            String code = IN_CODE.get(name);
            boolean codeIsTheSame = code.equals(file.getProperty(name + CODE));

            if (codeIsTheSame && set(field, file.getProperty(name))) count++;
            else set(field, code);
        }
        return count;
    }

    /** Saves every number that isn't what the code says. False if it couldn't write the file. */
    public static boolean save() {
        Properties file = new Properties();
        for (Map.Entry<String, String> number : readTuned().entrySet()) {
            String code = IN_CODE.get(number.getKey());
            if (number.getValue().equals(code)) continue;
            file.setProperty(number.getKey(), number.getValue());
            file.setProperty(number.getKey() + CODE, code);
        }
        try (FileWriter writer = new FileWriter(FILE)) {
            file.store(writer, "Crown Joules 10130, tuned numbers");
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Back to the numbers in the code. */
    public static void forget() {
        FILE.delete();
        load();
    }

    /** Every tuned number, written like in Tuned, so you can copy it there as a backup. */
    public static String list() {
        StringBuilder list = new StringBuilder();
        for (Map.Entry<String, String> number : readTuned().entrySet()) {
            if (number.getValue().equals(IN_CODE.get(number.getKey()))) continue;
            String value = number.getValue().replace("[", "{").replace("]", "}");
            value = value.replaceAll("(\\.\\d{6})\\d+", "$1");    // 6 decimals are plenty
            list.append(number.getKey()).append(" = ").append(value).append(";\n");
        }
        return list.length() == 0 ? "nothing yet" : list.toString();
    }

    private static Properties readFile() {
        Properties file = new Properties();
        try (FileReader reader = new FileReader(FILE)) {
            file.load(reader);
        } catch (IOException e) {
            // Nothing saved yet
        }
        return file;
    }

    // ---------------------------------------- Tuned to text and back

    private static Map<String, String> readTuned() {
        Map<String, String> numbers = new LinkedHashMap<>();
        for (Field field : Tuned.class.getFields()) {
            try {
                numbers.put(field.getName(), toText(field.get(null)));
            } catch (IllegalAccessException e) {
                // Can't happen, they're all public
            }
        }
        return numbers;
    }

    private static boolean set(Field field, String text) {
        try {
            field.set(null, fromText(field.getType(), text));
            return true;
        } catch (Exception e) {
            return false;    // that line in the file is damaged
        }
    }

    private static String toText(Object value) {
        if (value instanceof double[]) return Arrays.toString((double[]) value);
        if (value instanceof double[][]) return Arrays.deepToString((double[][]) value);
        if (value instanceof Spot) {
            Spot spot = (Spot) value;
            return "new Spot(" + spot.x + ", " + spot.y + ", " + spot.heading + ")";
        }
        return value.toString();    // a number, or true / false
    }

    private static Object fromText(Class<?> type, String text) {
        if (type == boolean.class) return Boolean.valueOf(text);
        if (type == double.class) return Double.valueOf(text);
        if (type == double[].class) return toNumbers(text);
        if (type == Spot.class) {
            double[] n = toNumbers(text.replace("new Spot(", "").replace(")", ""));
            return new Spot(n[0], n[1], n[2]);
        }
        return toTable(text);
    }

    /** "[1.0, 2.0, 3.0]" */
    private static double[] toNumbers(String text) {
        String[] parts = text.replaceAll("[\\[\\] ]", "").split(",");
        double[] numbers = new double[parts.length];
        for (int i = 0; i < parts.length; i++) {
            numbers[i] = Double.parseDouble(parts[i]);
        }
        return numbers;
    }

    /** "[[1.0, 2.0], [3.0, 4.0]]" */
    private static double[][] toTable(String text) {
        if (text.equals("[]")) return new double[0][];
        String[] rows = text.split("], \\[");
        double[][] table = new double[rows.length][];
        for (int i = 0; i < rows.length; i++) {
            table[i] = toNumbers(rows[i]);
        }
        return table;
    }
}
