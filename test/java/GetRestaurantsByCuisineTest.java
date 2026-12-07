
import java.util.List;
import java.util.ArrayList;
import java.util.Map;

import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

import static org.junit.jupiter.api.Assertions.*;

class GetRestaurantsByCuisineTest {

    // Use existing mock data
    private final RestaurantProcessor processor =
            NeighborhoodTestData.example();

    // Helper to retrieve restaurant names
    private static List<String> names(List<RestaurantSummary> places) {
        List<String> names = new ArrayList<>();

        for (RestaurantSummary place : places) {
            names.add(place.restaurant);
        }

        return names;
    }

    @Test
    void returnsMatchingRestaurantsGroupedByNeighborhood() {
        Map<String, List<RestaurantSummary>> result =
                processor.getRestaurantsByCuisine("Italian");

        assertEquals(2, result.size());

        assertEquals(List.of("Alba", "Basil", "Dino", "Ziti"),
                names(result.get("Downtown")));

        assertEquals(List.of("Away"),
                names(result.get("Uptown")));
    }

    @Test
    void sortsNeighborhoodsAlphabetically() {
        // Uptown appears first in the input data
        RestaurantProcessor unsorted =
                NeighborhoodTestData.withRatings(
                        new Rating("Away", "10003", "Italian", "5.0", "2"),
                        new Rating("Alba", "10001", "Italian", "4.1", "2")
                );

        Map<String, List<RestaurantSummary>> result =
                unsorted.getRestaurantsByCuisine("Italian");

        assertEquals(List.of("Downtown", "Uptown"),
                new ArrayList<>(result.keySet()));
    }

    @Test
    void ignoresCaseAndWhitespace() {
        Map<String, List<RestaurantSummary>> result =
                processor.getRestaurantsByCuisine(" iTaLiAn ");

        assertEquals(2, result.size());

        assertEquals(List.of("Alba", "Basil", "Dino", "Ziti"),
                names(result.get("Downtown")));

        assertEquals(List.of("Away"),
                names(result.get("Uptown")));
    }

    @Test
    void excludesNeighborhoodsWithoutMatchingRestaurants() {
        Map<String, List<RestaurantSummary>> result =
                processor.getRestaurantsByCuisine("Japanese");

        assertEquals(1, result.size());

        assertEquals(List.of("Downtown"),
                new ArrayList<>(result.keySet()));

        assertEquals(List.of("Miso"),
                names(result.get("Downtown")));
    }

    @Test
    void returnsEmptyForUnknownCuisine() {
        assertTrue(processor.getRestaurantsByCuisine(
                "UnknownCuisine").isEmpty());
    }

    @Test
    void returnsEmptyWhenNoRestaurantsExist() {
        RestaurantProcessor empty =
                NeighborhoodTestData.withRatings();

        assertTrue(empty.getRestaurantsByCuisine(
                "Italian").isEmpty());
    }

    @Test
    void handlesMissingAndUnknownZipCodes() {
        RestaurantProcessor unknownZip =
                NeighborhoodTestData.withRatings(
                        new Rating("Missing", null, "Italian", "4.0", "2"),
                        new Rating("Unknown", "99999", "Italian", "4.5", "2")
                );

        Map<String, List<RestaurantSummary>> result =
                unknownZip.getRestaurantsByCuisine("Italian");

        assertEquals(1, result.size());

        assertEquals(List.of("Missing", "Unknown"),
                names(result.get("Unknown neighborhood")));
    }

    @Test
    void rejectsNullCuisine() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByCuisine(null));
    }

    @Test
    void rejectsBlankCuisine() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByCuisine(" "));
    }
}
