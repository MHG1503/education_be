package com.mhgjoker.education.system.file.importer;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.util.Units;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.UnderlinePatterns;
import org.apache.poi.xwpf.usermodel.VerticalAlign;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTP;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

/** Dựng file mẫu nhập câu hỏi có ví dụ công thức, hình học và ngữ liệu; bản thân file mẫu phải nhập được. */
@Component
public class QuestionTemplateFactory {
    private static final String TRIANGLE = "templates/mau-tam-giac-vuong.png";
    private static final String W_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    private static final String M_NS = "http://schemas.openxmlformats.org/officeDocument/2006/math";

    public byte[] word() throws Exception {
        try (XWPFDocument document = new XWPFDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            XWPFParagraph title = document.createParagraph();
            title.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun titleRun = run(title, "MẪU SOẠN CÂU HỎI LEARNOVA");
            titleRun.setBold(true);
            titleRun.setFontSize(18);
            titleRun.setColor("0369A1");
            for (String line : List.of(
                    "• Mỗi câu bắt đầu bằng “Câu 1.”, phương án bắt đầu bằng “A.”, “B.”… như đề thi thông thường.",
                    "• Đánh dấu đáp án đúng bằng một trong các cách: dòng “Đáp án: B”, gạch chân hoặc tô đỏ phương án đúng, hoặc bảng đáp án cuối đề.",
                    "• Mức độ ghi sau số câu: (NB), (TH), (VD), (VDC) hoặc (Dễ), (Trung bình), (Khó).",
                    "• Công thức: dùng Insert → Equation của Word. Hình vẽ, ảnh: dán thẳng vào câu hoặc vào phương án.",
                    "• Đoạn văn, bài thơ dùng chung nhiều câu: đặt sau dòng “Ngữ liệu:”, kết thúc bằng dòng “Hết ngữ liệu”.",
                    "• Xóa các câu ví dụ bên dưới trước khi nhập câu hỏi của bạn.")) {
                run(document.createParagraph(), line).setColor("475569");
            }
            document.createParagraph();

            equation(document, "Câu 1 (NB). Nghiệm của phương trình ",
                    frac("x+1", "2") + text("=3"), " là:");
            options(document, "A. x = 3", "B. x = 4", "C. x = 5", "D. x = 6");
            run(document.createParagraph(), "Đáp án: C");

            run(document.createParagraph(), "Câu 2 (TH). Cho tam giác ABC vuông tại A như hình vẽ. Độ dài cạnh BC bằng:");
            XWPFParagraph figure = document.createParagraph();
            figure.setAlignment(ParagraphAlignment.CENTER);
            figure.createRun().addPicture(new ByteArrayInputStream(triangle()), XWPFDocument.PICTURE_TYPE_PNG,
                    "tam-giac.png", Units.toEMU(210), Units.toEMU(160));
            options(document, "A. 5 cm", "B. 7 cm", "C. 12 cm", "D. 25 cm");
            run(document.createParagraph(), "Đáp án: A");

            XWPFParagraph chemistry = document.createParagraph();
            run(chemistry, "Câu 3 (NB). Dung dịch H");
            run(chemistry, "2").setSubscript(VerticalAlign.SUBSCRIPT);
            run(chemistry, "SO");
            run(chemistry, "4").setSubscript(VerticalAlign.SUBSCRIPT);
            run(chemistry, " làm quỳ tím chuyển sang màu gì? (Ví dụ đánh dấu đáp án bằng gạch chân)");
            XWPFParagraph colours = document.createParagraph();
            run(colours, "A. Xanh\t");
            run(colours, "B. Đỏ").setUnderline(UnderlinePatterns.SINGLE);
            run(colours, "\tC. Vàng\tD. Không đổi màu");

            for (String line : List.of("Ngữ liệu:", "Trăm năm trong cõi người ta,", "Chữ tài chữ mệnh khéo là ghét nhau.",
                    "Câu 4 (NB). Hai câu thơ trên thuộc tác phẩm nào?")) run(document.createParagraph(), line);
            options(document, "A. Truyện Kiều", "B. Chinh phụ ngâm", "C. Cung oán ngâm khúc", "D. Lục Vân Tiên");
            run(document.createParagraph(), "Đáp án: A");
            run(document.createParagraph(), "Câu 5 (TH). Hai câu thơ trên được viết theo thể thơ nào?");
            options(document, "A. Thất ngôn", "B. Lục bát", "C. Song thất lục bát", "D. Tự do");
            run(document.createParagraph(), "Đáp án: B");
            run(document.createParagraph(), "Hết ngữ liệu");
            document.write(output);
            return output.toByteArray();
        }
    }

    private static XWPFRun run(XWPFParagraph paragraph, String text) {
        XWPFRun run = paragraph.createRun();
        run.setFontFamily("Times New Roman");
        run.setFontSize(13);
        String[] parts = text.split("\t", -1);
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) run.addTab();
            run.setText(parts[i]);
        }
        return run;
    }

    private static void options(XWPFDocument document, String... options) {
        run(document.createParagraph(), String.join("\t", options));
    }

    private static void equation(XWPFDocument document, String before, String math, String after) throws Exception {
        String xml = "<w:p xmlns:w=\"" + W_NS + "\" xmlns:m=\"" + M_NS + "\">" + wordRun(before)
                + "<m:oMath>" + math + "</m:oMath>" + wordRun(after) + "</w:p>";
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.getCTP().set(CTP.Factory.parse("<xml-fragment>" + xml + "</xml-fragment>").selectPath(
                "declare namespace w='" + W_NS + "' ./w:p")[0]);
    }

    private static String wordRun(String text) {
        return "<w:r><w:rPr><w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:cs=\"Times New Roman\"/>"
                + "<w:sz w:val=\"26\"/></w:rPr><w:t xml:space=\"preserve\">" + text + "</w:t></w:r>";
    }

    private static String frac(String numerator, String denominator) {
        return "<m:f><m:num>" + text(numerator) + "</m:num><m:den>" + text(denominator) + "</m:den></m:f>";
    }

    private static String text(String value) {
        return "<m:r><w:rPr><w:rFonts w:ascii=\"Cambria Math\" w:hAnsi=\"Cambria Math\"/><w:sz w:val=\"26\"/></w:rPr><m:t>"
                + value + "</m:t></m:r>";
    }

    public byte[] excel() throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            CellStyle header = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            header.setFont(headerFont);
            header.setFillForegroundColor(IndexedColors.DARK_TEAL.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            header.setAlignment(HorizontalAlignment.CENTER);
            header.setVerticalAlignment(VerticalAlignment.CENTER);
            CellStyle body = workbook.createCellStyle();
            body.setWrapText(true);
            body.setVerticalAlignment(VerticalAlignment.CENTER);

            Sheet input = table(workbook, "CAU_HOI", header);
            input.createFreezePane(0, 1);
            for (int column = 0; column < HEADERS.size(); column++) input.setDefaultColumnStyle(column, body);
            DataValidationHelper helper = input.getDataValidationHelper();
            DataValidation levels = helper.createValidation(
                    helper.createExplicitListConstraint(new String[]{"Dễ", "Trung bình", "Khó"}), new CellRangeAddressList(1, 500, 3, 3));
            levels.setShowErrorBox(true);
            input.addValidationData(levels);

            Sheet examples = table(workbook, "VI_DU", header);
            for (int i = 0; i < EXAMPLES.size(); i++) {
                Row row = examples.createRow(i + 1);
                for (int column = 0; column < HEADERS.size(); column++) {
                    Cell cell = row.createCell(column);
                    cell.setCellValue(EXAMPLES.get(i).get(column));
                    cell.setCellStyle(body);
                }
                row.setHeightInPoints(i == 1 ? 110 : 42);
            }
            int picture = workbook.addPicture(triangle(), Workbook.PICTURE_TYPE_PNG);
            ClientAnchor anchor = workbook.getCreationHelper().createClientAnchor();
            anchor.setCol1(1);
            anchor.setRow1(2);
            anchor.setDx1(4 * Units.EMU_PER_PIXEL);
            anchor.setDy1(4 * Units.EMU_PER_PIXEL);
            anchor.setCol2(2);
            anchor.setRow2(3);
            examples.createDrawingPatriarch().createPicture(anchor, picture);

            Sheet guide = workbook.createSheet("HUONG_DAN");
            guide.setColumnWidth(0, 110 * 256);
            for (int i = 0; i < GUIDE.size(); i++) {
                Cell cell = guide.createRow(i).createCell(0);
                cell.setCellValue(GUIDE.get(i));
                cell.setCellStyle(i == 0 ? header : body);
                guide.getRow(i).setHeightInPoints(28);
            }
            workbook.setActiveSheet(0);
            workbook.write(output);
            return output.toByteArray();
        }
    }

    private static Sheet table(Workbook workbook, String name, CellStyle header) {
        Sheet sheet = workbook.createSheet(name);
        Row row = sheet.createRow(0);
        row.setHeightInPoints(28);
        for (int column = 0; column < HEADERS.size(); column++) {
            Cell cell = row.createCell(column);
            cell.setCellValue(HEADERS.get(column));
            cell.setCellStyle(header);
            sheet.setColumnWidth(column, WIDTHS[column] * 256);
        }
        return sheet;
    }

    private static byte[] triangle() throws IOException {
        return new ClassPathResource(TRIANGLE).getContentAsByteArray();
    }

    private static final List<String> HEADERS = List.of("Câu hỏi", "Hình ảnh", "Điểm", "Mức độ", "Đáp án đúng",
            "Đáp án A", "Đáp án B", "Đáp án C", "Đáp án D");
    private static final int[] WIDTHS = {54, 26, 8, 14, 14, 26, 26, 26, 26};
    private static final List<List<String>> EXAMPLES = List.of(
            List.of("Nghiệm của phương trình $\\frac{x+1}{2}=3$ là:", "", "1", "Dễ", "C", "$x=3$", "$x=4$", "$x=5$", "$x=6$"),
            List.of("Cho tam giác ABC vuông tại A như hình vẽ. Độ dài cạnh BC bằng:", "", "1", "Trung bình", "A", "5 cm", "7 cm", "12 cm", "25 cm"),
            List.of("Phương trình hóa học nào sau đây đã cân bằng?", "", "1", "Trung bình", "B", "chem: H2 + O2 -> H2O", "chem: 2H2 + O2 -> 2H2O", "chem: H2 + O2 -> 2H2O", "chem: 2H2 + 2O2 -> 2H2O"),
            List.of("Trăm năm trong cõi người ta,\nChữ tài chữ mệnh khéo là ghét nhau.\n\nHai câu thơ trên thuộc tác phẩm nào?", "", "1", "Dễ", "A", "Truyện Kiều", "Chinh phụ ngâm", "Cung oán ngâm khúc", "Lục Vân Tiên"),
            List.of("Những số nào sau đây là số nguyên tố?", "", "1", "Trung bình", "A,C", "2", "4", "5", "6"));
    private static final List<String> GUIDE = List.of(
            "HƯỚNG DẪN NHẬP CÂU HỎI",
            "1. Nhập câu hỏi của môn đang mở vào sheet CAU_HOI, mỗi câu một dòng. Sheet VI_DU chỉ để tham khảo.",
            "2. Đáp án đúng ghi chữ cái hoặc số thứ tự, ví dụ C hoặc A,C. Mức độ chọn Dễ, Trung bình hoặc Khó.",
            "3. Hình của câu hỏi: vào Insert → Pictures → Place over Cells, rồi kéo ảnh nằm trong ô Hình ảnh của đúng dòng đó.",
            "4. Hình của phương án: đặt ảnh nằm trong ô Đáp án A, B, C hoặc D tương ứng; ô đó có thể để trống chữ.",
            "5. Công thức toán, lý: viết LaTeX giữa hai dấu $, ví dụ $\\sqrt{x^2+1}$. Số mũ, chỉ số dưới định dạng bằng Excel cũng được giữ.",
            "6. Công thức hóa học: bắt đầu ô bằng chem: ví dụ chem: 2H2 + O2 -> 2H2O.",
            "7. Đoạn thơ, đoạn văn: nhấn Alt + Enter để xuống dòng trong ô. Nội dung câu hỏi tối đa 2000 ký tự, mỗi phương án tối đa 255 ký tự.",
            "8. Đề có nhiều công thức phức tạp nên soạn bằng Word và dùng Insert → Equation, hệ thống tự chuyển đổi.");
}
