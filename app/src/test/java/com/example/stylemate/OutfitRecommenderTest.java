package com.example.stylemate;

import com.example.stylemate.data.WardrobeDao;
import com.example.stylemate.logic.OutfitRecommender;
import com.example.stylemate.model.DayForecast;
import com.example.stylemate.model.Garment;
import com.example.stylemate.model.OutfitRecommendation;
import com.example.stylemate.model.WeatherInfo;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class OutfitRecommenderTest {

    private List<Garment> sampleWardrobe() {
        List<Garment> list = new ArrayList<>();
        list.add(makeGarment(1, "t1", "White linen shirt", Garment.CAT_TOP, "White", "SUMMER", 1, "casual,commute"));
        list.add(makeGarment(2, "t2", "Cream rib knit", Garment.CAT_TOP, "Cream", "AUTUMN", 4, "date,soft"));
        list.add(makeGarment(3, "b1", "Navy tailored trousers", Garment.CAT_BOTTOM, "Navy", "ALL_SEASON", 2, "commute,tailored"));
        list.add(makeGarment(4, "b2", "White linen shorts", Garment.CAT_BOTTOM, "White", "SUMMER", 1, "weekend,casual"));
        list.add(makeGarment(5, "o1", "Beige trench coat", Garment.CAT_OUTERWEAR, "Beige", "AUTUMN", 3, "commute,layering"));
        list.add(makeGarment(6, "s1", "Black loafers", Garment.CAT_SHOES, "Black", "ALL_SEASON", 2, "commute"));
        list.add(makeGarment(7, "a1", "Tan leather belt", Garment.CAT_ACCESSORY, "Brown", "ALL_SEASON", 1, "minimal"));
        return list;
    }

    private Garment makeGarment(long id, String code, String name, String cat,
                                String color, String season, int warmth, String tags) {
        Garment g = new Garment();
        g.setId(id);
        g.setCode(code);
        g.setName(name);
        g.setCategory(cat);
        g.setColor(color);
        g.setSeason(season);
        g.setWarmth(warmth);
        g.setTags(tags);
        g.setMaterial("Cotton");
        g.setImagePath("garments/test.jpg");
        return g;
    }

    @Test
    public void emptyWardrobeReturnsEmptyList() {
        WeatherInfo weather = new WeatherInfo("Macao", 22.0, false, WeatherInfo.SOURCE_MANUAL, "");
        List<OutfitRecommendation> recs = OutfitRecommender.recommend(
                Collections.<Garment>emptyList(), "COMMUTE", weather, null, null, null, 4);
        assertTrue(recs.isEmpty());
    }

    @Test
    public void coldWeatherIncludesOuterwearAndScoresWarmLayersHigher() {
        WeatherInfo cold = new WeatherInfo("Macao", 11.0, false, WeatherInfo.SOURCE_MANUAL, "");
        List<OutfitRecommendation> recs = OutfitRecommender.recommend(
                sampleWardrobe(), "COMMUTE", cold, null, null, Collections.singletonList("commute"), 3);
        assertFalse(recs.isEmpty());
        OutfitRecommendation top = recs.get(0);
        boolean hasOuterwear = false;
        for (Garment g : top.getGarments()) {
            if (Garment.CAT_OUTERWEAR.equals(g.getCategory())) {
                hasOuterwear = true;
            }
        }
        assertTrue("Cold weather recommendation should include outerwear", hasOuterwear);
    }

    @Test
    public void hotWeatherSkipsOuterwear() {
        WeatherInfo hot = new WeatherInfo("Macao", 31.0, false, WeatherInfo.SOURCE_MANUAL, "");
        List<OutfitRecommendation> recs = OutfitRecommender.recommend(
                sampleWardrobe(), "WEEKEND", hot, null, null, null, 3);
        assertFalse(recs.isEmpty());
        for (Garment g : recs.get(0).getGarments()) {
            assertFalse("Hot weather should not include heavy outerwear",
                    Garment.CAT_OUTERWEAR.equals(g.getCategory()));
        }
    }

    @Test
    public void dislikeDownranksAndSaveBoostsRecommendation() {
        WeatherInfo mild = new WeatherInfo("Macao", 20.0, false, WeatherInfo.SOURCE_MANUAL, "");
        List<Garment> closet = sampleWardrobe();
        List<OutfitRecommendation> initial = OutfitRecommender.recommend(
                closet, "COMMUTE", mild, null, null, null, 3);
        assertTrue(initial.size() >= 2);

        String firstKey = initial.get(0).getOutfitKey();
        String secondKey = initial.get(1).getOutfitKey();

        Map<String, String> feedback = new HashMap<>();
        feedback.put(firstKey, WardrobeDao.FEEDBACK_DISLIKED);
        Set<String> saved = new HashSet<>();
        saved.add(secondKey);

        List<OutfitRecommendation> reranked = OutfitRecommender.recommend(
                closet, "COMMUTE", mild, feedback, saved, null, 3);
        assertEquals(secondKey, reranked.get(0).getOutfitKey());
        assertTrue(reranked.get(0).isSaved());
    }

    @Test
    public void rainPrefersDarkBottomOverWhiteBottom() {
        List<Garment> closet = new ArrayList<>();
        closet.add(makeGarment(1, "t1", "Navy cotton tee", Garment.CAT_TOP, "Navy", "ALL_SEASON", 2, "casual"));
        closet.add(makeGarment(2, "b1", "White trousers", Garment.CAT_BOTTOM, "White", "ALL_SEASON", 2, "casual"));
        closet.add(makeGarment(3, "b2", "Navy trousers", Garment.CAT_BOTTOM, "Navy", "ALL_SEASON", 2, "casual"));
        closet.add(makeGarment(4, "s1", "Black sneakers", Garment.CAT_SHOES, "Black", "ALL_SEASON", 2, "casual"));

        WeatherInfo rainy = new WeatherInfo("Macao", 23.0, true, WeatherInfo.SOURCE_MANUAL, "");
        List<OutfitRecommendation> recs = OutfitRecommender.recommend(
                closet, "EVERYDAY", rainy, null, null, null, 2);
        assertFalse(recs.isEmpty());
        for (Garment g : recs.get(0).getGarments()) {
            if (Garment.CAT_BOTTOM.equals(g.getCategory())) {
                assertEquals("Navy", g.getColor());
            }
        }
    }

    @Test
    public void laundryGarmentsAreExcludedFromRecommendations() {
        List<Garment> closet = sampleWardrobe();
        for (Garment g : closet) {
            if ("t1".equals(g.getCode())) {
                g.setInLaundry(true);
            }
        }
        WeatherInfo warm = new WeatherInfo("Macao", 26.0, false, WeatherInfo.SOURCE_MANUAL, "");
        List<OutfitRecommendation> recs = OutfitRecommender.recommend(
                closet, "COMMUTE", warm, null, null, null, 5);
        assertFalse(recs.isEmpty());
        for (OutfitRecommendation rec : recs) {
            for (Garment g : rec.getGarments()) {
                assertNotEquals("Laundry garment must not be recommended", "t1", g.getCode());
            }
        }
    }

    @Test
    public void indoorAcModeAddsLightLayerEvenInWarmMacaoWeather() {
        WeatherInfo hot = new WeatherInfo("Macao", 29.0, false, WeatherInfo.SOURCE_MANUAL, "");
        List<OutfitRecommendation> recs = OutfitRecommender.recommend(
                sampleWardrobe(), "COMMUTE", hot, null, null, null, 3, true);
        assertFalse(recs.isEmpty());
        boolean hasOuterwear = false;
        for (Garment g : recs.get(0).getGarments()) {
            if (Garment.CAT_OUTERWEAR.equals(g.getCategory())) {
                hasOuterwear = true;
            }
        }
        assertTrue("Indoor AC mode should include a light removable layer", hasOuterwear);
    }

    @Test
    public void multiDayPlannerAvoidsRepeatingSameTopAcrossDays() {
        List<Garment> closet = sampleWardrobe();
        closet.add(makeGarment(8, "t3", "Navy polo shirt", Garment.CAT_TOP, "Navy", "ALL_SEASON", 2, "casual,commute"));
        List<DayForecast> days = new ArrayList<>();
        days.add(new DayForecast("Today", 20, 25, 20, false, "COMMUTE"));
        days.add(new DayForecast("Tomorrow", 19, 24, 60, true, "EVERYDAY"));
        days.add(new DayForecast("Day 3", 21, 26, 10, false, "WEEKEND"));

        OutfitRecommender.planMultiDayOutfits(closet, days, false, null);
        assertNotNull(days.get(0).getPlannedOutfit());
        assertNotNull(days.get(1).getPlannedOutfit());
        long lead0 = days.get(0).getPlannedOutfit().getGarments().get(0).getId();
        long lead1 = days.get(1).getPlannedOutfit().getGarments().get(0).getId();
        assertNotEquals("Consecutive planned days should not repeat the same lead top", lead0, lead1);
    }
}
