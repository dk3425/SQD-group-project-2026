import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.Rating;
import restaurant.processor.RestaurantProcessor;
import static org.junit.jupiter.api.Assertions.*;

class GetNeighborhoodReportTest {
    // Downtown = zips 10001 and 10002; Uptown = 10003 (see NeighborhoodTestData).
    // Sushi has no inspection (score "N/A") and Taco's score is blank, so both are
    // left out of the inspection average. Away is Uptown, so it is left out of everything.
    // Every average below is a whole-number total divided by a count, so the result
    // is exact and can be compared with assertEquals directly.
    private final RestaurantProcessor processor = NeighborhoodTestData.withData(
            List.of(new Rating("Alba", "10001", "Italian", "4.0", "2"),
                    new Rating("Basil", "10001", "italian", "5.0", "3"),
                    new Rating("Miso", "10002", "Japanese", "3.0", "1"),
                    new Rating("Sushi", "10001", "JAPANESE", "4.0", "2"),
                    new Rating("Taco", "10002", "Mexican", "2.0", "1"),
                    new Rating("Away", "10003", "Italian", "1.0", "4")),
            List.of(inspection("Alba", "10"),
                    inspection("Basil", "20"),
                    inspection("Miso", "30"),
                    inspection("Taco", ""),
                    inspection("Away", "99")));

    private static Inspection inspection(String restaurant, String score) {
        return new Inspection(restaurant, "Manhattan", "Main St", "10001", "", "", score, "A", "");
    }

    private NeighborhoodReport downtownReport() {
        Optional<NeighborhoodReport> report = processor.getNeighborhoodReport("Downtown");
        assertTrue(report.isPresent());
        return report.get();
    }

    @Test
    void countsOnlyRestaurantsInTheNeighborhood() {
        assertEquals(5, downtownReport().restaurantCount);
    }

    @Test
    void averagesReviewRatings() {
        // (4.0 + 5.0 + 3.0 + 4.0 + 2.0) / 5
        assertEquals(Optional.of(3.6), downtownReport().averageRating);
    }

    @Test
    void averagesPriceLevels() {
        // (2 + 3 + 1 + 2 + 1) / 5
        assertEquals(Optional.of(1.8), downtownReport().averagePriceLevel);
    }

    @Test
    void averagesInspectionScoresSkippingMissingAndBlank() {
        // (10 + 20 + 30) / 3; Sushi ("N/A") and Taco ("") are skipped.
        assertEquals(Optional.of(20.0), downtownReport().averageInspectionScore);
    }

    @Test
    void listsAllTiedMostCommonCuisinesIgnoringCase() {
        // Italian x2 (Alba, Basil) and Japanese x2 (Miso, Sushi) tie; Mexican x1.
        assertEquals(List.of("Italian", "Japanese"), downtownReport().mostCommonCuisines);
    }

    @Test
    void listsSingleMostCommonCuisine() {
        RestaurantProcessor oneWinner = NeighborhoodTestData.withData(
                List.of(new Rating("Alba", "10001", "Italian", "4.0", "2"),
                        new Rating("Basil", "10001", "Italian", "5.0", "3"),
                        new Rating("Miso", "10002", "Japanese", "3.0", "1")),
                List.of());

        assertEquals(List.of("Italian"),
                oneWinner.getNeighborhoodReport("Downtown").get().mostCommonCuisines);
    }

    @Test
    void ignoresCaseAndWhitespaceInNeighborhood() {
        Optional<NeighborhoodReport> report = processor.getNeighborhoodReport(" dOWNTOWN ");
        assertTrue(report.isPresent());
        assertEquals(5, report.get().restaurantCount);
    }

    @Test
    void returnsEmptyForUnknownNeighborhood() {
        assertTrue(processor.getNeighborhoodReport("Nowhere").isEmpty());
    }

    @Test
    void returnsEmptyWhenNeighborhoodHasNoRestaurants() {
        RestaurantProcessor downtownOnly = NeighborhoodTestData.withData(
                List.of(new Rating("Alba", "10001", "Italian", "4.0", "2")),
                List.of());

        // Uptown has a zip code (10003) but no restaurants in it.
        assertTrue(downtownOnly.getNeighborhoodReport("Uptown").isEmpty());
    }

    @Test
    void reportsMissingAveragesWhenNoValueIsUsable() {
        // null, "NaN", "abc" and " " are all unusable; no inspections means every score is "N/A".
        RestaurantProcessor unusable = NeighborhoodTestData.withData(
                List.of(new Rating("Alba", "10001", "Italian", null, "abc"),
                        new Rating("Basil", "10001", "Italian", "NaN", " ")),
                List.of());

        NeighborhoodReport report = unusable.getNeighborhoodReport("Downtown").get();
        assertEquals(2, report.restaurantCount);
        assertTrue(report.averageRating.isEmpty());
        assertTrue(report.averageInspectionScore.isEmpty());
        assertTrue(report.averagePriceLevel.isEmpty());
    }

    @Test
    void skipsNullAndBlankCuisines() {
        RestaurantProcessor someBlank = NeighborhoodTestData.withData(
                List.of(new Rating("Alba", "10001", null, "4.0", "2"),
                        new Rating("Basil", "10001", "  ", "5.0", "3"),
                        new Rating("Miso", "10002", "Japanese", "3.0", "1")),
                List.of());

        assertEquals(List.of("Japanese"),
                someBlank.getNeighborhoodReport("Downtown").get().mostCommonCuisines);
    }

    @Test
    void returnsNoCuisinesWhenAllAreBlank() {
        RestaurantProcessor allBlank = NeighborhoodTestData.withData(
                List.of(new Rating("Alba", "10001", null, "4.0", "2"),
                        new Rating("Basil", "10001", "", "5.0", "3")),
                List.of());

        assertTrue(allBlank.getNeighborhoodReport("Downtown").get().mostCommonCuisines.isEmpty());
    }

    @Test
    void rejectsNullNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getNeighborhoodReport(null));
    }

    @Test
    void rejectsEmptyNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getNeighborhoodReport(""));
    }

    @Test
    void rejectsBlankNeighborhood() {
        assertThrows(IllegalArgumentException.class, () -> processor.getNeighborhoodReport("   "));
    }
}
