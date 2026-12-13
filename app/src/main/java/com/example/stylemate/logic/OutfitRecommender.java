package com.example.stylemate.logic;

import com.example.stylemate.data.WardrobeDao;
import com.example.stylemate.model.DayForecast;
import com.example.stylemate.model.Garment;
import com.example.stylemate.model.OutfitRecommendation;
import com.example.stylemate.model.PackingItem;
import com.example.stylemate.model.WeatherInfo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Rule-based outfit scoring engine ported from the StyleMate web prototype.
 * Scores combinations using weather comfort, occasion fit, color harmony,
 * garment rotation, and user feedback (like / save / dislike).
 */
public class OutfitRecommender {
    public static final String[] OCCASIONS = {
            "COMMUTE", "EVERYDAY", "WEEKEND", "DATE", "TRAVEL", "SPORT"
    };

    private static final Set<String> NEUTRAL_COLORS = new HashSet<>(Arrays.asList(
            "Black", "White", "Cream", "Beige", "Sand", "Charcoal", "Gray", "Navy"
    ));

    private static final Map<String, Integer> CATEGORY_ORDER = new HashMap<>();
    static {
        CATEGORY_ORDER.put(Garment.CAT_DRESS, 0);
        CATEGORY_ORDER.put(Garment.CAT_TOP, 1);
        CATEGORY_ORDER.put(Garment.CAT_BOTTOM, 2);
        CATEGORY_ORDER.put(Garment.CAT_OUTERWEAR, 3);
        CATEGORY_ORDER.put(Garment.CAT_SHOES, 4);
        CATEGORY_ORDER.put(Garment.CAT_ACCESSORY, 5);
    }

    public static List<OutfitRecommendation> recommend(
            List<Garment> wardrobe,
            String occasion,
            WeatherInfo weather,
            Map<String, String> feedbackMap,
            Set<String> savedKeys,
            List<String> styleKeywords,
            int limit) {
        return recommend(wardrobe, occasion, weather, feedbackMap, savedKeys, styleKeywords, limit, false);
    }

    public static List<OutfitRecommendation> recommend(
            List<Garment> wardrobe,
            String occasion,
            WeatherInfo weather,
            Map<String, String> feedbackMap,
            Set<String> savedKeys,
            List<String> styleKeywords,
            int limit,
            boolean indoorAcMode) {

        if (wardrobe == null || wardrobe.isEmpty()) {
            return Collections.emptyList();
        }
        List<Garment> cleanWardrobe = new ArrayList<>();
        for (Garment g : wardrobe) {
            if (!g.isInLaundry()) {
                cleanWardrobe.add(g);
            }
        }
        if (cleanWardrobe.isEmpty()) {
            return Collections.emptyList();
        }

        String safeOccasion = (occasion == null || occasion.isEmpty()) ? "COMMUTE" : occasion;
        double tempC = weather != null ? weather.getTemperatureC() : 20.0;
        boolean raining = weather != null && weather.isRaining();
        long now = System.currentTimeMillis();

        List<Garment> tops = rankByWeatherAndRotation(filterByCategory(cleanWardrobe, Garment.CAT_TOP), tempC, now);
        List<Garment> bottoms = rankByWeatherAndRotation(filterByCategory(cleanWardrobe, Garment.CAT_BOTTOM), tempC, now);
        List<Garment> dresses = rankByWeatherAndRotation(filterByCategory(cleanWardrobe, Garment.CAT_DRESS), tempC, now);
        List<Garment> outerwear = rankOuterwear(filterByCategory(cleanWardrobe, Garment.CAT_OUTERWEAR), tempC, indoorAcMode, now);
        List<Garment> shoes = rankByWeatherAndRotation(filterByCategory(cleanWardrobe, Garment.CAT_SHOES), tempC, now);
        List<Garment> accessories = rankByWeatherAndRotation(filterByCategory(cleanWardrobe, Garment.CAT_ACCESSORY), tempC, now);

        int maxTops = Math.min(5, tops.size());
        int maxBottoms = Math.min(5, bottoms.size());
        int maxDresses = Math.min(3, dresses.size());

        List<OutfitRecommendation> candidates = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();
        int comboIndex = 0;

        for (int t = 0; t < maxTops; t++) {
            for (int b = 0; b < maxBottoms; b++) {
                Garment top = tops.get(t);
                Garment bottom = bottoms.get(b);
                List<Garment> base = new ArrayList<>();
                base.add(top);
                base.add(bottom);

                List<String> anchors = Arrays.asList(top.getColor(), bottom.getColor());
                List<Garment> combo = assembleOutfit(
                        base,
                        shouldIncludeOuterwear(safeOccasion, tempC, raining, indoorAcMode, comboIndex)
                                ? pickMatchingPiece(outerwear, anchors, comboIndex, raining) : null,
                        pickMatchingPiece(shoes, anchors, comboIndex, raining),
                        shouldIncludeAccessory(safeOccasion, comboIndex)
                                ? pickMatchingPiece(accessories, anchors, comboIndex, false) : null
                );

                OutfitRecommendation rec = evaluateOutfit(
                        combo, safeOccasion, tempC, raining, feedbackMap, savedKeys, styleKeywords, now, comboIndex, indoorAcMode);
                if (seenKeys.add(rec.getOutfitKey())) {
                    candidates.add(rec);
                }
                comboIndex++;
            }
        }

        for (int d = 0; d < maxDresses; d++) {
            Garment dress = dresses.get(d);
            List<Garment> base = new ArrayList<>();
            base.add(dress);
            List<String> anchors = Collections.singletonList(dress.getColor());
            List<Garment> combo = assembleOutfit(
                    base,
                    shouldIncludeOuterwear(safeOccasion, tempC, raining, indoorAcMode, comboIndex)
                            ? pickMatchingPiece(outerwear, anchors, comboIndex, raining) : null,
                    pickMatchingPiece(shoes, anchors, comboIndex, raining),
                    shouldIncludeAccessory(safeOccasion, comboIndex)
                            ? pickMatchingPiece(accessories, anchors, comboIndex, false) : null
            );

            OutfitRecommendation rec = evaluateOutfit(
                    combo, safeOccasion, tempC, raining, feedbackMap, savedKeys, styleKeywords, now, comboIndex, indoorAcMode);
            if (seenKeys.add(rec.getOutfitKey())) {
                candidates.add(rec);
            }
            comboIndex++;
        }

        Collections.sort(candidates, new Comparator<OutfitRecommendation>() {
            @Override
            public int compare(OutfitRecommendation a, OutfitRecommendation b) {
                int scoreDiff = Integer.compare(b.getScore(), a.getScore());
                if (scoreDiff != 0) return scoreDiff;
                return a.getTitle().compareToIgnoreCase(b.getTitle());
            }
        });

        // Encourage variety so the top recommendations do not repeat the exact same top or dress
        List<OutfitRecommendation> diverse = new ArrayList<>();
        Set<Long> usedLeadIds = new HashSet<>();
        for (OutfitRecommendation rec : candidates) {
            if (diverse.size() >= limit) break;
            long leadId = rec.getGarments().isEmpty() ? -1L : rec.getGarments().get(0).getId();
            if (!rec.isDisliked() && usedLeadIds.add(leadId)) {
                diverse.add(rec);
            }
        }
        for (OutfitRecommendation rec : candidates) {
            if (diverse.size() >= limit) break;
            if (!diverse.contains(rec)) {
                diverse.add(rec);
            }
        }
        return diverse;
    }

    public static OutfitRecommendation evaluateOutfit(
            List<Garment> combo,
            String occasion,
            double tempC,
            boolean raining,
            Map<String, String> feedbackMap,
            Set<String> savedKeys,
            List<String> styleKeywords,
            long nowMillis,
            int tipSeed) {
        return evaluateOutfit(combo, occasion, tempC, raining, feedbackMap, savedKeys,
                styleKeywords, nowMillis, tipSeed, false);
    }

    public static OutfitRecommendation evaluateOutfit(
            List<Garment> combo,
            String occasion,
            double tempC,
            boolean raining,
            Map<String, String> feedbackMap,
            Set<String> savedKeys,
            List<String> styleKeywords,
            long nowMillis,
            int tipSeed,
            boolean indoorAcMode) {

        OutfitRecommendation rec = new OutfitRecommendation();
        String key = buildOutfitKey(combo);
        rec.setOutfitKey(key);
        rec.setOccasion(occasion);
        rec.setGarments(combo);
        rec.setTitle(buildTitle(combo));

        int score = baseScoreForOccasion(occasion);
        List<String> reasons = new ArrayList<>();

        // 1. Weather, rain, and indoor AC compatibility
        int weatherFit = computeWeatherScore(combo, tempC, raining, indoorAcMode);
        score += weatherFit;
        boolean hasLightAcLayer = false;
        if (indoorAcMode) {
            for (Garment g : combo) {
                if (Garment.CAT_OUTERWEAR.equals(g.getCategory()) && g.getWarmth() <= 3) {
                    hasLightAcLayer = true;
                    break;
                }
            }
        }
        if (indoorAcMode && hasLightAcLayer && tempC >= 22.0) {
            reasons.add("Includes a removable light layer for cold MUST classroom / library AC.");
        } else if (weatherFit >= 5) {
            reasons.add(raining
                    ? "Practical for rainy weather (" + Math.round(tempC) + "°C) with easier-care pieces."
                    : "Warmth level fits today's " + Math.round(tempC) + "°C temperature.");
        } else if (weatherFit < 0) {
            reasons.add("Slightly heavy or light for " + Math.round(tempC) + "°C; adjust layers if needed.");
        }

        // 2. Color palette harmony
        Set<String> palette = new LinkedHashSet<>();
        boolean hasNeutral = false;
        for (Garment g : combo) {
            palette.add(g.getColor());
            if (NEUTRAL_COLORS.contains(g.getColor())) {
                hasNeutral = true;
            }
        }
        if (hasNeutral) score += 3;
        if (palette.size() <= 3) {
            score += 4;
            reasons.add("Controlled " + palette.size() + "-color palette keeps the look clean.");
        } else {
            score += 1;
            reasons.add("Layered color mix adds contrast across the outfit.");
        }

        // 3. Occasion tag alignment
        List<String> targetTags = preferredTagsForOccasion(occasion);
        boolean tagMatched = false;
        for (Garment g : combo) {
            for (String tag : g.getTagList()) {
                if (targetTags.contains(tag.toLowerCase(Locale.US))) {
                    tagMatched = true;
                    break;
                }
            }
            if (tagMatched) break;
        }
        if (tagMatched) {
            score += 5;
            reasons.add("Garment tags match " + occasion.toLowerCase(Locale.US) + " styling.");
        }

        // 4. Wardrobe rotation boost for dormant pieces
        int dormantDaysTotal = 0;
        Garment dormantPiece = null;
        for (Garment g : combo) {
            int days = g.getDaysSinceLastWorn(nowMillis);
            dormantDaysTotal += Math.min(days, 60);
            if (days >= 30 && dormantPiece == null) {
                dormantPiece = g;
            }
        }
        score += Math.min(6, dormantDaysTotal / 35);
        if (dormantPiece != null) {
            reasons.add("Brings " + dormantPiece.getName() + " back into regular rotation.");
        }

        // 5. User style keywords
        if (styleKeywords != null && !styleKeywords.isEmpty()) {
            String haystack = buildHaystack(combo);
            int matched = 0;
            for (String kw : styleKeywords) {
                String clean = kw.trim().toLowerCase(Locale.US);
                if (!clean.isEmpty() && haystack.contains(clean)) {
                    matched++;
                }
            }
            if (matched > 0) {
                score += Math.min(6, matched * 2);
                reasons.add("Matches your saved style preferences.");
            }
        }

        // 6. Like / Dislike / Saved preference re-ranking
        boolean saved = savedKeys != null && savedKeys.contains(key);
        String fb = feedbackMap != null ? feedbackMap.get(key) : null;
        boolean liked = WardrobeDao.FEEDBACK_LIKED.equals(fb);
        boolean disliked = WardrobeDao.FEEDBACK_DISLIKED.equals(fb);

        if (saved) {
            score += 6;
            reasons.add(0, "Saved in your favorites, prioritized for quick reuse.");
        }
        if (liked) {
            score += 5;
            reasons.add(0, "Boosted based on your thumbs-up feedback.");
        }
        if (disliked) {
            score -= 22;
            reasons.add(0, "Downranked because you marked this combo to skip.");
        }

        rec.setSaved(saved);
        rec.setLiked(liked);
        rec.setDisliked(disliked);
        rec.setScore(Math.max(1, Math.min(100, score)));
        rec.setReasons(reasons.size() > 3 ? reasons.subList(0, 3) : reasons);
        String colorUnit = palette.size() == 1 ? "1 color" : (palette.size() + " colors");
        rec.setSummary(combo.size() + "-piece " + occasion.toLowerCase(Locale.US)
                + " outfit · " + colorUnit);
        rec.setStylingTip(stylingTipForOccasion(occasion, tipSeed));
        return rec;
    }

    public static String buildOutfitKey(List<Garment> garments) {
        List<String> keys = new ArrayList<>();
        for (Garment g : garments) {
            keys.add(g.getCode() != null && !g.getCode().isEmpty()
                    ? g.getCode() : String.valueOf(g.getId()));
        }
        Collections.sort(keys);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < keys.size(); i++) {
            if (i > 0) sb.append("|");
            sb.append(keys.get(i));
        }
        return sb.toString();
    }

    public static boolean seasonFitsTemperature(String season, double tempC) {
        if ("ALL_SEASON".equals(season) || season == null) return true;
        if (tempC <= 13.0) {
            return "WINTER".equals(season) || "AUTUMN".equals(season);
        }
        if (tempC <= 21.0) {
            return !"SUMMER".equals(season);
        }
        if (tempC <= 27.0) {
            return !"WINTER".equals(season);
        }
        return "SUMMER".equals(season) || "SPRING".equals(season);
    }

    private static int computeWeatherScore(List<Garment> combo, double tempC,
                                           boolean raining, boolean indoorAcMode) {
        int fitCount = 0;
        int warmthSum = 0;
        boolean hasOuterwear = false;
        int outerWarmth = 0;
        boolean riskyLightBottomInRain = false;

        for (Garment g : combo) {
            if (seasonFitsTemperature(g.getSeason(), tempC)) {
                fitCount++;
            } else if (indoorAcMode && Garment.CAT_OUTERWEAR.equals(g.getCategory()) && g.getWarmth() <= 3) {
                fitCount++;
            }
            warmthSum += g.getWarmth();
            if (Garment.CAT_OUTERWEAR.equals(g.getCategory())) {
                hasOuterwear = true;
                outerWarmth = g.getWarmth();
            }
            if (raining && Garment.CAT_BOTTOM.equals(g.getCategory())
                    && ("White".equalsIgnoreCase(g.getColor()) || "Cream".equalsIgnoreCase(g.getColor()))) {
                riskyLightBottomInRain = true;
            }
        }

        double avgWarmth = combo.isEmpty() ? 2.0 : (double) warmthSum / combo.size();
        int bonus = 0;
        if (fitCount == combo.size()) bonus += 5;
        else if (fitCount >= combo.size() - 1) bonus += 2;
        else bonus -= 4;

        if (tempC <= 15.0) {
            bonus += hasOuterwear ? 4 : -4;
            if (avgWarmth >= 3.0) bonus += 2;
        } else if (indoorAcMode && tempC >= 22.0) {
            if (hasOuterwear && outerWarmth <= 3) {
                bonus += 5;
            } else if (hasOuterwear) {
                bonus -= 2;
            } else {
                bonus -= 3;
            }
        } else if (tempC >= 27.0) {
            bonus += hasOuterwear ? -5 : 3;
            if (avgWarmth <= 2.0) bonus += 2;
        } else if (tempC <= 21.0 && hasOuterwear) {
            bonus += 2;
        }

        if (raining) {
            if (riskyLightBottomInRain) bonus -= 4;
            if (hasOuterwear) bonus += 2;
        }
        return bonus;
    }

    private static List<Garment> filterByCategory(List<Garment> all, String category) {
        List<Garment> out = new ArrayList<>();
        for (Garment g : all) {
            if (category.equals(g.getCategory())) {
                out.add(g);
            }
        }
        return out;
    }

    private static List<Garment> rankByWeatherAndRotation(List<Garment> items, final double tempC, final long now) {
        List<Garment> copy = new ArrayList<>(items);
        Collections.sort(copy, new Comparator<Garment>() {
            @Override
            public int compare(Garment a, Garment b) {
                int fitA = seasonFitsTemperature(a.getSeason(), tempC) ? 1 : 0;
                int fitB = seasonFitsTemperature(b.getSeason(), tempC) ? 1 : 0;
                if (fitA != fitB) return Integer.compare(fitB, fitA);
                int daysDiff = Integer.compare(b.getDaysSinceLastWorn(now), a.getDaysSinceLastWorn(now));
                if (daysDiff != 0) return daysDiff;
                return Integer.compare(a.getWearCount(), b.getWearCount());
            }
        });
        return copy;
    }

    private static Garment pickMatchingPiece(List<Garment> pool, final List<String> anchors,
                                             int comboIndex, final boolean raining) {
        if (pool.isEmpty()) return null;
        List<Garment> ranked = new ArrayList<>(pool);
        Collections.sort(ranked, new Comparator<Garment>() {
            @Override
            public int compare(Garment a, Garment b) {
                int scoreA = (anchors.contains(a.getColor()) ? 2 : 0)
                        + (NEUTRAL_COLORS.contains(a.getColor()) ? 1 : 0)
                        - (raining && "White".equals(a.getColor()) ? 2 : 0);
                int scoreB = (anchors.contains(b.getColor()) ? 2 : 0)
                        + (NEUTRAL_COLORS.contains(b.getColor()) ? 1 : 0)
                        - (raining && "White".equals(b.getColor()) ? 2 : 0);
                if (scoreA != scoreB) return Integer.compare(scoreB, scoreA);
                return Integer.compare(a.getWearCount(), b.getWearCount());
            }
        });
        return ranked.get(comboIndex % Math.min(3, ranked.size()));
    }

    private static List<Garment> rankOuterwear(List<Garment> items, final double tempC,
                                               final boolean indoorAcMode, final long now) {
        if (!indoorAcMode || tempC < 22.0) {
            return rankByWeatherAndRotation(items, tempC, now);
        }
        List<Garment> copy = new ArrayList<>(items);
        Collections.sort(copy, new Comparator<Garment>() {
            @Override
            public int compare(Garment a, Garment b) {
                int lightA = a.getWarmth() <= 3 ? 1 : 0;
                int lightB = b.getWarmth() <= 3 ? 1 : 0;
                if (lightA != lightB) return Integer.compare(lightB, lightA);
                return Integer.compare(a.getWarmth(), b.getWarmth());
            }
        });
        return copy;
    }

    private static boolean shouldIncludeOuterwear(String occasion, double tempC,
                                                  boolean raining, boolean indoorAcMode, int index) {
        if (indoorAcMode) return true;
        if (tempC >= 27.0) return false;
        if (tempC <= 18.0 || raining) return true;
        if ("COMMUTE".equals(occasion) || "TRAVEL".equals(occasion)) return true;
        return index % 2 == 0;
    }

    private static boolean shouldIncludeAccessory(String occasion, int index) {
        if ("DATE".equals(occasion)) return true;
        return index % 3 == 0;
    }

    private static List<Garment> assembleOutfit(List<Garment> base, Garment outer, Garment shoe, Garment acc) {
        List<Garment> list = new ArrayList<>(base);
        if (outer != null) list.add(outer);
        if (shoe != null) list.add(shoe);
        if (acc != null) list.add(acc);

        Set<String> seenCats = new HashSet<>();
        List<Garment> unique = new ArrayList<>();
        for (Garment g : list) {
            if (seenCats.add(g.getCategory())) {
                unique.add(g);
            }
        }
        Collections.sort(unique, new Comparator<Garment>() {
            @Override
            public int compare(Garment a, Garment b) {
                Integer oa = CATEGORY_ORDER.get(a.getCategory());
                Integer ob = CATEGORY_ORDER.get(b.getCategory());
                return Integer.compare(oa == null ? 9 : oa, ob == null ? 9 : ob);
            }
        });
        return unique;
    }

    private static String buildTitle(List<Garment> combo) {
        for (Garment g : combo) {
            if (Garment.CAT_DRESS.equals(g.getCategory())) {
                return g.getName();
            }
        }
        Garment top = null;
        Garment bottom = null;
        for (Garment g : combo) {
            if (top == null && Garment.CAT_TOP.equals(g.getCategory())) top = g;
            if (bottom == null && Garment.CAT_BOTTOM.equals(g.getCategory())) bottom = g;
        }
        if (top != null && bottom != null) {
            return top.getName() + " + " + bottom.getName();
        }
        return combo.isEmpty() ? "Custom Outfit" : combo.get(0).getName();
    }

    private static String buildHaystack(List<Garment> combo) {
        StringBuilder sb = new StringBuilder();
        for (Garment g : combo) {
            sb.append(g.getName()).append(' ')
                    .append(g.getColor()).append(' ')
                    .append(g.getMaterial()).append(' ')
                    .append(g.getTags()).append(' ');
        }
        return sb.toString().toLowerCase(Locale.US);
    }

    private static int baseScoreForOccasion(String occasion) {
        switch (occasion) {
            case "COMMUTE": return 76;
            case "DATE": return 75;
            case "WEEKEND": return 74;
            case "TRAVEL": return 73;
            case "SPORT": return 71;
            default: return 74;
        }
    }

    private static List<String> preferredTagsForOccasion(String occasion) {
        switch (occasion) {
            case "COMMUTE": return Arrays.asList("commute", "tailored", "structured", "minimal", "polished");
            case "DATE": return Arrays.asList("date", "soft", "evening", "romantic", "knit");
            case "WEEKEND": return Arrays.asList("weekend", "casual", "relaxed", "core");
            case "TRAVEL": return Arrays.asList("travel", "comfortable", "layering", "repeatable");
            case "SPORT": return Arrays.asList("sport", "casual", "sneaker", "hoodie", "movement");
            default: return Arrays.asList("daily", "casual", "minimal", "core");
        }
    }

    private static String stylingTipForOccasion(String occasion, int index) {
        switch (occasion) {
            case "COMMUTE":
                return index % 2 == 0
                        ? "Keep the outer layer easy to take off in air-conditioned classrooms or offices."
                        : "Clean neutral shoes keep this look polished for presentations and meetings.";
            case "DATE":
                return "A subtle accessory near the neckline balances the palette without overpowering it.";
            case "WEEKEND":
                return "Relaxed palette — easy to switch shoes if your plans involve extra walking.";
            case "TRAVEL":
                return "Built around repeatable core pieces that layer well across temperature swings.";
            case "SPORT":
                return "Prioritizes comfort and light layers for easy movement.";
            default:
                return "Balanced everyday choice that needs minimal morning decision time.";
        }
    }

    public static void planMultiDayOutfits(List<Garment> wardrobe, List<DayForecast> days,
                                           boolean indoorAcMode, List<String> styleKeywords) {
        if (days == null || days.isEmpty()) return;
        Set<Long> usedLeadIds = new HashSet<>();
        for (DayForecast day : days) {
            WeatherInfo w = new WeatherInfo("Forecast", day.getAvgTempC(),
                    day.isRaining(), WeatherInfo.SOURCE_LIVE, "");
            List<OutfitRecommendation> picks = recommend(
                    wardrobe, day.getOccasion(), w, null, null, styleKeywords, 5, indoorAcMode);
            OutfitRecommendation chosen = null;
            for (OutfitRecommendation rec : picks) {
                long leadId = rec.getGarments().isEmpty() ? -1L : rec.getGarments().get(0).getId();
                if (!usedLeadIds.contains(leadId)) {
                    chosen = rec;
                    usedLeadIds.add(leadId);
                    break;
                }
            }
            if (chosen == null && !picks.isEmpty()) {
                chosen = picks.get(0);
            }
            day.setPlannedOutfit(chosen);
        }
    }

    public static List<PackingItem> generatePackingItems(List<Garment> wardrobe, String tripType,
                                                         double tempC, boolean raining) {
        List<Garment> clean = new ArrayList<>();
        if (wardrobe != null) {
            for (Garment g : wardrobe) {
                if (!g.isInLaundry()) {
                    clean.add(g);
                }
            }
        }
        long now = System.currentTimeMillis();
        List<Garment> tops = rankByWeatherAndRotation(filterByCategory(clean, Garment.CAT_TOP), tempC, now);
        List<Garment> bottoms = rankByWeatherAndRotation(filterByCategory(clean, Garment.CAT_BOTTOM), tempC, now);
        List<Garment> outerwear = rankOuterwear(filterByCategory(clean, Garment.CAT_OUTERWEAR), tempC, true, now);
        List<Garment> shoes = rankByWeatherAndRotation(filterByCategory(clean, Garment.CAT_SHOES), tempC, now);

        boolean rainyTrip = raining || (tripType != null && tripType.contains("Rain"));
        boolean sportTrip = tripType != null && tripType.contains("Gym");
        int topNeeded = sportTrip ? 1 : (tripType != null && tripType.contains("3-Day") ? 3 : 2);
        int bottomNeeded = (tripType != null && tripType.contains("3-Day")) ? 2 : 1;

        List<PackingItem> list = new ArrayList<>();
        String safeTrip = (tripType == null || tripType.isEmpty()) ? "2-Day Zhuhai / HK Weekend" : tripType;

        for (int i = 0; i < Math.min(topNeeded, tops.size()); i++) {
            Garment g = tops.get(i);
            list.add(new PackingItem(g.getName() + " (Top · " + g.getColor() + ")",
                    "Clothing", safeTrip, g.getId()));
        }
        int addedBottoms = 0;
        for (Garment g : bottoms) {
            if (addedBottoms >= bottomNeeded) break;
            if (rainyTrip && ("White".equalsIgnoreCase(g.getColor()) || "Cream".equalsIgnoreCase(g.getColor()))) {
                continue;
            }
            list.add(new PackingItem(g.getName() + " (Bottom · " + g.getColor() + ")",
                    "Clothing", safeTrip, g.getId()));
            addedBottoms++;
        }
        if (addedBottoms == 0 && !bottoms.isEmpty()) {
            Garment g = bottoms.get(0);
            list.add(new PackingItem(g.getName() + " (Bottom · " + g.getColor() + ")",
                    "Clothing", safeTrip, g.getId()));
        }
        if (!outerwear.isEmpty()) {
            Garment g = outerwear.get(0);
            list.add(new PackingItem(g.getName() + " (AC / Rain Layer)",
                    "Outerwear", safeTrip, g.getId()));
        }
        if (!shoes.isEmpty()) {
            Garment g = shoes.get(0);
            list.add(new PackingItem(g.getName() + " (Shoes)",
                    "Footwear", safeTrip, g.getId()));
        }

        if (sportTrip) {
            list.add(new PackingItem("Water bottle & gym towel", "Essentials", safeTrip, 0));
            list.add(new PackingItem("MUST student card & locker key", "Essentials", safeTrip, 0));
        } else if (rainyTrip) {
            list.add(new PackingItem("Foldable umbrella & waterproof pouch", "Essentials", safeTrip, 0));
            list.add(new PackingItem("Extra socks & laundry bag", "Essentials", safeTrip, 0));
        } else {
            list.add(new PackingItem("Foldable umbrella & MUST student card / pass", "Essentials", safeTrip, 0));
            list.add(new PackingItem("Phone charger & power bank", "Essentials", safeTrip, 0));
        }
        return list;
    }
}
