import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

// Workflow:

//Read the CSV (Files.readAllLines).
//Build a Lead object per row, skipping and logging bad rows.
//Score each lead, one rule per parameter.
//Rank by score and assign priority (Hot, Warm, Cold).
//Export leads_ranked.csv plus a console summary.

public class Lead {
    private final String name,email,phone,company,message,source,created_date;
    private int score;
    private String priority;
    private LocalDateTime timestamp = LocalDateTime.now();

    // Input file name
    public static String inputFileName = "";

    // Output file name
    public static String outputFileName = "";

    // Output directory name
    public static String dirName = "Leads";

    // Declare the class attributes
    public Lead(String name, String email, String phone, String company, String message, String source, String createdDate) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.company = company;
        this.message = message;
        this.source = source;
        this.created_date = createdDate;
    }

    // Define the score based on field values
    public void score() {
        score = 0;
        if (name != null && !name.trim().isEmpty())  score += 5;
        if (email != null && !email.trim().isEmpty())  score += 15;
        if (phone != null && !phone.isEmpty() && phone.replaceAll("\\D", "").length() >= 10)  score += 20;
        if (company != null && !company.trim().isEmpty())  score += 10;
        if (message != null && !message.trim().isEmpty()) {
            if (message.length() > 50) score += 10;
            if (message.toLowerCase().matches(".*\\b(quote|asap|pricing|interested|price)\\b.*")) {
                score += 25;
            }
        }
        if (created_date != null) {
            Timestamp createdDate =  Timestamp.valueOf(created_date);
            Timestamp currentTime = Timestamp.valueOf(LocalDateTime.now());

            if (createdDate.getTime() < currentTime.getTime()) {
                Duration duration = Duration.between(createdDate.toInstant(), currentTime.toInstant());
                long seconds = duration.getSeconds();

                // Set score using seconds (3 days)
                if  (seconds < 172800) {
                    score += 15;
                }
            }
        }
        if (score > 100) score = 100;
    }

    // Define the priority of each row
    public void priority() {
        if (score >= 75)
            priority = "High";
        else if (score >= 50)
            priority = "Medium";
        else
            priority = "Low";
    }

    // Main Constructor
    public static void main(String[] args) {

        System.out.println("\n------- Welcome to the Lead prioritizer program! -------\n");

        System.out.print("Please enter the name of the file you'd like to process (e.g. records.csv): ");
        Scanner input = new Scanner(System.in);
        inputFileName = input.nextLine();

        // Fix incorrect file naming
        if (!inputFileName.endsWith(".csv")) {
            inputFileName = inputFileName + ".csv";
            System.out.println("\n.csv extension added");
        }

        System.out.println("\nLoading Leads from " + inputFileName + "...");

        System.out.print("Please enter the name of the output file (e.g. processed_leads.csv): ");
        Scanner scanner = new Scanner(System.in);
        outputFileName = scanner.nextLine();
        System.out.println();

        // Declare
        List<Lead> leads = new ArrayList<>();
        List<String> rows = List.of();

        // Read CSV file so each element is onw line
        try {
            rows = Files.readAllLines(Paths.get(inputFileName));

            // Parse and score logic
            for (int i = 1; i < rows.size(); i++) {
                String[] row = rows.get(i).split(",", -1);
                try {
                    // Each header is assigned to an index
                    Lead lead = new Lead(
                            row[0].trim(), // Name
                            row[1].trim(), // email
                            row[2].trim(), // phone
                            row[3].trim(), // company
                            row[4].trim(), // message
                            row[5].trim(), // source
                            row[6].trim() // created date
                    );
                    lead.score();
                    lead.priority();
                    leads.add(lead);
                } catch (Exception e){
                    System.out.println("Row " + (i + 1) + " is invalid");
                }
            }

            // Ranking the leads
            leads.sort((a, b) -> Integer.compare(b.score, a.score));

        } catch (IOException e) {
            System.out.println("Potential misspelled input file name. Try entering the correct file name.");
        }

        saveCSVFile(rows, leads, dirName, outputFileName);

        displayLeadList(leads);

    }

    // Helper method to save the processed CSV file
    public static void saveCSVFile(List<String> rows, List<Lead> leads, String dirName, String fileName) {

        List<String> output = new ArrayList<>();
        String[] headers = rows.get(0).trim().split(",", -1);
        output.add(String.join(",", headers));  // writes the header row from the source file

        for (Lead lead : leads) {
            output.add(String.join(",",
                    lead.name, lead.email, lead.phone,
                    lead.company, lead.message, lead.source, lead.created_date,
                    String.valueOf(lead.score), lead.priority));
        }

        //Create a directory if it does not exist
        File directory = new File(dirName);
        if (!directory.exists()) {
            directory.mkdirs();
        }

        //Create the File
        String outputFile = dirName + File.separator + outputFileName;

        //Write the file
        try {
            if (!outputFile.endsWith(".csv")) {
                outputFile += ".csv";
                System.out.println(".csv extension added\n");
            }
            Files.write(Paths.get(outputFile), output);
        } catch (IOException e) {
            System.err.println("Error writing file: " + e.getMessage());
            System.out.println();
        }

    }

    // Helper method to display rows
    public static void displayLeadList(List<Lead> leads) {
        System.out.println("----- Overview of processed leads -----");

        for (Lead lead : leads) {
            System.out.println(lead.name + " | " + lead.priority + " | " + lead.score);
        }
    }
}