import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes the task list as JSON. Hand-rolled parser/writer so the
 * project has zero external dependencies.
 */
public class TaskStorage {

    public static void save(List<Task> tasks, Path file) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < tasks.size(); i++) {
            Task t = tasks.get(i);
            sb.append("  {\"text\": ")
              .append(quote(t.getText()))
              .append(", \"done\": ")
              .append(t.isDone())
              .append("}");
            if (i < tasks.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("]\n");
        Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    public static List<Task> load(Path file) throws IOException {
        List<Task> tasks = new ArrayList<>();
        if (!Files.exists(file)) {
            return tasks;
        }
        String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        JsonParser parser = new JsonParser(content);
        parser.skipWhitespace();
        if (parser.peek() != '[') {
            return tasks;
        }
        parser.next();
        parser.skipWhitespace();
        if (parser.peek() == ']') {
            parser.next();
            return tasks;
        }
        while (true) {
            parser.skipWhitespace();
            Task task = parseTaskObject(parser);
            if (task != null) {
                tasks.add(task);
            }
            parser.skipWhitespace();
            char c = parser.peek();
            if (c == ',') {
                parser.next();
                continue;
            } else if (c == ']') {
                parser.next();
                break;
            } else {
                break;
            }
        }
        return tasks;
    }

    private static Task parseTaskObject(JsonParser parser) {
        parser.skipWhitespace();
        if (parser.peek() != '{') {
            return null;
        }
        parser.next();
        String text = "";
        boolean done = false;
        while (true) {
            parser.skipWhitespace();
            if (parser.peek() == '}') {
                parser.next();
                break;
            }
            String key = parser.parseString();
            parser.skipWhitespace();
            parser.expect(':');
            parser.skipWhitespace();
            if (key.equals("text")) {
                text = parser.parseString();
            } else if (key.equals("done")) {
                done = parser.parseBoolean();
            } else {
                parser.skipValue();
            }
            parser.skipWhitespace();
            if (parser.peek() == ',') {
                parser.next();
            }
        }
        return new Task(text, done);
    }

    private static String quote(String s) {
        StringBuilder sb = new StringBuilder();
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    /** Minimal hand-rolled JSON cursor, only as capable as this file's format needs. */
    private static class JsonParser {
        private final String s;
        private int pos = 0;

        JsonParser(String s) {
            this.s = s;
        }

        char peek() {
            return pos < s.length() ? s.charAt(pos) : '\0';
        }

        char next() {
            return s.charAt(pos++);
        }

        void skipWhitespace() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) {
                pos++;
            }
        }

        void expect(char c) {
            if (peek() == c) {
                next();
            }
        }

        String parseString() {
            skipWhitespace();
            if (peek() != '"') {
                return "";
            }
            next();
            StringBuilder sb = new StringBuilder();
            while (pos < s.length() && peek() != '"') {
                char c = next();
                if (c == '\\' && pos < s.length()) {
                    char esc = next();
                    switch (esc) {
                        case '"': sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case '/': sb.append('/'); break;
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'u':
                            if (pos + 4 <= s.length()) {
                                String hex = s.substring(pos, pos + 4);
                                sb.append((char) Integer.parseInt(hex, 16));
                                pos += 4;
                            }
                            break;
                        default: sb.append(esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            if (peek() == '"') {
                next();
            }
            return sb.toString();
        }

        boolean parseBoolean() {
            if (s.startsWith("true", pos)) {
                pos += 4;
                return true;
            } else if (s.startsWith("false", pos)) {
                pos += 5;
                return false;
            }
            return false;
        }

        void skipValue() {
            skipWhitespace();
            char c = peek();
            if (c == '"') {
                parseString();
            } else if (c == '{') {
                int depth = 0;
                do {
                    char ch = next();
                    if (ch == '{') depth++;
                    if (ch == '}') depth--;
                } while (depth > 0 && pos < s.length());
            } else if (c == '[') {
                int depth = 0;
                do {
                    char ch = next();
                    if (ch == '[') depth++;
                    if (ch == ']') depth--;
                } while (depth > 0 && pos < s.length());
            } else {
                while (pos < s.length() && ",}]".indexOf(peek()) == -1) {
                    next();
                }
            }
        }
    }
}
