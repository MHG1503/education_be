package com.mhgjoker.education.system.file.importer;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tách đề soạn tự do thành câu hỏi. Đáp án đúng nhận theo thứ tự ưu tiên: dòng "Đáp án: B", dấu * trước phương án,
 * phương án được gạch chân/tô màu, rồi bảng đáp án cuối đề.
 */
final class FreeFormQuestionParser {
    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final Pattern QUESTION = Pattern.compile("^\\s*(?:câu|question)(?:\\s+hỏi)?\\s*(\\d{1,4})\\s*(?:[.:)]|(?=\\s*[\\[(]))\\s*", FLAGS);
    private static final Pattern NUMBERED = Pattern.compile("^\\s*(\\d{1,4})\\s*[.)]\\s+");
    private static final Pattern LEVEL_TAG = Pattern.compile("^\\s*[\\[(]\\s*(NB|TH|VDC|VD|dễ|trung bình|khó|nhận biết|thông hiểu|vận dụng cao|vận dụng)\\s*[\\])]\\s*[.:]?\\s*", FLAGS);
    private static final Pattern MARK_TAG = Pattern.compile("^\\s*[\\[(]\\s*(\\d+)\\s*điểm\\s*[\\])]\\s*[.:]?\\s*", FLAGS);
    private static final Pattern ANSWER = Pattern.compile("^\\s*(?:đáp\\s*án(?:\\s+đúng)?|đ/?a|answer|key|chọn)\\s*(?:là)?\\s*[:.]?\\s*(?:đáp án\\s*)?([A-H](?:\\s*(?:[,;]|và)\\s*[A-H])*)\\s*\\.?\\s*$", FLAGS);
    private static final Pattern LEVEL = Pattern.compile("^\\s*(?:mức độ|độ khó|level)\\s*:\\s*(.+)$", FLAGS);
    private static final Pattern MARK = Pattern.compile("^\\s*(?:điểm|mark)\\s*:\\s*(.+)$", FLAGS);
    private static final Pattern SOLUTION = Pattern.compile("^\\s*(?:lời giải|hướng dẫn giải|giải thích|explanation)\\b.*", FLAGS);
    private static final Pattern KEY_HEADING = Pattern.compile("^\\s*(?:bảng\\s+)?đáp\\s*án(?:\\s+(?:đề|tham khảo|chi tiết).*)?\\s*:?\\s*$", FLAGS);
    private static final Pattern KEY_ITEM = Pattern.compile("(\\d{1,4})\\s*[.\\-:)]?\\s*([A-H])(?![\\p{L}\\d])");
    private static final Pattern HEADING = Pattern.compile("^\\s*(?:phần\\s+(?:[IVX]+|\\d+)\\b|part\\s+(?:[IVX]+|\\d+)\\b|-+\\s*hết\\s*-+|hết\\s*$).*", FLAGS);
    private static final Pattern PASSAGE = Pattern.compile("^\\s*\\[?\\s*ngữ liệu\\s*[\\]:.]\\s*", FLAGS);
    private static final Pattern PASSAGE_END = Pattern.compile("^\\s*\\[?\\s*hết ngữ liệu\\s*\\]?\\s*\\.?\\s*$", FLAGS);
    private static final Pattern PASSAGE_RANGE = Pattern.compile("^\\s*(?:đọc|dựa vào|read|dùng|sử dụng|cho).*?(?:câu|questions?)\\s*(?:hỏi\\s*)?(?:từ\\s*)?(\\d+)\\s*(?:đến|tới|to|-|–)\\s*(?:câu\\s*)?(\\d+).*", FLAGS);

    private static final class Draft {
        private final int number;
        private final WordRichText stem = new WordRichText();
        private final List<WordRichText> options = new ArrayList<>();
        private final Set<String> starred = new TreeSet<>();
        private final Set<String> marked = new TreeSet<>();
        private final Set<String> problems = new LinkedHashSet<>();
        private final Set<String> warnings = new LinkedHashSet<>();
        private Set<String> answer = Set.of();
        private String level = "";
        private String mark = "";
        private Passage passage;
        private boolean closed;

        private Draft(int number) {
            this.number = number;
        }
    }

    private record Passage(WordRichText text, int from, int to, Set<String> problems) { }

    private final List<Draft> drafts = new ArrayList<>();
    private final Map<Integer, Set<String>> key = new HashMap<>();
    private Draft current;
    private Passage passage;
    private boolean readingPassage;
    private boolean readingKey;

    /** Phần đánh số tự động của Word cho đoạn hiện tại, hoặc null nếu chỉ là danh sách thường. */
    String prefixFor(String levelText, String format) {
        if (levelText.toLowerCase(Locale.ROOT).matches(".*(câu|question).*")) return "Câu " + nextNumber() + ". ";
        if ("upperLetter".equals(format) && current != null) return (char) ('A' + current.options.size()) + ". ";
        if ("decimal".equals(format) && readyForNext()) return nextNumber() + ". ";
        return null;
    }

    private int nextNumber() {
        return current == null ? 1 : current.number + 1;
    }

    private boolean readyForNext() {
        return current == null || current.options.size() >= 2;
    }

    void warn(String message) {
        if (current != null && !readingPassage) current.warnings.add(message);
    }

    /** Bảng đáp án dạng hàng số câu – hàng chữ cái, hoặc từng ô "1.A". */
    boolean answerTable(List<List<String>> rows) {
        Map<Integer, Set<String>> found = new HashMap<>();
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (i + 1 < rows.size() && row.stream().filter(cell -> cell.matches("\\d{1,4}")).count() >= 2) {
                List<String> letters = rows.get(i + 1);
                for (int c = 0; c < Math.min(row.size(), letters.size()); c++) {
                    if (row.get(c).matches("\\d{1,4}") && letters.get(c).matches("[A-Ha-h]")) {
                        found.put(Integer.parseInt(row.get(c)), QuestionImportFile.parseCorrectAnswers(letters.get(c)));
                    }
                }
            }
            for (String cell : row) {
                Matcher item = KEY_ITEM.matcher(cell);
                if (item.matches()) found.put(Integer.parseInt(item.group(1)), QuestionImportFile.parseCorrectAnswers(item.group(2)));
            }
        }
        if (found.size() < 2) return false;
        key.putAll(found);
        return true;
    }

    void line(WordRichText line) {
        String raw = line.raw();
        if (raw.isBlank()) {
            if (readingPassage) {
                if (!passage.text.raw().isEmpty()) passage.text.appendLine(line);
                passage.problems.addAll(line.problems());
            } else if (current != null) {
                current.problems.addAll(line.problems());
            }
            return;
        }
        Matcher question = QUESTION.matcher(raw);
        Matcher numbered = NUMBERED.matcher(raw);
        boolean starts = question.find();
        if (!starts && !readingPassage && !readingKey && readyForNext() && numbered.find()) {
            question = numbered;
            starts = true;
        }
        if (starts) {
            startQuestion(line, Integer.parseInt(question.group(1)), question.end());
            return;
        }
        if (readingKey) {
            Matcher item = KEY_ITEM.matcher(raw);
            while (item.find()) key.put(Integer.parseInt(item.group(1)), QuestionImportFile.parseCorrectAnswers(item.group(2)));
            return;
        }
        if (PASSAGE_END.matcher(raw).matches()) {
            passage = null;
            readingPassage = false;
            return;
        }
        Matcher marker = PASSAGE.matcher(raw);
        Matcher range = PASSAGE_RANGE.matcher(raw);
        if (marker.find()) {
            startPassage(line.slice(marker.end(), raw.length()), 0, Integer.MAX_VALUE, line.problems());
            return;
        }
        if (readyForNext() && range.matches()) {
            startPassage(line, Integer.parseInt(range.group(1)), Integer.parseInt(range.group(2)), line.problems());
            return;
        }
        if (readingPassage) {
            passage.text.appendLine(line);
            passage.problems.addAll(line.problems());
            return;
        }
        if (current == null) return;
        body(line, raw);
    }

    private void startPassage(WordRichText text, int from, int to, List<String> problems) {
        passage = new Passage(new WordRichText(), from, to, new LinkedHashSet<>(problems));
        if (!text.plain().isEmpty() || !text.images().isEmpty()) passage.text.append(text);
        readingPassage = true;
    }

    private void startQuestion(WordRichText line, int number, int start) {
        readingPassage = false;
        readingKey = false;
        current = new Draft(number);
        drafts.add(current);
        current.problems.addAll(line.problems());
        if (passage != null && number >= passage.from && number <= passage.to) current.passage = passage;
        WordRichText rest = line.slice(start, line.raw().length());
        for (int i = 0; i < 2; i++) {
            Matcher level = LEVEL_TAG.matcher(rest.raw());
            if (level.find()) {
                current.level = level.group(1);
                rest = rest.slice(level.end(), rest.raw().length());
            }
            Matcher mark = MARK_TAG.matcher(rest.raw());
            if (mark.find()) {
                current.mark = mark.group(1);
                rest = rest.slice(mark.end(), rest.raw().length());
            }
        }
        if (rest.raw().isBlank()) return;
        int first = letter(rest.raw(), 'A', 0);
        if (first >= 0 && letter(rest.raw(), 'B', first + 1) >= 0) {
            if (first > 0) current.stem.append(rest.slice(0, first));
            options(rest.slice(first, rest.raw().length()));
        } else {
            current.stem.append(rest);
        }
    }

    private void body(WordRichText line, String raw) {
        Matcher answer = ANSWER.matcher(raw);
        if (answer.matches()) {
            current.answer = QuestionImportFile.parseCorrectAnswers(answer.group(1).replaceAll("(?iu)và", ","));
            return;
        }
        Matcher level = LEVEL.matcher(raw);
        if (level.matches()) {
            current.level = level.group(1);
            return;
        }
        Matcher mark = MARK.matcher(raw);
        if (mark.matches()) {
            current.mark = mark.group(1);
            return;
        }
        if (current.options.size() >= 2 && KEY_HEADING.matcher(raw).matches()) {
            readingKey = true;
            return;
        }
        if (SOLUTION.matcher(raw).matches()) {
            current.closed = true;
            current.warnings.add("Phần lời giải không được nhập.");
            return;
        }
        if (current.closed) return;
        if (current.options.size() >= 2 && HEADING.matcher(raw).matches()) {
            current.closed = true;
            return;
        }
        current.problems.addAll(line.problems());
        if (letter(raw, (char) ('A' + current.options.size()), 0) == firstVisible(raw)) {
            options(line);
        } else if (current.options.isEmpty()) {
            current.stem.appendLine(line);
        } else if (line.plain().isEmpty()) {
            // Hình đặt riêng một dòng sau các phương án là hình của câu hỏi.
            current.stem.appendLine(line);
        } else {
            current.options.get(current.options.size() - 1).appendLine(line);
        }
    }

    private void options(WordRichText line) {
        String raw = line.raw();
        int start = letter(raw, (char) ('A' + current.options.size()), 0);
        while (start >= 0) {
            int position = current.options.size() + 1;
            int next = position >= ImportedQuestion.MAX_OPTIONS ? -1 : letter(raw, (char) ('A' + position), start + 1);
            int letterIndex = raw.charAt(start) == '*' ? start + 1 : start;
            int contentStart = separator(raw, letterIndex) + 1;
            int end = next < 0 ? raw.length() : next;
            WordRichText option = line.slice(contentStart, end);
            if (letterIndex > start) current.starred.add(String.valueOf(position));
            if (line.isMarked(letterIndex) || isFullyMarked(line, contentStart, end)) current.marked.add(String.valueOf(position));
            current.options.add(option);
            start = next;
        }
    }

    private static int separator(String raw, int letterIndex) {
        int index = letterIndex + 1;
        while (raw.charAt(index) == ' ') index++;
        return index;
    }

    private static boolean isFullyMarked(WordRichText line, int start, int end) {
        boolean any = false;
        for (int i = start; i < end; i++) {
            if (Character.isWhitespace(line.raw().charAt(i))) continue;
            if (!line.isMarked(i)) return false;
            any = true;
        }
        return any;
    }

    private static int firstVisible(String raw) {
        for (int i = 0; i < raw.length(); i++) if (!Character.isWhitespace(raw.charAt(i))) return i;
        return -2;
    }

    /** Vị trí của nhãn phương án "B." đứng đầu dòng hoặc sau khoảng trắng và không nằm trong công thức; -1 nếu không có. */
    private static int letter(String raw, char letter, int from) {
        Matcher matcher = Pattern.compile("(?<=^|\\s)\\*?" + letter + "\\s?[.)]").matcher(raw);
        int start = from;
        while (start <= raw.length() && matcher.find(start)) {
            if (raw.substring(0, matcher.start()).chars().filter(c -> c == '$').count() % 2 == 0) return matcher.start();
            start = matcher.end();
        }
        return -1;
    }

    List<ImportedQuestion> finish() {
        return drafts.stream().map(this::toQuestion).toList();
    }

    private ImportedQuestion toQuestion(Draft draft) {
        ImportedQuestion question = new ImportedQuestion(draft.number);
        question.getErrors().addAll(draft.problems);
        question.getWarnings().addAll(draft.warnings);
        question.setImage(WordQuestionImporter.firstImage(draft.stem, question));
        String content = draft.stem.plain();
        if (draft.passage != null) {
            question.getErrors().addAll(draft.passage.problems());
            content = (draft.passage.text().plain() + "\n\n" + content).trim();
            ImportedImage image = WordQuestionImporter.firstImage(draft.passage.text(), question);
            if (question.getImage() == null) question.setImage(image);
            else if (image != null) question.getWarnings().add("Câu đã có hình riêng nên hình của ngữ liệu bị bỏ qua.");
        }
        question.setContent(content);
        question.setLevelFrom(draft.level);
        question.setMarkFrom(draft.mark);
        Set<String> correct = !draft.answer.isEmpty() ? draft.answer
                : !draft.starred.isEmpty() ? draft.starred
                // Mọi phương án cùng được tô màu là kiểu trình bày, không phải đánh dấu đáp án.
                : !draft.marked.isEmpty() && draft.marked.size() < draft.options.size() ? draft.marked
                : key.getOrDefault(draft.number, Set.of());
        question.setOptions(draft.options.stream().map(option -> WordQuestionImporter.option(option, question)).toList(), correct);
        question.validate();
        return question;
    }
}
