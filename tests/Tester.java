import java.io.*;
import java.nio.file.*;

public class Tester {

    public static void main(String[] args)
            throws IOException, InterruptedException {
        String current_file = args[0];

        String targetName = TestUtil.camelToSnake(current_file);
        String[] command = {
                "make",
                "build_and_run",
                targetName
        };
        TestUtil.runCommand(command);
        String[] command2 = {
                "javac",
                "--class-path",
                "../lib:.",
                "-g",
                current_file + ".java"
        };
        TestUtil.runCommand(command2);


        File folder = new File(".");
        File[] classFiles = folder.listFiles(
                (dir, name) -> name.endsWith(".class")
        );

        targetName += ".jar";
        for (File file : classFiles) {
            String fileName = file.getName();
            String name = fileName.substring(0, fileName.length() - 6);
            String[] command3 = {"javap", "-v", "-l", "-c", "-s", "-classpath", "../lib:.", name};
            String o1 = TestUtil.captureCommandOutput(command3);

            String[] command4 = {
                    "javap",
                    "-v",
                    "-l",
                    "-c",
                    "-s",
                    "-classpath",
                    targetName,
                    name
            };
            String o2 = TestUtil.captureCommandOutput(command4);

            Path file1 = Files.createTempFile("diff1", ".txt");
            Path file2 = Files.createTempFile("diff2", ".txt");
            try {
                Files.write(file1, o1.getBytes());
                Files.write(file2, o2.getBytes());
                String[] command5 = {"diff", file1.toString(), file2.toString()};
                TestUtil.runCommand(command5);
            } finally {
                Files.deleteIfExists(file1);
                Files.deleteIfExists(file2);
            }
        }
    }

}