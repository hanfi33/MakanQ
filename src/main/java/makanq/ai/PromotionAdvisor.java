package makanq.ai;

import java.time.LocalDateTime;
import makanq.data.DataStore;
import makanq.exception.AIServiceException;
import makanq.exception.InvalidInputException;
import makanq.exception.UnauthorizedActionException;
import makanq.model.Promotion;
import makanq.model.Stall;
import makanq.model.StallOwner;
import makanq.service.AppClock;
import makanq.service.PromotionService;

/**
 * The stall owner's AI promotion feature (Track 5).
 *
 * Step 1: SalesAnalyzer turns 14 days of orders into numbers + suggestions.
 * Step 2: those numbers are sent through AIHelper.ask() so the ILMU model can
 *         write friendly promotion ideas.
 * Step 3: if AIHelper throws AIServiceException, we catch it and show the
 *         smart-rule sentences instead, with a clear fallback notice.
 * Every AI reply shown is saved to ai_log.txt.
 */
public class PromotionAdvisor {

    private final DataStore store;
    private final SalesAnalyzer analyzer;
    private final AIHelper ai;
    private final PromotionService promotionService;
    private final AppClock clock;

    public PromotionAdvisor(DataStore store, AIHelper ai, PromotionService promotionService, AppClock clock) {
        this.store = store;
        this.analyzer = new SalesAnalyzer(store);
        this.ai = ai;
        this.promotionService = promotionService;
        this.clock = clock;
    }

    /**
     * Produces promotion advice for the owner's stall.
     * Never throws: if the AI fails, the smart-rule fallback is returned.
     */
    public AdviceResult getAdvice(StallOwner owner) {
        Stall stall = store.findStallById(owner.getStallId());
        if (stall == null) {
            return new AdviceResult("Your account is not linked to a stall.", false, "", new Suggestion[0]);
        }
        ItemStats[] stats = analyzer.analyze(stall.getId(), clock.today());
        Suggestion[] suggestions = analyzer.suggest(stall.getId(), clock.today());
        String fallbackText = buildFallbackText(suggestions);

        try {
            String reply = ai.ask(buildPrompt(stall, stats, suggestions));
            AILogger.log(owner.getUsername(), "Promotion suggestions", ai.getModel(), reply);
            return new AdviceResult(reply, true, "", suggestions);
        } catch (AIServiceException e) {
            // AI fallback: explain what happened and keep the feature useful
            String notice = "AI service unavailable (" + e.getMessage() + ") - showing smart-rule suggestions instead.";
            return new AdviceResult(fallbackText, false, notice, suggestions);
        }
    }

    /**
     * Turns a suggestion into a real promotion (one confirmation in the UI).
     * The time window is today; if it has already passed, tomorrow.
     */
    public Promotion createFromSuggestion(StallOwner owner, Suggestion s)
            throws InvalidInputException, UnauthorizedActionException {
        LocalDateTime now = clock.now();
        LocalDateTime start = clock.today().atTime(s.getWindowStart());
        LocalDateTime end = clock.today().atTime(s.getWindowEnd());
        if (!end.isAfter(now)) { // window over for today -> use tomorrow
            start = start.plusDays(1);
            end = end.plusDays(1);
        } else if (start.isBefore(now)) {
            start = now; // window already started -> begin now
        }
        return promotionService.createPromotion(owner, s.getItemId(), s.getPercentOff(), start, end,
                true, s.getPortionsSaved());
    }

    /** Builds the prompt with the real sales numbers for the AI model. */
    private String buildPrompt(Stall stall, ItemStats[] stats, Suggestion[] suggestions) {
        StringBuilder sb = new StringBuilder();
        sb.append("You advise a small food stall on a Malaysian university campus.\n");
        sb.append("Stall: ").append(stall.getName()).append(" (open ").append(stall.getHoursText()).append(")\n");
        sb.append("Sales data for the last 14 days:\n");
        for (int i = 0; i < stats.length; i++) {
            sb.append("- ").append(stats[i].toSummaryLine()).append("\n");
        }
        sb.append("Our rule-based analysis found:\n");
        for (int i = 0; i < suggestions.length; i++) {
            sb.append("- [").append(suggestions[i].getType()).append("] ")
                    .append(suggestions[i].getActionText()).append(". ")
                    .append(suggestions[i].getReason()).append("\n");
        }
        int saved = 0;
        for (int i = 0; i < suggestions.length; i++) {
            saved += suggestions[i].getPortionsSaved();
        }
        sb.append("Estimated portions saved per day if applied: ").append(saved).append("\n\n");
        sb.append("Task: Give exactly 3 promotion ideas for the stall owner, numbered 1-3, each under 40 words, ");
        sb.append("in friendly Malaysian-campus English (a little 'lah' is fine). Use the real item names, ");
        sb.append("prices and times above. Then add one final sentence about how much food waste this saves ");
        sb.append("(SDG 12). Plain text only.");
        return sb.toString();
    }

    /** Template sentences built from the smart rules (used when the AI is offline). */
    private String buildFallbackText(Suggestion[] suggestions) {
        if (suggestions.length == 0) {
            return "Your sales look balanced - no promotion needed right now. Check again after more orders.";
        }
        StringBuilder sb = new StringBuilder();
        int saved = 0;
        for (int i = 0; i < suggestions.length; i++) {
            Suggestion s = suggestions[i];
            sb.append(i + 1).append(". ").append(s.getActionText()).append(" - ").append(s.getReason()).append("\n");
            saved += s.getPortionsSaved();
        }
        sb.append("\nApplying these could save about ").append(saved)
                .append(" portion(s) of food from the bin each day (SDG 12).");
        return sb.toString();
    }
}
