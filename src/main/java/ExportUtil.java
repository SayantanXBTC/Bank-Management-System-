import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

public class ExportUtil {

    public static void exportCSV(File file, List<String[]> rows, String[] header) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            if (header != null) {
                pw.println(String.join(",", header));
            }
            for (String[] row : rows) {
                pw.println(String.join(",", escape(row)));
            }
        }
    }

    private static String[] escape(String[] row) {
        String[] out = new String[row.length];
        for (int i = 0; i < row.length; i++) {
            String v = row[i] == null ? "" : row[i];
            if (v.contains(",") || v.contains("\"") || v.contains("\n")) {
                v = "\"" + v.replace("\"", "\"\"") + "\"";
            }
            out[i] = v;
        }
        return out;
    }

    public static void exportPDF(File file, String title, List<String[]> rows, String[] header) throws Exception {
        Document doc = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
        PdfWriter.getInstance(doc, new FileOutputStream(file));
        doc.open();

        Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
        doc.add(new Paragraph(title, headFont));
        doc.add(new Paragraph(" "));

        PdfPTable table = new PdfPTable(header.length);

        for (String h : header) {
            PdfPCell c = new PdfPCell(new Phrase(h, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12)));
            c.setBackgroundColor(Color.LIGHT_GRAY);
            table.addCell(c);
        }

        for (String[] row : rows) {
            for (String col : row) {
                table.addCell(col == null ? "" : col);
            }
        }

        doc.add(table);
        doc.close();
    }
}
