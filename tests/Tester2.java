import java.io.*;
import java.util.Arrays;
import java.util.Comparator;
import java.lang.Integer;

public class Tester2 {
    public static void main(String[] args) throws IOException, InterruptedException {
        int numberOfFiles = Integer.valueOf(args[0]);
        File folder = new File(".");
        File[] btmFiles = folder.listFiles((dir, name) -> name.endsWith(".btm"));
        Arrays.sort(btmFiles, Comparator.comparingLong(File::length));
        int i = 0;
        while(i < btmFiles.length && i < numberOfFiles){
            File file = btmFiles[i++];
            String fileName = file.getName();
            String targetName = TestUtil.camelToSnake(
                    fileName.substring(0, fileName.length() - 4)
            );
            String[] command = {
                    "make",
                    "build_and_run",
                    targetName
            };
            TestUtil.runCommand(command);
        }
    }
}