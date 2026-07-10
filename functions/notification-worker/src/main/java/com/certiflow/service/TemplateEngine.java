package com.certiflow.service;

import java.util.Map;
import java.util.regex.Pattern;

public class TemplateEngine {

    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\{\\{\\s*(\\w+)\\s*}}");

    public String render(String template, Map<String, String> variables) {
        if (template == null) return "";

        var matcher = VARIABLE_PATTERN.matcher(template);
        var result = new StringBuffer(template.length());

        while (matcher.find()) {
            var variableName = matcher.group(1);
            var replacement = variables.getOrDefault(variableName, "");
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);

        return result.toString();
    }

    public boolean hasUnresolvedVariables(String rendered) {
        return VARIABLE_PATTERN.matcher(rendered).find();
    }

    private static class Matcher {
        static String quoteReplacement(String s) {
            if (s.indexOf('\\') == -1 && s.indexOf('$') == -1) return s;
            var sb = new StringBuilder(s.length());
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c == '\\' || c == '$') sb.append('\\');
                sb.append(c);
            }
            return sb.toString();
        }
    }
}
