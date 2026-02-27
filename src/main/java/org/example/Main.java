package org.example;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public class Main {

    private static final int CHAR_BUF_SIZE = 4096 / 2;
    private static final Charset CHARSET = StandardCharsets.UTF_8;

    public static void main(String[] args) {
        if (args.length != 2) {
            System.out.println("Использование: java Main <rootDir> <substringToSearch>");
            System.out.println("Пример: java Main ./data \"ошибка\"");
            return;
        }

        File root = new File(args[0]);
        if (!root.isDirectory()) {
            System.out.println("Не директория: " + root.getAbsolutePath());
            return;
        }

        String substringToSearch = args[1];
        if (substringToSearch.isEmpty()) {
            System.out.println("Подстрока не может быть пустой");
            return;
        }
        if (substringToSearch.contains("\n") || substringToSearch.contains("\r")) {
            System.out.println("Подстрока не может содержать переносы строк");
            return;
        }

        try (Stream<Path> stream = Files.walk(root.toPath())) {
            stream.filter(Files::isRegularFile)
                    .forEach(path -> {
                        try {
                            searchInFile(path.toFile(), substringToSearch);
                        } catch (IOException e) {
                            System.out.println("Skip: " + path.toAbsolutePath() + " -> " + e.getMessage());
                        }
                    });
        } catch (IOException e) {
            System.out.println("I/O error: " + e.getMessage());
        }
    }

    private static void searchInFile(File file, String substringToSearch) throws IOException {
        char[] pattern = substringToSearch.toCharArray();

        char[] window = new char[pattern.length];
        int windowLength = 0;

        long line = 1;
        long posInLine = 0;

        boolean prevCR = false;

        char[] buffer = new char[CHAR_BUF_SIZE];

        try (Reader br = new BufferedReader(new InputStreamReader(Files.newInputStream(file.toPath()), CHARSET), CHAR_BUF_SIZE)) {
            int n;
            while ((n = br.read(buffer, 0, buffer.length)) != -1) {
                for (int i = 0; i < n; i++) {
                    char ch = buffer[i];

                    if (prevCR) {
                        prevCR = false;
                        if (ch == '\n') {
                            continue;
                        }
                    }

                    if (ch == '\r') {
                        line++;
                        posInLine = 0;
                        windowLength = 0;
                        prevCR = true;
                        continue;
                    }
                    if (ch == '\n') {
                        line++;
                        posInLine = 0;
                        windowLength = 0;
                        continue;
                    }

                    posInLine++;

                    int idx = (int) ((posInLine - 1) % pattern.length);
                    window[idx] = ch;
                    if (windowLength < pattern.length) {
                        windowLength++;
                    }

                    if (windowLength == pattern.length) {
                        if (matches(window, pattern, posInLine)) {
                            long startCol = posInLine - pattern.length + 1;
                            System.out.println(file.getAbsolutePath() + ":" + line + ":" + startCol);
                        }
                    }
                }
            }
        }
    }

    private static boolean matches(char[] window, char[] pattern, long posInLine) {
        long start = posInLine - window.length;
        for (int i = 0; i < window.length; i++) {
            int wIdx = (int) ((start + i) % window.length);
            if (window[wIdx] != pattern[i]) {
                return false;
            }
        }
        return true;
    }
}