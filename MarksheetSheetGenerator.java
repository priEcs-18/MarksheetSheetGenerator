import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class MarksheetSheetGenerator {

    private record Entry(String rollNo, String name, int maxPerSubject, List<Integer> scores) {
        int total() {
            int sum = 0;
            for (int s : scores) sum += s;
            return sum;
        }

        int maxTotal() {
            return scores.size() * maxPerSubject;
        }

        double percentage() {
            int max = maxTotal();
            return max == 0 ? 0.0 : (total() * 100.0) / max;
        }

        String grade() {
            double p = percentage();
            if (p >= 90) return "A+";
            if (p >= 80) return "A";
            if (p >= 70) return "B";
            if (p >= 60) return "C";
            if (p >= 35) return "D";
            return "F";
        }
    }

    public static void main(String[] args) throws IOException {
        Path inputPath = Path.of("marks.txt");
        if (!Files.exists(inputPath)) {
            System.out.println("Input file not found: " + inputPath.toAbsolutePath());
            return;
        }

        List<Entry> entries = parseMarks(Files.readAllLines(inputPath, StandardCharsets.UTF_8));
        if (entries.isEmpty()) {
            System.out.println("marks.txt is empty or has no valid rows.");
            return;
        }

        Path outDir = Path.of("output");
        Files.createDirectories(outDir);

        Path csvPath = outDir.resolve("marksheets.csv");
        Path txtPath = outDir.resolve("marksheets.txt");

        String txt = toTxt(entries);
        Files.writeString(csvPath, toCsv(entries), StandardCharsets.UTF_8);
        Files.writeString(txtPath, txt, StandardCharsets.UTF_8);

        System.out.println(txt);
    }

    private static List<Entry> parseMarks(List<String> lines) {
        List<Entry> result = new ArrayList<>();
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;

            String[] parts = line.split(",");
            if (parts.length < 4) continue;

            String rollNo = parts[0].trim();
            String name = parts[1].trim();
            int maxPerSubject = Integer.parseInt(parts[2].trim());

            List<Integer> scores = new ArrayList<>();
            for (int i = 3; i < parts.length; i++) {
                scores.add(Integer.parseInt(parts[i].trim()));
            }
            result.add(new Entry(rollNo, name, maxPerSubject, scores));
        }
        return result;
    }

    private static String toCsv(List<Entry> entries) {
        int maxSubjects = 0;
        for (Entry e : entries) {
            if (e.scores().size() > maxSubjects) maxSubjects = e.scores().size();
        }

        StringBuilder sb = new StringBuilder("RollNo,Name");
        for (int i = 1; i <= maxSubjects; i++) sb.append(",Sub").append(i);
        sb.append(",Total,MaxTotal,Percentage,Grade").append(System.lineSeparator());

        for (Entry e : entries) {
            sb.append(escape(e.rollNo())).append(',').append(escape(e.name()));
            for (int i = 0; i < maxSubjects; i++) {
                int val = i < e.scores().size() ? e.scores().get(i) : 0;
                sb.append(',').append(val);
            }
            sb.append(',').append(e.total())
              .append(',').append(e.maxTotal())
              .append(',').append(String.format("%.2f", e.percentage()))
              .append(',').append(e.grade())
              .append(System.lineSeparator());
        }
        return sb.toString();
    }

    private static String toTxt(List<Entry> entries) {
        StringBuilder sb = new StringBuilder("=== STUDENT MARKSHEET ===\n\n");
        for (Entry e : entries) {
            sb.append("Roll No: ").append(e.rollNo())
              .append(" | Name: ").append(e.name()).append('\n');
            for (int i = 0; i < e.scores().size(); i++) {
                sb.append("  Subject ").append(i + 1).append(": ")
                  .append(e.scores().get(i)).append('/').append(e.maxPerSubject()).append('\n');
            }
            sb.append(String.format("Total: %d/%d | %.2f%% | Grade: %s%n---%n",
                    e.total(), e.maxTotal(), e.percentage(), e.grade()));
        }
        return sb.toString();
    }

    private static String escape(String v) {
        String safe = v.replace("\"", "\"\"");
        return (v.contains(",") || v.contains("\"")) ? "\"" + safe + "\"" : safe;
    }
}