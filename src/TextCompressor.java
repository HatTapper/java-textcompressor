import java.io.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TextCompressor {
    private final File inputFile;
    private final File outputFile;

    private enum ReadingMode {
        STANDARD, DECODE_FREQUENCY,
    }

    private boolean isValidOutputFile(File f)
    {
        return f != null && f.isFile() && f.canWrite();
    }
    private boolean isValidInputFile(File f)
    {
        return f != null && f.isFile() && f.canRead();
    }

    private char getValidEscapeChar(String fullText)
    {
        // if no numbers exist in the text, no escape character is necessary
        char escapeChar = 0;

        Pattern pattern = Pattern.compile("\\d");
        Matcher matcher = pattern.matcher(fullText);
        if(matcher.find())
        {
            escapeChar = '$';
        }

        pattern = Pattern.compile("\\$");
        matcher = pattern.matcher(fullText);
        if(matcher.find())
        {
            escapeChar = '%';
        }

        // if we cant find a potential escape character, return '0' to show that
        pattern = Pattern.compile("%");
        matcher = pattern.matcher(fullText);
        if(matcher.find())
        {
            escapeChar = '0';
        }

        return escapeChar;
    }

    // use run-length encoding
    private String encodeLine(String line, char escapeChar)
    {
        StringBuilder encodedLine = new StringBuilder();

        int length = line.length();
        for(int i = 0; i < length; i++)
        {
            // gets the frequency of a character
            int count = 1;
            while (i < length - 1
                    && line.charAt(i) == line.charAt(i + 1)) {
                count++;
                i++;
            }

            // the algorithm only saves space when frequency is above 3
            // due to having to use two escape characters to allow safe compression
            char c = line.charAt(i);
            if(count > 3) {
                if(escapeChar != 0) {
                    encodedLine.append(escapeChar);
                    encodedLine.append(count).append(escapeChar).append(c);
                }
                else {
                    encodedLine.append(count).append(c);
                }

            }
            else {
                String dup = String.valueOf(c).repeat(count);
                encodedLine.append(dup);
            }
        }

        // if, for some reason, the compression was inefficient, return the original string
        int newLength = encodedLine.length();
        if(newLength > length)
        {
            return line;
        }
        else {
            return encodedLine.toString();
        }
    }

    // revert run-length encoding
    private String decodeLine(String encodedText, char escapeCharacter){
        StringBuilder decodedText = new StringBuilder();
        ReadingMode readingMode = ReadingMode.STANDARD;

        boolean escapeCharExists = escapeCharacter != 0;
        int currentFrequency = 0;
        int iterationsInDecodeFrequencyMode = 0;

        for(char c : encodedText.toCharArray())
        {
            if(escapeCharExists && c == escapeCharacter)
            {
                if(readingMode == ReadingMode.STANDARD)
                {
                    readingMode = ReadingMode.DECODE_FREQUENCY;
                } else {
                    readingMode = ReadingMode.STANDARD;
                }
            }

            if(readingMode == ReadingMode.DECODE_FREQUENCY) {
                int digitCheck = c - '0';
                if(digitCheck > 0 && digitCheck < 10) {
                    currentFrequency += (int) (digitCheck * Math.pow(10, iterationsInDecodeFrequencyMode));
                    iterationsInDecodeFrequencyMode++;
                }
            }
            else {
                String result = String.valueOf(c);
                if(currentFrequency > 0)
                {
                    result = result.repeat(currentFrequency);
                    currentFrequency = 0;
                }
                decodedText.append(result);
            }
        }

        return decodedText.toString();
    }

    // encodes the inputFile and outputs it to outputFile
    public void encodeInputToOutput()
    {
        StringBuilder fullText = new StringBuilder();
        try (FileReader fileReader = new FileReader(inputFile);
             BufferedReader bufferedReader = new BufferedReader(fileReader);
             FileWriter fileWriter = new FileWriter(outputFile);
             BufferedWriter bufferedWriter = new BufferedWriter(fileWriter)) {

             String line;
             while ((line = bufferedReader.readLine()) != null) {
                 fullText.append(line).append('\n');
             }
             char escapeChar = getValidEscapeChar(fullText.toString());
             if(escapeChar == '0')
             {
                 System.out.println("Unable to safely compress the given text file in a lossless manner.\n" +
                         "Text will be outputted without any compression.");
                 bufferedWriter.write(fullText.toString());
                 return;
             }
             if(escapeChar != 0)
             {
                 bufferedWriter.write("0x" + escapeChar + '\n');
             }

             for(String s : fullText.toString().split("\n"))
             {
                 String encodedLine = encodeLine(s, escapeChar);
                 System.out.println(encodedLine);
                 bufferedWriter.write(encodedLine + '\n');
             }
        } catch (IOException e) {
            System.out.println("There was an error attempting to process these files");
        }
    }

    // decodes the file under outputFile and outputs it to the given file
    public void decodeToFile(File fileToWrite)
    {
        if(!isValidOutputFile(fileToWrite))
        {
            System.out.println("Given file is not an existing file or cannot be written to.");
            return;
        }
        StringBuilder fullDecodedText = new StringBuilder();

        try (FileReader fileReader = new FileReader(inputFile);
             BufferedReader bufferedReader = new BufferedReader(fileReader);
             FileWriter fileWriter = new FileWriter(fileToWrite);
             BufferedWriter bufferedWriter = new BufferedWriter(fileWriter)) {

            String line;
            char escapeCharacter = 0;
            line = bufferedReader.readLine();
            if(line.matches("0x*")) {
                escapeCharacter = line.charAt(2);
            }
            else {
                String decoded = decodeLine(line, escapeCharacter);
                fullDecodedText.append(decoded).append('\n');
            }
            while ((line = bufferedReader.readLine()) != null) {
                String decoded = decodeLine(line, escapeCharacter);
                fullDecodedText.append(decoded).append('\n');
            }

            bufferedWriter.write(fullDecodedText.toString());
        } catch (IOException e) {
            System.out.println("There was an error attempting to process these files.");
        }
    }

    public TextCompressor(File inputFile, File outputFile)
    {
        this.inputFile = inputFile;
        this.outputFile = outputFile;

        if(!(isValidInputFile(inputFile) && isValidOutputFile(outputFile)))
        {
            System.out.println("Invalid files have been provided. This object will not function as intended.\n" +
                    "Ensure that the input file can be read from, and that the output file can be written to.");
        }
    }
}
