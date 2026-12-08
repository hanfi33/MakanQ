package makanq.ai;

/**
 * What an AI feature returns to the screen: the AI (or fallback) text, a
 * label saying where it came from, and any structured suggestions.
 */
public class AdviceResult {

    private final String text;
    private final boolean aiGenerated;
    private final String notice;
    private final Suggestion[] suggestions;

    /**
     * @param text        the message to show the user
     * @param aiGenerated true if the text came from the AI model
     * @param notice      fallback explanation (empty when the AI worked)
     * @param suggestions structured suggestions (may be empty)
     */
    public AdviceResult(String text, boolean aiGenerated, String notice, Suggestion[] suggestions) {
        this.text = text;
        this.aiGenerated = aiGenerated;
        this.notice = notice;
        this.suggestions = suggestions;
    }

    public String getText() {
        return text;
    }

    public boolean isAiGenerated() {
        return aiGenerated;
    }

    /** @return "AI-generated (ILMU)" or "Smart rules (offline)" */
    public String getSourceLabel() {
        return aiGenerated ? "AI-generated (ILMU)" : "Smart rules (offline)";
    }

    public String getNotice() {
        return notice;
    }

    public Suggestion[] getSuggestions() {
        return suggestions;
    }
}
