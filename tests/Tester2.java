import java.io.File;
import java.util.Arrays;
import java.util.Comparator;
import java.lang.Integer;

public class Tester2 {
    public static void main(String[] args) {
        int numberOfFiles = Integer.valueOf(args[0]);
        File folder = new File(".");
        File[] btmFiles = folder.listFiles((dir, name) -> name.endsWith(".btm"));
        Arrays.sort(btmFiles, Comparator.comparingLong(File::length));
        int i = 0;
        while(i < btmFiles.length && i < numberOfFiles){
            File file = btmFiles[i++];
            String targetName = TestUtil.camelToSnake(file);
            String[] command = {
                    "make",
                    "build_and_run",
                    targetName
            };
        }
    }
}