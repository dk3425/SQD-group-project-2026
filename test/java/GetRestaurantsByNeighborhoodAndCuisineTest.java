import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;
import static org.junit.jupiter.api.Assertions.*;

class GetRestaurantsByNeighborhoodAndCuisineTest {
    private final RestaurantProcessor processor = NeighborhoodTestData.example();

    @Test
    void returnsOnlyMatchingSummariesInNameOrder() {
        List<RestaurantSummary> found = processor.getRestaurantsByNeighborhoodAndCuisine(" downtown ", " iTaLian ");
        assertEquals(4, found.size());
        assertEquals("Alba", found.get(0).restaurant);
        assertEquals("Basil", found.get(1).restaurant);
        assertEquals("Dino", found.get(2).restaurant);
        assertEquals("Ziti", found.get(3).restaurant);

        // check the inspection details in the summary too.
        assertEquals("Oak St", found.get(1).street);
        assertEquals("A", found.get(1).inspectionGrade);
    }

    @Test
    void returnsEmptyForMissingCuisine() {
        assertTrue(processor.getRestaurantsByNeighborhoodAndCuisine("Downtown", "Greek").isEmpty());
    }

    @Test
    void returnsEmptyForMissingNeighborhood() {
        assertTrue(processor.getRestaurantsByNeighborhoodAndCuisine("Nowhere", "Italian").isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingNeighborhood(String neighborhood) {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByNeighborhoodAndCuisine(neighborhood, "Italian"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingCuisine(String cuisine) {
        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsByNeighborhoodAndCuisine("Downtown", cuisine));
    }
}
