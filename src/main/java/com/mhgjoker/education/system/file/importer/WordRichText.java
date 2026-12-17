package com.mhgjoker.education.system.file.importer;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/** Văn bản Word kèm vị trí ảnh và các ký tự được đánh dấu (gạch chân, tô màu) để nhận đáp án đúng. */
final class WordRichText {
    private static final char IMAGE = '\uFFFC';

    private final StringBuilder text = new StringBuilder();
    private final BitSet marked = new BitSet();
    private final List<ImportedImage> images = new ArrayList<>();
    private final List<String> problems = new ArrayList<>();

    void append(String value, boolean isMarked) {
        if (isMarked) marked.set(text.length(), text.length() + value.length());
        text.append(value.replace(IMAGE, ' '));
    }

    void append(ImportedImage image) {
        text.append(IMAGE);
        images.add(image);
    }

    void append(WordRichText other) {
        int offset = text.length();
        text.append(other.text);
        other.marked.stream().forEach(index -> marked.set(offset + index));
        images.addAll(other.images);
        problems.addAll(other.problems);
    }

    void appendLine(WordRichText other) {
        if (!text.isEmpty()) text.append('\n');
        append(other);
    }

    void problem(String message) {
        problems.add(message);
    }

    /** Chỉ phần đầu tiên cắt ra mang theo lỗi đọc, để một lỗi không bị báo nhiều lần. */
    WordRichText slice(int start, int end) {
        WordRichText result = new WordRichText();
        int firstImage = (int) text.chars().limit(start).filter(c -> c == IMAGE).count();
        result.text.append(text, start, end);
        marked.stream().filter(index -> index >= start && index < end).forEach(index -> result.marked.set(index - start));
        int count = (int) result.text.chars().filter(c -> c == IMAGE).count();
        result.images.addAll(images.subList(firstImage, firstImage + count));
        if (start == 0) result.problems.addAll(problems);
        return result;
    }

    List<WordRichText> lines() {
        List<WordRichText> result = new ArrayList<>();
        int start = 0;
        for (int i = 0; i <= text.length(); i++) {
            if (i == text.length() || text.charAt(i) == '\n') {
                result.add(slice(start, i));
                start = i + 1;
            }
        }
        return result;
    }

    boolean isMarked(int index) {
        return marked.get(index);
    }

    /** Chuỗi gốc, cùng chỉ số với slice/isMarked. */
    String raw() {
        return text.toString();
    }

    String plain() {
        return text.toString().replace(String.valueOf(IMAGE), "").replaceAll("[\\t ]+", " ")
                .replaceAll(" ?\\n ?", "\n").replaceAll("\\n{3,}", "\n\n").trim();
    }

    List<ImportedImage> images() {
        return images;
    }

    List<String> problems() {
        return problems;
    }
}
