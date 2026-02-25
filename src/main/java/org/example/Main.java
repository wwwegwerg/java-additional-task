package org.example;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class Main {

    private static final int CHAR_BUF_SIZE = 2048;
    private static final Charset CHARSET = StandardCharsets.UTF_8;

    public static void main(String[] args) {
        if (args.length != 2) {
            System.out.println("Использование: java Main <rootDir> <substring>");
            System.out.println("Пример: java Main ./data \"ошибка\"");
            return;
        }

        File root = new File(args[0]);
        if (!root.isDirectory()) {
            System.out.println("Не директория: " + root.getAbsolutePath());
            return;
        }

        String substring = args[1];
        if (substring.isEmpty()) {
            System.out.println("Подстрока не может быть пустой");
            return;
        }
        if (substring.indexOf('\n') >= 0 || substring.indexOf('\r') >= 0) {
            System.out.println("Подстрока не может содержать переносы строк");
            return;
        }

        try {
            scanRecursively(root, substring);
        } catch (IOException e) {
            System.out.println("I/O error: " + e.getMessage());
        }
    }

    private static void scanRecursively(File dir, String substring) throws IOException {
        File[] list = dir.listFiles();
        if (list == null) {
            return;
        }

        for (File x : list) {
            if (x.isDirectory()) {
                scanRecursively(x, substring);
            } else if (x.isFile()) {
                try {
                    searchInFile(x, substring);
                } catch (IOException e) {
                    System.out.println("Skip: " + x.getAbsolutePath() + " -> " + e.getMessage());
                }
            }
        }
    }

    private static void searchInFile(File file, String substring) throws IOException {
        char[] pattern = substring.toCharArray();

        char[] window = new char[pattern.length];
        int winLen = 0;

        long line = 1;
        long posInLine = 0;

        boolean prevCR = false;

        char[] buf = new char[CHAR_BUF_SIZE];

        try (Reader r = new BufferedReader(
                new InputStreamReader(Files.newInputStream(file.toPath()), CHARSET),
                CHAR_BUF_SIZE)) {

            int n;
            while ((n = r.read(buf, 0, buf.length)) != -1) {
                for (int i = 0; i < n; i++) {
                    char ch = buf[i];

                    if (prevCR) {
                        prevCR = false;
                        if (ch == '\n') {
                            continue;
                        }
                    }

                    if (ch == '\r') {
                        line++;
                        posInLine = 0;
                        winLen = 0;
                        prevCR = true;
                        continue;
                    }
                    if (ch == '\n') {
                        line++;
                        posInLine = 0;
                        winLen = 0;
                        continue;
                    }

                    posInLine++;

                    int idx = (int) ((posInLine - 1) % pattern.length);
                    window[idx] = ch;
                    if (winLen < pattern.length) {
                        winLen++;
                    }

                    if (winLen == pattern.length) {
                        if (matches(window, pattern, posInLine, pattern.length)) {
                            long startCol = posInLine - pattern.length + 1;
                            System.out.println(file.getAbsolutePath() + ":" + line + ":" + startCol);
                        }
                    }
                }
            }
        }
    }

    private static boolean matches(char[] window, char[] pattern, long posInLine, int m) {
        long start = posInLine - m;
        for (int i = 0; i < m; i++) {
            int wIdx = (int) ((start + i) % m);
            if (window[wIdx] != pattern[i]) {
                return false;
            }
        }
        return true;
    }
}