package com.haidan.carpetdan;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Shared helper for scoped player-name completion.
 *
 * <p>A name suggestion has to be quoted when it contains characters that Brigadier does not
 * accept in an unquoted word. The quoting must happen at the name argument itself, not globally:
 * global quoting changes completion in unrelated commands and cannot tell what argument is being
 * completed. This helper therefore wraps one specific {@link SuggestionProvider}, decodes the
 * (possibly quoted or escaped) token the user is typing, asks the provider for matches, and
 * re-encodes only those matches with Brigadier's own quoting routine.</p>
 */
public final class SuggestionText {
    private SuggestionText() {
    }

    /**
     * Wraps a provider for a player-name argument. The delegate sees the decoded prefix and the
     * returned suggestions keep their tooltips and are mapped back to the original token range.
     */
    public static <S> SuggestionProvider<S> quotingNameProvider(SuggestionProvider<S> delegate) {
        return (context, builder) -> {
            String raw = builder.getRemaining();
            DecodedToken decoded = decode(raw);
            SuggestionsBuilder decodedBuilder = new SuggestionsBuilder(decoded.text(), 0);
            CompletableFuture<Suggestions> future = delegate.getSuggestions(context, decodedBuilder);
            if (future == null) {
                return CompletableFuture.completedFuture(builder.build());
            }
            return future.thenApply(suggestions -> requote(suggestions, builder, decoded, raw.length()));
        };
    }

    /**
     * Suggests all names whose decoded lowercase prefix matches any dot/underscore/hyphen-separated
     * part of the candidate (the same matching rule as {@code SharedSuggestionProvider.suggest}).
     */
    public static void suggestMatching(Iterable<String> names, SuggestionsBuilder builder) {
        String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (String name : names) {
            if (namesMatch(prefix, name.toLowerCase(Locale.ROOT))) {
                builder.suggest(name);
            }
        }
    }

    private static boolean namesMatch(String prefix, String candidate) {
        int start = 0;
        while (!candidate.startsWith(prefix, start)) {
            int splitter = indexOfSplitter(candidate, start);
            if (splitter < 0) {
                return false;
            }
            start = splitter + 1;
        }
        return true;
    }

    private static int indexOfSplitter(String value, int from) {
        for (int i = from; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '.' || c == '_' || c == '-') {
                return i;
            }
        }
        return -1;
    }

    private static Suggestions requote(Suggestions suggestions, SuggestionsBuilder rawBuilder,
                                       DecodedToken decoded, int rawLength) {
        if (suggestions == null) {
            return null;
        }
        int rawStart = rawBuilder.getStart();
        int decodedLength = decoded.text().length();
        List<Suggestion> result = new ArrayList<>(suggestions.getList().size());
        for (Suggestion suggestion : suggestions.getList()) {
            int start = decodedBoundary(decoded, suggestion.getRange().getStart(), decodedLength);
            int end = decodedBoundary(decoded, suggestion.getRange().getEnd(), decodedLength);
            StringRange range = StringRange.between(rawStart + start, rawStart + end);
            result.add(new Suggestion(range, StringArgumentType.escapeIfRequired(suggestion.getText()),
                    suggestion.getTooltip()));
        }
        return new Suggestions(StringRange.between(rawStart, rawStart + rawLength), result);
    }

    private static int decodedBoundary(DecodedToken decoded, int index, int decodedLength) {
        return decoded.boundaries()[Math.max(0, Math.min(index, decodedLength))];
    }

    /**
     * Decodes the token exactly as visibly typed. Quoted input may be unfinished (the user is
     * still tab-completing it). The boundary array maps each decoded prefix length back to the
     * raw offset so suggestion ranges still replace the whole raw token.
     */
    private static DecodedToken decode(String raw) {
        if (raw.isEmpty()) {
            return new DecodedToken("", new int[]{0});
        }
        char quote = raw.charAt(0);
        if (quote != '"' && quote != '\'') {
            int[] boundaries = new int[raw.length() + 1];
            for (int i = 0; i <= raw.length(); i++) {
                boundaries[i] = i;
            }
            return new DecodedToken(raw, boundaries);
        }

        StringBuilder text = new StringBuilder(raw.length());
        int[] boundaries = new int[raw.length() + 1];
        boundaries[0] = 0;
        int decodedLength = 0;
        int i = 1;
        while (i < raw.length()) {
            char c = raw.charAt(i);
            if (c == '\\' && i + 1 < raw.length()) {
                text.append(raw.charAt(i + 1));
                i += 2;
            } else if (c == quote) {
                i++;
                break;
            } else {
                // Also handles a dangling backslash as a literal character.
                text.append(c);
                i++;
            }
            boundaries[++decodedLength] = i;
        }
        boundaries[decodedLength] = raw.length();
        int[] result = new int[decodedLength + 1];
        System.arraycopy(boundaries, 0, result, 0, result.length);
        return new DecodedToken(text.toString(), result);
    }

    private record DecodedToken(String text, int[] boundaries) {
    }
}
