package service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;

public class FileManager {
    // FileManager
    public static final String DELIMITER = "|";
    private static final Path DATA_FOLDER = Paths.get("data");

    public static ArrayList<String> readAll(String fileName) {
        Path file = DATA_FOLDER.resolve(fileName);
        try {
            ArrayList<String> lines = new ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8));
            lines.removeIf(line -> line.trim().isEmpty());
            return lines;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file + ". Run HMS from its project folder.", e);
        }
    }

    // Save a complete replacement before touching the original file.
    public static boolean writeAll(String fileName, ArrayList<String> lines) {
        for (String line : lines) {
            if (line == null || line.contains("\n") || line.contains("\r")) return false;
        }
        Path temporary = null;
        try {
            Files.createDirectories(DATA_FOLDER);
            temporary = Files.createTempFile(DATA_FOLDER, "hms-", ".tmp");
            Files.write(temporary, lines, StandardCharsets.UTF_8);
            Path target = DATA_FOLDER.resolve(fileName);
            try {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            System.err.println("Could not save " + fileName + ": " + e.getMessage());
            return false;
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException e) {
                    System.err.println("Could not remove temporary file: " + temporary);
                }
            }
        }
    }

    // This handles ordinary write failures; keep a backup before running two app instances.
    public static boolean writePair(String firstFile, ArrayList<String> firstLines,
                                    String secondFile, ArrayList<String> secondLines) {
        ArrayList<String> original = readAll(firstFile);
        if (!writeAll(firstFile, firstLines)) return false;
        if (writeAll(secondFile, secondLines)) return true;
        if (!writeAll(firstFile, original)) {
            throw new IllegalStateException("Save and rollback failed. Restore the data backup.");
        }
        return false;
    }

    public static boolean append(String fileName, String line) {
        ArrayList<String> lines = readAll(fileName);
        lines.add(line);
        return writeAll(fileName, lines);
    }

    public static boolean update(String fileName, String id, String newLine) {
        ArrayList<String> lines = readAll(fileName);
        for (int i = 0; i < lines.size(); i++) {
            if (splitLine(lines.get(i))[0].equals(id)) {
                lines.set(i, newLine);
                return writeAll(fileName, lines);
            }
        }
        return false;
    }

    public static boolean delete(String fileName, String id) {
        ArrayList<String> lines = readAll(fileName);
        boolean found = lines.removeIf(line -> splitLine(line)[0].equals(id));
        return found && writeAll(fileName, lines);
    }

    public static String[] splitLine(String line) {
        return line.split("\\|", -1);
    }

    // Record IDs
    // Returns the next available ID for the given prefix.
    public static String nextID(String prefix, String fileName) {
        ArrayList<String> lines = FileManager.readAll(fileName);
        int highest = 0;

        for (int i = 0; i < lines.size(); i++) {
            String[] fields = FileManager.splitLine(lines.get(i));
            String id = fields[0];

            // only look at IDs that use this prefix
            if (id.startsWith(prefix)) {
                String numberPart = id.substring(prefix.length());

                if (Validator.isInteger(numberPart)) {
                    int number = Integer.parseInt(numberPart);
                    if (number > highest) {
                        highest = number;
                    }
                }
            }
        }

        return prefix + format(highest + 1);
    }

    // Adds leading zeros so the number is always 3 digits.
    private static String format(int number) {
        if (number < 10) {
            return "00" + number;
        } else if (number < 100) {
            return "0" + number;
        } else {
            return "" + number;
        }
    }
}
