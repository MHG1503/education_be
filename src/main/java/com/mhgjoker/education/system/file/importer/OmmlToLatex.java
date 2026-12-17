package com.mhgjoker.education.system.file.importer;

import org.w3c.dom.Element;
import org.w3c.dom.Node;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Chuyển công thức gõ bằng Equation của Word (OMML) sang LaTeX. */
final class OmmlToLatex {
    private static final String MATH_NS = "http://schemas.openxmlformats.org/officeDocument/2006/math";
    private static final Set<String> FUNCTIONS = Set.of("sin", "cos", "tan", "cot", "arcsin", "arccos", "arctan",
            "log", "ln", "lim", "max", "min", "exp", "det");
    private static final Pattern FUNCTION = Pattern.compile("(?<![\\p{L}\\\\])(arcsin|arccos|arctan|sin|cos|tan|cot|log|ln|lim|max|min|exp|det)(?!\\p{L})");
    private static final Pattern VIETNAMESE = Pattern.compile("[\\p{L}&&[^\\p{InGreek}a-zA-Z]]");

    private static final Map<Character, String> SYMBOLS = Map.ofEntries(
            Map.entry('α', "\\alpha "), Map.entry('β', "\\beta "), Map.entry('γ', "\\gamma "), Map.entry('δ', "\\delta "),
            Map.entry('ε', "\\varepsilon "), Map.entry('θ', "\\theta "), Map.entry('λ', "\\lambda "), Map.entry('μ', "\\mu "),
            Map.entry('π', "\\pi "), Map.entry('ρ', "\\rho "), Map.entry('σ', "\\sigma "), Map.entry('τ', "\\tau "),
            Map.entry('φ', "\\varphi "), Map.entry('ϕ', "\\phi "), Map.entry('ω', "\\omega "), Map.entry('η', "\\eta "),
            Map.entry('ξ', "\\xi "), Map.entry('ψ', "\\psi "), Map.entry('χ', "\\chi "), Map.entry('ν', "\\nu "),
            Map.entry('Δ', "\\Delta "), Map.entry('∆', "\\Delta "), Map.entry('Ω', "\\Omega "), Map.entry('Σ', "\\Sigma "),
            Map.entry('Φ', "\\Phi "), Map.entry('Ψ', "\\Psi "), Map.entry('Γ', "\\Gamma "), Map.entry('Λ', "\\Lambda "),
            Map.entry('≤', "\\le "), Map.entry('≥', "\\ge "), Map.entry('≠', "\\ne "), Map.entry('≈', "\\approx "),
            Map.entry('≡', "\\equiv "), Map.entry('±', "\\pm "), Map.entry('∓', "\\mp "), Map.entry('×', "\\times "),
            Map.entry('÷', "\\div "), Map.entry('⋅', "\\cdot "), Map.entry('·', "\\cdot "), Map.entry('∙', "\\cdot "),
            Map.entry('∞', "\\infty "), Map.entry('∈', "\\in "), Map.entry('∉', "\\notin "), Map.entry('⊂', "\\subset "),
            Map.entry('⊆', "\\subseteq "), Map.entry('∪', "\\cup "), Map.entry('∩', "\\cap "), Map.entry('∅', "\\varnothing "),
            Map.entry('∀', "\\forall "), Map.entry('∃', "\\exists "), Map.entry('→', "\\to "), Map.entry('⇒', "\\Rightarrow "),
            Map.entry('⇔', "\\Leftrightarrow "), Map.entry('↔', "\\leftrightarrow "), Map.entry('∠', "\\angle "),
            Map.entry('⊥', "\\perp "), Map.entry('∥', "\\parallel "), Map.entry('△', "\\triangle "), Map.entry('∂', "\\partial "),
            Map.entry('∇', "\\nabla "), Map.entry('…', "\\ldots "), Map.entry('⋯', "\\cdots "), Map.entry('°', "^{\\circ }"),
            Map.entry('<', "\\lt "), Map.entry('>', "\\gt "), Map.entry('%', "\\%"), Map.entry('#', "\\#"),
            Map.entry('&', "\\&"), Map.entry('_', "\\_"), Map.entry('{', "\\{"), Map.entry('}', "\\}"), Map.entry('$', "\\$"),
            Map.entry('−', "-"), Map.entry('′', "'"), Map.entry('\u00A0', " "), Map.entry('\u2061', ""),
            Map.entry('ℝ', "\\mathbb{R}"), Map.entry('ℕ', "\\mathbb{N}"), Map.entry('ℤ', "\\mathbb{Z}"), Map.entry('ℚ', "\\mathbb{Q}"));

    private static final Map<String, String> OPERATORS = Map.of("∫", "\\int", "∬", "\\iint", "∭", "\\iiint", "∮", "\\oint",
            "∑", "\\sum", "∏", "\\prod", "⋃", "\\bigcup", "⋂", "\\bigcap");
    private static final Map<String, String> ACCENTS = Map.of("\u20D7", "\\overrightarrow", "\u0302", "\\widehat",
            "\u0305", "\\overline", "\u0303", "\\widetilde", "\u0307", "\\dot", "\u0308", "\\ddot", "\u20D6", "\\overleftarrow");

    private OmmlToLatex() {
    }

    static String convert(Node math) {
        return children(math).replaceAll("\\s+", " ").trim();
    }

    private static String children(Node node) {
        StringBuilder result = new StringBuilder();
        for (Element child : elements(node)) result.append(element(child));
        return result.toString();
    }

    private static String element(Element node) {
        if (!MATH_NS.equals(node.getNamespaceURI())) {
            // Word chèn w:ins, w:smartTag… quanh công thức; thuộc tính định dạng (w:rPr) không chứa nội dung.
            return "rPr".equals(node.getLocalName()) || "del".equals(node.getLocalName()) ? "" : children(node);
        }
        return switch (node.getLocalName()) {
            case "r" -> text(elements(node).stream().filter(child -> "t".equals(child.getLocalName()))
                    .map(OmmlToLatex::textOf).collect(Collectors.joining()));
            case "f" -> fraction(node);
            case "rad" -> radical(node);
            case "sSup" -> base(node) + "^{" + arg(node, "sup") + "}";
            case "sSub" -> base(node) + "_{" + arg(node, "sub") + "}";
            case "sSubSup" -> base(node) + "_{" + arg(node, "sub") + "}^{" + arg(node, "sup") + "}";
            case "sPre" -> "{}_{" + arg(node, "sub") + "}^{" + arg(node, "sup") + "}" + arg(node, "e");
            case "nary" -> nary(node);
            case "d" -> delimiter(node);
            case "func" -> functionName(arg(node, "fName")) + " " + braced(arg(node, "e"));
            case "limLow" -> limit(node);
            case "limUpp" -> "\\overset{" + arg(node, "lim") + "}{" + arg(node, "e") + "}";
            case "acc" -> ACCENTS.getOrDefault(property(node, "accPr", "chr", "\u0302"), "\\widehat") + "{" + arg(node, "e") + "}";
            case "bar" -> ("top".equals(property(node, "barPr", "pos", "bot")) ? "\\overline{" : "\\underline{") + arg(node, "e") + "}";
            case "groupChr" -> groupCharacter(node);
            case "m" -> "\\begin{matrix}" + rows(node) + "\\end{matrix}";
            case "eqArr" -> "\\begin{aligned}" + equations(node) + "\\end{aligned}";
            default -> node.getLocalName().endsWith("Pr") ? "" : children(node);
        };
    }

    private static String fraction(Element node) {
        String numerator = arg(node, "num");
        String denominator = arg(node, "den");
        return switch (property(node, "fPr", "type", "bar")) {
            case "noBar" -> "\\binom{" + numerator + "}{" + denominator + "}";
            case "lin", "skw" -> braced(numerator) + "/" + braced(denominator);
            default -> "\\frac{" + numerator + "}{" + denominator + "}";
        };
    }

    private static String radical(Element node) {
        String degree = arg(node, "deg");
        return degree.isBlank() ? "\\sqrt{" + arg(node, "e") + "}" : "\\sqrt[" + degree + "]{" + arg(node, "e") + "}";
    }

    private static String nary(Element node) {
        StringBuilder result = new StringBuilder(OPERATORS.getOrDefault(property(node, "naryPr", "chr", "∫"), "\\int"));
        String sub = arg(node, "sub");
        String sup = arg(node, "sup");
        if (!sub.isBlank()) result.append("_{").append(sub).append('}');
        if (!sup.isBlank()) result.append("^{").append(sup).append('}');
        return result.append(' ').append(arg(node, "e")).toString();
    }

    private static String delimiter(Element node) {
        String begin = property(node, "dPr", "begChr", "(");
        String end = property(node, "dPr", "endChr", ")");
        List<Element> arguments = elements(node).stream().filter(child -> "e".equals(child.getLocalName())).toList();
        // Hệ phương trình trong Word là ngoặc nhọn trái bao một mảng phương trình.
        if ("{".equals(begin) && end.isEmpty() && arguments.size() == 1) {
            List<Element> inner = elements(arguments.get(0)).stream().filter(child -> !child.getLocalName().endsWith("Pr")).toList();
            if (inner.size() == 1 && "eqArr".equals(inner.get(0).getLocalName())) {
                return "\\begin{cases}" + equations(inner.get(0)) + "\\end{cases}";
            }
            if (inner.size() == 1 && "m".equals(inner.get(0).getLocalName())) {
                return "\\begin{cases}" + rows(inner.get(0)) + "\\end{cases}";
            }
        }
        String separator = property(node, "dPr", "sepChr", "|");
        String body = arguments.stream().map(OmmlToLatex::children).collect(Collectors.joining("|".equals(separator) ? "\\mid " : text(separator)));
        return "\\left" + bracket(begin) + body + "\\right" + bracket(end);
    }

    private static String bracket(String value) {
        return switch (value) {
            case "" -> ".";
            case "{" -> "\\{";
            case "}" -> "\\}";
            case "|", "∣" -> "|";
            case "‖" -> "\\|";
            case "⟨", "〈" -> "\\langle ";
            case "⟩", "〉" -> "\\rangle ";
            case "⌊" -> "\\lfloor ";
            case "⌋" -> "\\rfloor ";
            case "⌈" -> "\\lceil ";
            case "⌉" -> "\\rceil ";
            default -> value;
        };
    }

    private static String limit(Element node) {
        return functionName(arg(node, "e")) + "_{" + arg(node, "lim") + "}";
    }

    private static String groupCharacter(Element node) {
        String character = property(node, "groupChrPr", "chr", "\u23DF");
        String body = arg(node, "e");
        return switch (character) {
            case "\u23DE" -> "\\overbrace{" + body + "}";
            case "→" -> "\\overrightarrow{" + body + "}";
            case "\u23DC", "\u2322" -> "\\overset{\\frown}{" + body + "}";
            default -> "\\underbrace{" + body + "}";
        };
    }

    private static String functionName(String value) {
        String name = value.trim();
        return FUNCTIONS.contains(name) ? "\\" + name : name;
    }

    private static String rows(Element matrix) {
        return elements(matrix).stream().filter(child -> "mr".equals(child.getLocalName()))
                .map(row -> elements(row).stream().map(OmmlToLatex::children).collect(Collectors.joining(" & ")))
                .collect(Collectors.joining(" \\\\ "));
    }

    private static String equations(Element array) {
        return elements(array).stream().filter(child -> "e".equals(child.getLocalName()))
                .map(OmmlToLatex::children).map(line -> line.replace("\\&", ""))
                .collect(Collectors.joining(" \\\\ "));
    }

    /** Cơ số nhiều ký tự phải bọc ngoặc để số mũ áp dụng cho cả cụm, trừ khi đã là một lệnh/ngoặc trọn vẹn. */
    private static String base(Element node) {
        String value = arg(node, "e").trim();
        return value.length() <= 1 || value.startsWith("\\left") || value.matches("\\\\[a-zA-Z]+") ? value : "{" + value + "}";
    }

    private static String braced(String value) {
        return value.trim().length() <= 1 ? value : "{" + value + "}";
    }

    private static String arg(Element node, String name) {
        return elements(node).stream().filter(child -> name.equals(child.getLocalName())).findFirst()
                .map(OmmlToLatex::children).orElse("");
    }

    private static String property(Element node, String properties, String name, String fallback) {
        for (Element child : elements(node)) {
            if (!properties.equals(child.getLocalName())) continue;
            for (Element item : elements(child)) {
                if (name.equals(item.getLocalName())) return item.getAttributeNS(MATH_NS, "val");
            }
        }
        return fallback;
    }

    private static String text(String value) {
        if (VIETNAMESE.matcher(value).find()) return "\\text{" + value.replaceAll("[{}$\\\\]", "") + "}";
        StringBuilder result = new StringBuilder();
        for (char c : value.toCharArray()) result.append(SYMBOLS.getOrDefault(c, String.valueOf(c)));
        return FUNCTION.matcher(result).replaceAll(match -> Matcher.quoteReplacement("\\" + match.group(1) + " "));
    }

    /** DOM của XmlBeans chưa cài getTextContent nên phải tự ghép các nút chữ. */
    static String textOf(Node node) {
        StringBuilder result = new StringBuilder();
        for (Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child.getNodeType() == Node.TEXT_NODE || child.getNodeType() == Node.CDATA_SECTION_NODE) result.append(child.getNodeValue());
        }
        return result.toString();
    }

    private static List<Element> elements(Node node) {
        List<Element> result = new ArrayList<>();
        for (Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element element) result.add(element);
        }
        return result;
    }
}
