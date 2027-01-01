package ma.mundiapolis.statement.web;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Element;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import ma.mundiapolis.statement.entities.Statement;
import ma.mundiapolis.statement.entities.StatementLine;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Met un relevé en page au format PDF. */
final class StatementPdf {

    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
    private static final Font BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
    private static final Font TEXT = FontFactory.getFont(FontFactory.HELVETICA, 11);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private StatementPdf() {}

    static byte[] create(Statement s) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 50, 50, 50, 50);
        PdfWriter.getInstance(document, out);
        document.open();
        document.add(new Paragraph("E-Bank : relevé de compte", TITLE));
        String[] month = s.getMonth().split("-");
        document.add(new Paragraph("Compte " + s.getAccountId() + ", période " + month[1] + "/" + month[0], TEXT));

        PdfPTable table = new PdfPTable(new float[]{2, 5, 2.4f, 2.4f});
        table.setWidthPercentage(100);
        table.setSpacingBefore(20);
        table.setHeaderRows(1);
        for (String title : new String[]{"Date", "Opération", "Débit (MAD)", "Crédit (MAD)"}) {
            PdfPCell cell = cell(title, BOLD, title.endsWith(")"));
            cell.setBackgroundColor(new Color(225, 232, 242));
            table.addCell(cell);
        }
        row(table, "", "Solde d'ouverture", s.getOpeningBalance(), BOLD);
        for (StatementLine line : s.getLines()) {
            boolean debit = line.getType().equals("DEBIT");
            table.addCell(cell(line.getDate().format(DAY), TEXT, false));
            table.addCell(cell(line.getLabel(), TEXT, false));
            table.addCell(cell(debit ? money(line.getAmount()) : "", TEXT, true));
            table.addCell(cell(debit ? "" : money(line.getAmount()), TEXT, true));
        }
        table.addCell(cell("", BOLD, false));
        table.addCell(cell("Totaux", BOLD, false));
        table.addCell(cell(money(s.getTotalDebits()), BOLD, true));
        table.addCell(cell(money(s.getTotalCredits()), BOLD, true));
        row(table, "", "Solde de clôture", s.getClosingBalance(), BOLD);
        document.add(table);
        document.close();
        return out.toByteArray();
    }

    /** Ligne de solde : le montant occupe les deux dernières colonnes. */
    private static void row(PdfPTable table, String date, String label, BigDecimal amount, Font font) {
        table.addCell(cell(date, font, false));
        table.addCell(cell(label, font, false));
        PdfPCell cell = cell(money(amount), font, true);
        cell.setColspan(2);
        table.addCell(cell);
    }

    private static PdfPCell cell(String text, Font font, boolean right) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(6);
        cell.setHorizontalAlignment(right ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
        return cell;
    }

    private static String money(BigDecimal amount) {
        // Espace simple : la police du PDF n'a pas l'espace fine utilisée par défaut en français
        return String.format(Locale.FRANCE, "%,.2f", amount).replaceAll("[\\u202f\\u00a0]", " ");
    }
}
