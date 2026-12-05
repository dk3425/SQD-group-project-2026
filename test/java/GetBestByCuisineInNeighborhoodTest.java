import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;
import static org.junit.jupiter.api.Assertions.*;

class GetBestByCuisineInNeighborhoodTest {
    private final RestaurantProcessor processor = NeighborhoodTestData.example();

    @Test
    void keepsAllTiedWinnersAndDropsLowerScores() {
        Map<String, List<RestaurantSummary>> best =
                processor.getBestByCuisineInNeighborhood(" DOWNTOWN ");
        List<RestaurantSummary> italian = best.get("Italian");

        // Basil and Ziti will tie. Away has a 5.0 but ZIP is Uptown.
        assertEquals(2, italian.size());
        assertEquals("Basil", italian.get(0).restaurant);
        assertEquals("Ziti", italian.get(1).restaurant);
    }

    @Test
    void findsAWinnerForEachCuisine() {
        Map<String, List<RestaurantSummary>> best = processor.getBestByCuisineInNeighborhood("Downtown");
        assertEquals(2, best.size());
        assertEquals(1, best.get("Japanese").size());
        assertEquals("Miso", best.get("Japanese").get(0).restaurant);
    }

    @Test
    void returnsEmptyForMissingNeighborhood() {
        assertTrue(processor.getBestByCuisineInNeighborhood("Nowhere").isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingNeighborhood(String neighborhood) {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getBestByCuisineInNeighborhood(neighborhood));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"unrated", "NaN", "Infinity"})
    void skipsUnusableRatingsWhenAnotherScoreExists(String score) {
        RestaurantProcessor mixed = NeighborhoodTestData.withRatings(
                new Rating("Alba", "10001", "Italian", score, "2"),
                new Rating("Basil", "10001", "Italian", "4.8", "2"));

        List<RestaurantSummary> winners = mixed.getBestByCuisineInNeighborhood("Downtown").get("Italian");
        assertEquals(1, winners.size());
        assertEquals("Basil", winners.get(0).restaurant);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void reportsWhenNoLocalRestaurantCanBeRanked(String cuisine) {
        RestaurantProcessor bad = NeighborhoodTestData.withRatings(
                new Rating("Alba", "10001", cuisine, "4.1", "2"));

        assertThrows(IllegalStateException.class,
                () -> bad.getBestByCuisineInNeighborhood("Downtown"));
    }
}