package com.mhgjoker.education.system.file.importer;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFPictureData;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import java.text.Normalizer;
import java.util.Optional;

/** Đọc đoạn văn Word theo đúng thứ tự xuất hiện của chữ, công thức Equation và ảnh. */
final class WordContentReader {
    private static final String REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String MATH_TYPE = "Có công thức MathType hoặc đối tượng nhúng chưa đọc được. Hãy đổi sang Equation của Word (MathType → Convert Equations → Microsoft Word equations) hoặc dán lại dạng ảnh.";
    private static final String SHAPE = "Có hình vẽ bằng Shapes chưa đọc được. Trong Word, hãy cắt hình rồi dán lại dạng Picture.";
    private static final String BAD_IMAGE = "Có ảnh không hiển thị được trên web. Hãy dùng ảnh PNG hoặc JPG.";

    private static final String SYMBOL = "Có ký hiệu đặc biệt chưa đọc được. Hãy gõ lại ký hiệu đó bằng Equation của Word.";

    private final XWPFDocument document;

    WordContentReader(XWPFDocument document) {
        this.document = document;
    }

    WordRichText read(XWPFParagraph paragraph) {
        WordRichText result = new WordRichText();
        walk(paragraph.getCTP().getDomNode(), result, false);
        return result;
    }

    WordRichText read(XWPFTableCell cell) {
        WordRichText result = new WordRichText();
        for (XWPFParagraph paragraph : cell.getParagraphs()) result.appendLine(read(paragraph));
        return result;
    }

    private void walk(Node node, WordRichText result, boolean marked) {
        for (Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (!(child instanceof Element element)) continue;
            switch (element.getLocalName()) {
                case "pPr", "rPr", "del", "Fallback", "instrText" -> { }
                case "r" -> run(element, result);
                case "oMath" -> {
                    String latex = OmmlToLatex.convert(element);
                    if (!latex.isEmpty()) result.append("$" + latex + "$", marked);
                }
                default -> walk(element, result, marked);
            }
        }
    }

    private void run(Element run, WordRichText result) {
        Element properties = child(run, "rPr");
        boolean marked = isMarked(properties);
        Element align = properties == null ? null : child(properties, "vertAlign");
        String script = align == null ? "" : value(align);
        content(run, result, marked, script);
    }

    private void content(Element parent, WordRichText result, boolean marked, String script) {
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (!(node instanceof Element element)) continue;
            switch (element.getLocalName()) {
                case "t" -> {
                    String text = Normalizer.normalize(OmmlToLatex.textOf(element), Normalizer.Form.NFC).replace('\u00A0', ' ');
                    result.append("superscript".equals(script) ? ScriptText.superscript(text)
                            : "subscript".equals(script) ? ScriptText.subscript(text) : text, marked);
                }
                case "tab", "ptab" -> result.append("\t", false);
                case "br", "cr" -> result.append("\n", false);
                case "noBreakHyphen" -> result.append("-", marked);
                case "sym" -> {
                    String symbol = symbol(element);
                    if (symbol == null) result.problem(SYMBOL);
                    else result.append(symbol, marked);
                }
                case "AlternateContent", "Choice" -> content(element, result, marked, script);
                case "drawing", "pict" -> picture(element, result);
                case "object" -> result.problem(MATH_TYPE);
                default -> { }
            }
        }
    }

    private void picture(Element drawing, WordRichText result) {
        int before = result.images().size() + result.problems().size();
        blips(drawing, result);
        if (result.images().size() + result.problems().size() == before) result.problem(SHAPE);
    }

    private void blips(Node node, WordRichText result) {
        for (Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (!(child instanceof Element element)) continue;
            String name = element.getLocalName();
            if ("blip".equals(name) || "imagedata".equals(name)) {
                String id = element.getAttributeNS(REL_NS, "blip".equals(name) ? "embed" : "id");
                XWPFPictureData picture = id.isEmpty() ? null : document.getPictureDataByID(id);
                var image = picture == null ? Optional.<ImportedImage>empty() : ImportedImage.detect(picture.getData());
                if (image.isPresent()) result.append(image.get());
                else result.problem(BAD_IMAGE);
            } else if (!"Fallback".equals(name)) {
                blips(element, result);
            }
        }
    }

    /** Gạch chân, tô nền hoặc chữ đỏ là cách giáo viên thường đánh dấu đáp án đúng. */
    private static boolean isMarked(Element properties) {
        if (properties == null) return false;
        Element underline = child(properties, "u");
        if (underline != null && !"none".equals(value(underline))) return true;
        Element highlight = child(properties, "highlight");
        if (highlight != null && !"none".equals(value(highlight))) return true;
        Element color = child(properties, "color");
        if (color == null || !value(color).matches("[0-9A-Fa-f]{6}")) return false;
        int rgb = Integer.parseInt(value(color), 16);
        return (rgb >> 16) >= 0xC0 && ((rgb >> 8) & 0xFF) < 0x60 && (rgb & 0xFF) < 0x60;
    }

    private static String symbol(Element element) {
        String code = element.getAttributeNS(element.getNamespaceURI(), "char");
        String font = element.getAttributeNS(element.getNamespaceURI(), "font");
        if (!"Symbol".equals(font) || code.isEmpty()) return null;
        return switch (Integer.parseInt(code, 16) & 0xFF) {
            case 0x61 -> "α"; case 0x62 -> "β"; case 0x67 -> "γ"; case 0x64 -> "δ"; case 0x6C -> "λ"; case 0x6D -> "μ";
            case 0x70 -> "π"; case 0x71 -> "θ"; case 0x72 -> "ρ"; case 0x77 -> "ω"; case 0x66, 0x6A -> "φ"; case 0x44 -> "Δ";
            case 0x57 -> "Ω"; case 0xB0 -> "°"; case 0xA3 -> "≤"; case 0xB3 -> "≥"; case 0xB9 -> "≠"; case 0xB1 -> "±";
            case 0xB4 -> "×"; case 0xD7 -> "·"; case 0xAE -> "→"; case 0xDE -> "⇒"; case 0xDB -> "⇔"; case 0xA5 -> "∞";
            case 0xD0 -> "∠"; case 0x5E -> "⊥"; case 0xCE -> "∈";
            default -> null;
        };
    }

    private static Element child(Node node, String name) {
        for (Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element element && name.equals(element.getLocalName())) return element;
        }
        return null;
    }

    private static String value(Element element) {
        return element.getAttributeNS(element.getNamespaceURI(), "val");
    }
}
