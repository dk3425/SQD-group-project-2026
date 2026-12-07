
import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import java.util.HashSet;

import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.common.Inspection;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

import static org.junit.jupiter.api.Assertions.*;

class GetTopNRestaurantsTest {

    // Helpers to create mock restaurant data
    private static Rating rating(String name, String zip, String rating) {
        return new Rating(name, zip, "Italian", rating, "2");
    }

    private static Inspection inspection(String name, String grade) {
        return new Inspection(name, "Manhattan", "Oak St",
                "10001", "", "", "8", grade, "");
    }

    // Mock data using existing NeighborhoodTestData class
    private final RestaurantProcessor processor =
            NeighborhoodTestData.withData(
                    List.of(
                            rating("Alba", "10001", "4.5"),
                            rating("Basil", "10001", "4.0"),
                            rating("Cafe", "10001", "3.5"),
                            rating("Dino", "10002", "4.8"),
                            rating("Echo", "10002", "4.9"),
                            rating("Fig", "10002", "5.0"),
                            rating("Garden", "10001", "4.7"),
                            rating("Away", "10003", "5.0")
                    ),
                    List.of(
                            inspection("Alba", "A"),
                            inspection("Basil", "B"),
                            inspection("Cafe", "A"),
                            inspection("Dino", "C"),
                            inspection("Echo", "Z"),
                            inspection("Fig", "A"),
                            inspection("Away", "A")
                    )
            );

    // Helper to retrieve restaurant names from results
    private static List<String> names(List<RestaurantSummary> places) {
        List<String> names = new ArrayList<>();
        for (RestaurantSummary place : places) {
            names.add(place.restaurant);
        }
        return names;
    }

    @Test
    void returnsRestaurantsMeetingBothRequirements() {
        List<RestaurantSummary> result =
                processor.getTopNRestaurants("Downtown", 4.0f, "B", 10);

        assertEquals(3, result.size());
        assertEquals(Set.of("Alba", "Basil", "Fig"),
                new HashSet<>(names(result)));
    }

    @Test
    void minimumGradeAOnlyReturnsGradeA() {
        List<RestaurantSummary> result =
                processor.getTopNRestaurants("Downtown", 4.0f, "A", 10);

        assertEquals(2, result.size());
        assertEquals(Set.of("Alba", "Fig"),
                new HashSet<>(names(result)));
    }

    @Test
    void minimumGradeCAcceptsAllThreeValidGrades() {
        List<RestaurantSummary> result =
                processor.getTopNRestaurants("Downtown", 4.0f, "C", 10);

        assertEquals(4, result.size());
        assertEquals(Set.of("Alba", "Basil", "Dino", "Fig"),
                new HashSet<>(names(result)));
    }

    @Test
    void limitsNumberOfRestaurants() {
        List<RestaurantSummary> result =
                processor.getTopNRestaurants("Downtown", 4.0f, "B", 2);

        assertEquals(2, result.size());
        assertTrue(Set.of("Alba", "Basil", "Fig")
                .containsAll(names(result)));
        assertEquals(2, new HashSet<>(names(result)).size());
    }


    @Test
    void returnsEmptyWhenNoRestaurantsQualify() {
        RestaurantProcessor noMatches =
                NeighborhoodTestData.withData(
                        List.of(rating("Alba", "10001", "3.5")),
                        List.of(inspection("Alba", "C"))
                );

        assertTrue(noMatches.getTopNRestaurants(
                "Downtown", 4.0f, "B", 10).isEmpty());
    }

    @Test
    void returnsEmptyForUnknownNeighborhood() {
        assertTrue(processor.getTopNRestaurants(
                "Unknown", 0.0f, "C", 10).isEmpty());
    }

    @Test
    void ignoresCaseAndWhitespace() {
        List<RestaurantSummary> result =
                processor.getTopNRestaurants(" dOWNTOWN ", 4.0f, " b ", 10);

        assertEquals(3, result.size());
        assertEquals(Set.of("Alba", "Basil", "Fig"),
                new HashSet<>(names(result)));
    }

    @Test
    void onlyReturnsRequestedNeighborhood() {
        assertEquals(List.of("Away"),
                names(processor.getTopNRestaurants(
                        "Uptown", 4.0f, "B", 10)));
    }

    @Test
    void acceptsMinimumRatingZero() {
        RestaurantProcessor zeroRating =
                NeighborhoodTestData.withData(
                        List.of(rating("Alba", "10001", "0.0")),
                        List.of(inspection("Alba", "A"))
                );

        assertEquals(List.of("Alba"),
                names(zeroRating.getTopNRestaurants(
                        "Downtown", 0.0f, "A", 10)));
    }

    @Test
    void acceptsMinimumRatingFive() {
        assertEquals(List.of("Fig"),
                names(processor.getTopNRestaurants(
                        "Downtown", 5.0f, "A", 10)));
    }

    @Test
    void skipsMissingAndInvalidStoredRatings() {
        RestaurantProcessor invalidRatings =
                NeighborhoodTestData.withData(
                        List.of(
                                rating("Missing", "10001", null),
                                rating("Blank", "10001", ""),
                                rating("Word", "10001", "abc"),
                                rating("NaN", "10001", "NaN"),
                                rating("Infinite", "10001", "Infinity"),
                                rating("Negative", "10001", "-1"),
                                rating("TooHigh", "10001", "6"),
                                rating("Valid", "10001", "4.5")
                        ),
                        List.of(
                                inspection("Missing", "A"),
                                inspection("Blank", "A"),
                                inspection("Word", "A"),
                                inspection("NaN", "A"),
                                inspection("Infinite", "A"),
                                inspection("Negative", "A"),
                                inspection("TooHigh", "A"),
                                inspection("Valid", "A")
                        )
                );

        assertEquals(List.of("Valid"),
                names(invalidRatings.getTopNRestaurants(
                        "Downtown", 0.0f, "C", 10)));
    }

    @Test
    void skipsMissingAndInvalidInspectionGrades() {
        RestaurantProcessor invalidGrades =
                NeighborhoodTestData.withData(
                        List.of(
                                rating("Missing", "10001", "4.5"),
                                rating("Null", "10001", "4.5"),
                                rating("Blank", "10001", "4.5"),
                                rating("Pending", "10001", "4.5"),
                                rating("Invalid", "10001", "4.5"),
                                rating("Valid", "10001", "4.5")
                        ),
                        List.of(
                                inspection("Null", null),
                                inspection("Blank", ""),
                                inspection("Pending", "Z"),
                                inspection("Invalid", "D"),
                                inspection("Valid", "A")
                        )
                );

        assertEquals(List.of("Valid"),
                names(invalidGrades.getTopNRestaurants(
                        "Downtown", 0.0f, "C", 10)));
    }

    @Test
    void rejectsNullNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants(
                        null, 4.0f, "B", 10));
    }

    @Test
    void rejectsBlankNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants(
                        " ", 4.0f, "B", 10));
    }

    @Test
    void rejectsNegativeRating() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants(
                        "Downtown", -1.0f, "B", 10));
    }

    @Test
    void rejectsRatingAboveFive() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants(
                        "Downtown", 6.0f, "B", 10));
    }

    @Test
    void rejectsNaNRating() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants(
                        "Downtown", Float.NaN, "B", 10));
    }

    @Test
    void rejectsInfiniteRating() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants(
                        "Downtown", Float.POSITIVE_INFINITY, "B", 10));
    }

    @Test
    void rejectsNullGrade() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants(
                        "Downtown", 4.0f, null, 10));
    }

    @Test
    void rejectsBlankGrade() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants(
                        "Downtown", 4.0f, " ", 10));
    }

    @Test
    void rejectsInvalidGrade() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants(
                        "Downtown", 4.0f, "Z", 10));
    }

    @Test
    void rejectsZeroN() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants(
                        "Downtown", 4.0f, "B", 0));
    }

    @Test
    void rejectsNegativeN() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getTopNRestaurants(
                        "Downtown", 4.0f, "B", -1));
    }
}
