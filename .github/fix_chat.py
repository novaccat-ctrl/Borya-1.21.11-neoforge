from pathlib import Path

p = Path("src/main/java/com/borya/dialogue/BoryaChatParser.java")
text = p.read_text(encoding="utf-8")

old = '''    public static boolean isAddressedToBorya(String normalized) {
        return normalized.contains("боря")
                || normalized.contains("борь")
                || normalized.contains("борис")
                || normalized.contains("борик")
                || normalized.contains("борян")
                || normalized.contains("котик")
                || normalized.contains("котя")
                || normalized.contains("киса")
                || normalized.matches(".*\\\\bкот\\\\b.*");
    }'''

new = '''    public static boolean isAddressedToBorya(String normalized) {
        String padded = " " + normalized + " ";
        return normalized.contains("боря")
                || normalized.contains("борь")
                || normalized.contains("борис")
                || normalized.contains("борик")
                || normalized.contains("борян")
                || normalized.contains("котик")
                || normalized.contains("котя")
                || normalized.contains("киса")
                || padded.contains(" кот ")
                || padded.contains(" кота ")
                || padded.contains(" коту ");
    }'''

assert old in text, "Method not found in BoryaChatParser.java"
p.write_text(text.replace(old, new, 1), encoding="utf-8")
print("Fixed BoryaChatParser.java!")