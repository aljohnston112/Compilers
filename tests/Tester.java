import java.io.*;
import java.nio.file.*;

public class Tester {

    public static void main(String[] args)
            throws IOException, InterruptedException {
        String current_file = args[0];

        String targetName;
        if (current_file.startsWith("SubStringError")) {
            targetName = current_file.replace("SubStringError", "substring-error");
        } else if (current_file.startsWith("IOReadError")) {
            targetName = current_file.replace("IOReadError", "io-read-error");
        } else if (current_file.startsWith("IOWriteError")) {
            targetName = current_file.replace("IOWriteError", "io-write-error");
        } else {
            targetName = camelToSnake(current_file);
        }
        String[] command = {
                "make",
                "build_and_run",
                targetName
        };
        runCommand(command);
        String[] command2 = {
                "javac",
                "--class-path",
                "../lib",
                current_file + ".java"
        };
        runCommand(command2);

        String[] command3 = {"javap", "-v", "-l", "-c", "-s", "Main"};
        String o1 = captureCommandOutput(command3);

        targetName += ".jar";
        String[] command4 = {
                "javap",
                "-v",
                "-l",
                "-c",
                "-s",
                "-classpath",
                targetName,
                "Main"
        };
        String o2 = captureCommandOutput(command4);

        Path file1 = Files.createTempFile("diff1", ".txt");
        Path file2 = Files.createTempFile("diff2", ".txt");
        Files.write(file1, o1.getBytes());
        Files.write(file2, o2.getBytes());
        String[] command5 = {"diff", file1.toString(), file2.toString()};
        runCommand(command5);

        Files.delete(file1);
        Files.delete(file2);
    }

    public static void runCommand(String[] command)
            throws IOException, InterruptedException {
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        processBuilder.redirectErrorStream(true);
        processBuilder.start().waitFor();
    }

    public static String captureCommandOutput(String[] command)
            throws IOException {
        Process process = new ProcessBuilder(command).start();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))
        ) {
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
            return output.toString();
        }
    }

    public static String camelToSnake(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        StringBuilder result = new StringBuilder();
        result.append(Character.toLowerCase(input.charAt(0)));

        for (int i = 1; i < input.length(); i++) {
            char currentChar = input.charAt(i);
            if (Character.isUpperCase(currentChar)) {
                result.append('-')
                        .append(Character.toLowerCase(currentChar));
            } else {
                result.append(currentChar);
            }
        }

        return result.toString();
    }

}