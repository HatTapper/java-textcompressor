import java.io.*;

public class Main {
    public static void main(String[] args) {
        String workingDirectory = System.getProperty("user.dir");
        File inputFile = new File(workingDirectory + "/data/in.txt");
        File outputFile = new File(workingDirectory + "/data/out.txt");

        TextCompressor textCompressor = new TextCompressor(inputFile, outputFile);
        textCompressor.encodeInputToOutput();
        textCompressor.decodeToFile(new File(workingDirectory + "/data/decoded.txt"));
    }
}