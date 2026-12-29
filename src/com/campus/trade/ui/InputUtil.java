package com.campus.trade.ui;

import java.util.InputMismatchException;
import java.util.Scanner;

/** 输入工具：前置校验，非法输入提示并重读 */
public final class InputUtil {
    private static final Scanner SC = new Scanner(System.in);
    private InputUtil() {}

    public static int readInt(String label, int min, int max) {
        while (true) {
            System.out.print("请输入" + label + "(" + min + "~" + max + ")：");
            if (!SC.hasNext()) { System.out.println("\n输入已结束，退出程序。再见！"); System.exit(0); }
            try {
                int v = SC.nextInt(); SC.nextLine();
                if (v < min || v > max) { System.out.println("  输入需在 " + min + "~" + max + " 之间"); continue; }
                return v;
            } catch (InputMismatchException e) {
                SC.nextLine(); System.out.println("  请输入整数");
            }
        }
    }

    public static String readLine(String label) {
        System.out.print(label);
        if (!SC.hasNextLine()) { System.out.println("\n输入已结束，退出程序。再见！"); System.exit(0); }
        return SC.nextLine().trim();
    }

    public static BigDecimalReader decimal() { return new BigDecimalReader(); }

    public static class BigDecimalReader {
        public java.math.BigDecimal read(String label) {
            while (true) {
                String s = readLine(label);
                try {
                    java.math.BigDecimal v = new java.math.BigDecimal(s);
                    if (v.compareTo(java.math.BigDecimal.ZERO) <= 0) { System.out.println("  必须大于 0"); continue; }
                    return v;
                } catch (NumberFormatException e) { System.out.println("  请输入数字"); }
            }
        }
    }
}
