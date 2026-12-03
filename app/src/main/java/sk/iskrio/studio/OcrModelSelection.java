package sk.iskrio.studio;

/** Conservative language evidence selects a measured model; it never rewrites text. */
final class OcrModelSelection {
    static String precision(String text) {
        String s=text.toLowerCase(java.util.Locale.ROOT);
        for(int at=0;at<s.length();){int cp=s.codePointAt(at);at+=Character.charCount(cp);if(Character.isLetter(cp)&&Character.UnicodeScript.of(cp)!=Character.UnicodeScript.LATIN)return null;}
        boolean czech=contains(s,"řěů"),polish=contains(s,"łńśźżęą"),slovak=contains(s,"ľĺŕô");
        boolean german=s.indexOf('ß')>=0||contains(s,"öü")&&s.matches("(?s).*\\b(und|aus|die|der|das|ist|für)\\b.*");
        if((czech?1:0)+(polish?1:0)+(german?1:0)!=1||slovak)return null;
        return czech?"CzechBest":polish?"PolishBest":"GermanBest";
    }
    private static boolean contains(String s,String letters){for(int i=0;i<letters.length();i++)if(s.indexOf(letters.charAt(i))>=0)return true;return false;}
    private OcrModelSelection(){}
}
