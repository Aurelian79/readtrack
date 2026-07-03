package com.readtrack.reading.service;

import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class QuickLogParser {

    private static final Pattern NUMBER = Pattern.compile("(\\d+)");
    private static final int MAX_QUICKLOG_NUMBER = 100000;

    public ParsedQuickLog parse(String text) {
        String normalizedText = text.toLowerCase();
        int amount = firstNumber(normalizedText);
        if (amount <= 0) {
            throw new IllegalArgumentException("Quick log must include a positive number");
        }
        if (amount > MAX_QUICKLOG_NUMBER) {
            throw new IllegalArgumentException("Quick log number is too large");
        }

        boolean isTimeEntry = normalizedText.contains("minute")
                || normalizedText.contains("min")
                || normalizedText.contains("hour");
        int durationMinutes = normalizedText.contains("hour") ? amount * 60 : (isTimeEntry ? amount : 30);
        int pagesRead = isTimeEntry ? 0 : amount;
        return new ParsedQuickLog(durationMinutes, pagesRead);
    }

    private int firstNumber(String text) {
        Matcher matcher = NUMBER.matcher(text);
        if (!matcher.find()) {
            return 0;
        }
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException ex) {
            return MAX_QUICKLOG_NUMBER + 1;
        }
    }

    public record ParsedQuickLog(int durationMinutes, int pagesRead) {
    }
}
