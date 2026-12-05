import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;
import static org.junit.jupiter.api.Assertions.*;

class GetRestaurantsByPriceLevelTest {
    // Downtown = zips 10001 and 10002; Uptown = 10003 (see NeighborhoodTestData).
    // Listed out of alphabetical order on purpose: the results must still come out sorted.
    private final RestaurantProcessor processor = NeighborhoodTestData.withRatings(
            new Rating("Echo", "10002", "Mexican", "4.0", "3"),
            new Rating("Alba", "10001", "Italian", "4.0", "1"),
            new Rating("Dino", "10001", "Italian", "4.0", "4"),
            new Rating("Cafe", "10002", "Coffee", "4.0", "2"),
            new Rating("Basil", "10001", "Italian", "4.0", "3"),
            new Rating("Fig", "10001", "Greek", "4.0", "1"),
            new Rating("Away", "10003", "Italian", "4.0", "1"));

    private static List<String> names(List<RestaurantSummary> places) {
        List<String> names = new ArrayList<>();
        for (RestaurantSummary place : places) {
            names.add(place.restaurant);
        }
        return names;
    }

    @Test
    void listsHighestPriceLevelFirst() {
        // level 4, then 3, then 2, then 1
        assertEquals(List.of("Dino", "Basil", "Echo", "Cafe", "Alba", "Fig"),
                names(processor.getRestaurantsByPriceLevel("Downtown", 4)));
    }

    @Test
    void excludesLevelsAboveMax() {
        assertEquals(List.of("Cafe", "Alba", "Fig"),
                names(processor.getRestaurantsByPriceLevel("Downtown", 2)));
    }

    @Test
    void maxLevelOneListsOnlyLevelOne() {
        assertEquals(List.of("Alba", "Fig"),
                names(processor.getRestaurantsByPriceLevel("Downtown", 1)));
    }

    @Test
    void keepsAlphabeticalOrderWithinALevelIgnoringCase() {
        RestaurantProcessor mixedCase = NeighborhoodTestData.withRatings(
                new Rating("echo", "10002", "Mexican", "4.0", "3"),
                new Rating("Basil", "10001", "Italian", "4.0", "3"),
                new Rating("Fig", "10001", "Greek", "4.0", "1"),
                new Rating("alba", "10001", "Italian", "4.0", "1"));

        assertEquals(List.of("Basil", "echo", "alba", "Fig"),
                names(mixedCase.getRestaurantsByPriceLevel("Downtown", 3)));
    }

    @Test
    void listsOnlyTheRequestedNeighborhood() {
        assertEquals(List.of("Away"),
                names(processor.getRestaurantsByPriceLevel("Uptown", 4)));
    }

    @Test
    void ignoresCaseAndWhitespaceInNeighborhood() {
        assertEquals(List.of("Dino", "Basil", "Echo", "Cafe", "Alba", "Fig"),
                names(processor.getRestaurantsByPriceLevel(" dOWNTOWN ", 4)));
    }

    @Test
    void acceptsPriceLevelWithSurroundingSpaces() {
        RestaurantProcessor spaced = NeighborhoodTestData.withRatings(
                new Rating("Spaced", "10001", "Italian", "4.0", " 2 "));

        assertEquals(List.of("Spaced"),
                names(spaced.getRestaurantsByPriceLevel("Downtown", 2)));
    }

    @Test
    void skipsMissingAndNonNumericPriceLevels() {
        RestaurantProcessor unusable = NeighborhoodTestData.withRatings(
                new Rating("Missing", "10001", "Italian", "4.0", null),
                new Rating("Blank", "10001", "Italian", "4.0", ""),
                new Rating("Word", "10001", "Italian", "4.0", "abc"),
                new Rating("Decimal", "10001", "Italian", "4.0", "2.5"),
                new Rating("Juice", "10001", "\"Juice", "Smoothies", "Fruit Salads\""),
                new Rating("Valid", "10001", "Italian", "4.0", "2"));

        assertEquals(List.of("Valid"),
                names(unusable.getRestaurantsByPriceLevel("Downtown", 4)));
    }

    @Test
    void skipsPriceLevelsOutsideOneToFour() {
        RestaurantProcessor outOfRange = NeighborhoodTestData.withRatings(
                new Rating("Zero", "10001", "Italian", "4.0", "0"),
                new Rating("Five", "10001", "Italian", "4.0", "5"),
                new Rating("Negative", "10001", "Italian", "4.0", "-1"),
                new Rating("Valid", "10001", "Italian", "4.0", "3"));

        assertEquals(List.of("Valid"),
                names(outOfRange.getRestaurantsByPriceLevel("Downtown", 4)));
    }

    @Test
    void returnsEmptyWhenNoRestaurantIsCheapEnough() {
        RestaurantProcessor expensive = NeighborhoodTestData.withRatings(
                new Rating("Pricey", "10001", "Italian", "4.0", "3"),
                new Rating("Priciest", "10001", "Italian", "4.0", "4"));

        assertTrue(expensive.getRestaurantsByPriceLevel("Downtown", 2).isEmpty());
    }

    @Test
    void returnsEmptyForUnknownNeighborhood() {
        assertTrue(processor.getRestaurantsByPriceLevel("Nowhere", 4).isEmpty());
    }

    @Test
    void rejectsPriceLevelBelowOne() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByPriceLevel("Downtown", 0));
    }

    @Test
    void rejectsPriceLevelAboveFour() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByPriceLevel("Downtown", 5));
    }

    @Test
    void rejectsNullNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByPriceLevel(null, 2));
    }

    @Test
    void rejectsEmptyNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByPriceLevel("", 2));
    }

    @Test
    void rejectsBlankNeighborhood() {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByPriceLevel("   ", 2));
    }
}
