import java.io.IOException;
import java.nio.file.*;

public class Main {
    public static void main(String[] args) {
        Path path = Path.of("files-directory/test.txt");

        if (Files.exists(path)){
            System.out.println("File exists");
        }else  {
            System.out.println("File doesn't exist");
        }
    }
}
