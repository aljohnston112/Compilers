import java.io.*;
import java.nio.file.*;

public class TestUtil {

    public static void runCommand(String[] command)
            throws IOException, InterruptedException {
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectInput(ProcessBuilder.Redirect.INHERIT);
        processBuilder.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        processBuilder.redirectErrorStream(true);
        processBuilder.start().waitFor();
    }

    public static String captureCommandOutput(String[] command)
            throws IOException {
        Process process = new ProcessBuilder(command).start();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()));
             BufferedReader errorReader = new BufferedReader(
                     new InputStreamReader(process.getErrorStream()))
        ) {
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }

            while ((line = errorReader.readLine()) != null) {
                output.append("ERROR: ").append(line).append("\n");
            }

            return output.toString();
        }
    }

    public static String camelToSnake(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        if (input.startsWith("SubStringError")) {
            return input.replace("SubStringError", "substring-error");
        } else if (input.startsWith("IOReadError")) {
            return input.replace("IOReadError", "io-read-error");
        } else if (input.startsWith("IOWriteError")) {
            return input.replace("IOWriteError", "io-write-error");
        } else if (input.equals("IO")) {
            return "io";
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
