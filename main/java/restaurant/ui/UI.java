package restaurant.ui;

import restaurant.common.Rating;
import restaurant.processor.RestaurantProcessor;
import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.RestaurantSummary;

import java.util.*;

public class UI {
    private RestaurantProcessor processor;

    public UI(RestaurantProcessor rp){
        this.processor = rp;
    }

    public void doInspectionForRestaurant(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        String name = scanner.nextLine().trim();

        // Part 1.5, added for blank name case. Processor throws error on blank name case.
        if (name.isBlank()) {
            System.out.println("No data found");
            return;
        }

        Optional<Inspection> inspection = processor.getInspectionForRestaurant(name.toUpperCase());

        // Part 1.5, add check to print No data found if inspection does not exist. 
        if (!inspection.isPresent()) {
            System.out.println("No data found");
        } else {
            System.out.println(inspection.get());
        }
    }

    //Edited for Part 1.2
    public void doRestaurantInfo(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        String name = scanner.nextLine().trim();

        // Part 1.5, added for blank name case. Processor throws error on blank name case.
        if (name.isBlank()) {
            System.out.println("No data found");
            return;
        }

        //Optional<restaurant.common.RestaurantSummary> summary = Optional.empty();
        //for (restaurant.common.Rating r : processor.ratings) {
        //    if (RestaurantProcessor.sameText(r.restaurant, name)) {
        //        summary = Optional.of(processor.buildSummary(r));
        //        break;
        //    }
        //}
        Optional<RestaurantSummary> summary = processor.getRestaurantInfo(name);

        // Part 1.5, add check to print No data found if summary does not exist. 
        if (!summary.isPresent()) {
            System.out.println("No data found");
        } else {
            System.out.println(summary.get());
        }
    }

    public void doRestaurantsInNeighborhood(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String name = scanner.nextLine().trim();

        // Part 1.5, added for blank name case. Processor throws error on blank name case.
        if (name.isBlank()) {
            System.out.println("No data found");
            return;
        }

        List<RestaurantSummary> list = processor.getRestaurantsInNeighborhood(name);
        // Part 1.5, add check to print No data found if list is empty.
        if (list.isEmpty()) {
            System.out.println("No data found");
        } else {
            list.forEach(r -> System.out.println(r));
        }
    }

    public void doNeighborhoodAndCuisine(Scanner scanner) {
        System.out.println("Enter a neighborhood's name:");
        String neighborhood = scanner.nextLine().trim();
        System.out.println("Enter a cuisine:");
        String cuisine = scanner.nextLine().trim();

        if (neighborhood.isBlank() || cuisine.isBlank()) {
            System.out.println("No restaurants found");
            return;
        }

        List<RestaurantSummary> matches = processor.getRestaurantsByNeighborhoodAndCuisine(neighborhood, cuisine);

        if (matches.isEmpty()) {
            System.out.println("No restaurants found");
        }
        for (RestaurantSummary place : matches) {
            System.out.println(place);  // RestaurantSummary already has a toString()
        }
    }

    public void doBestByCuisine(Scanner scanner) {
        System.out.println("Enter a neighborhood name:");
        String neighborhood = scanner.nextLine().trim();

        if (neighborhood.isBlank()) {
            System.out.println("No restaurants found");
            return;
        }

        try {
            Map<String, List<RestaurantSummary>> best = processor.getBestByCuisineInNeighborhood(neighborhood);

            if (best.isEmpty()) {
                System.out.println("No restaurants found");
            }
            for (String cuisine : best.keySet()) {
                System.out.println(cuisine + ":");
                for (RestaurantSummary winner : best.get(cuisine)) {
                    System.out.println(winner);
                }
            }
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }

    public void doNeighborhoodReport(Scanner scanner) {
        System.out.println("Enter a neighborhood name:");
        String neighborhood = scanner.nextLine().trim();

        if (neighborhood.isBlank()) {
            System.out.println("No restaurants found");
            return;
        }

        Optional<NeighborhoodReport> report = processor.getNeighborhoodReport(neighborhood);
        if (!report.isPresent()) {
            System.out.println("No restaurants found");
        } else {
            System.out.println(report.get());
        }
    }

    public void doRestaurantsByPriceLevel(Scanner scanner) {
        System.out.println("Enter a neighborhood name:");
        String neighborhood = scanner.nextLine().trim();

        if (neighborhood.isBlank()) {
            System.out.println("No restaurants found");
            return;
        }

        // keep asking until the price level is a whole number from 1 to 4.
        int priceLevel;
        while (true) {
            System.out.println("Enter a maximum price level (1-4):");
            try {
                priceLevel = Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                priceLevel = 0; // not a whole number
            }
            if (priceLevel >= 1 && priceLevel <= 4) {
                break;
            }
            System.out.println("Invalid selection");
        }

        List<RestaurantSummary> matches = processor.getRestaurantsByPriceLevel(neighborhood, priceLevel);
        if (matches.isEmpty()) {
            System.out.println("No restaurants found");
        } else {
            for (RestaurantSummary place : matches) {
                System.out.println(place);
            }
        }
    }

    public void showMenu() {
        System.out.println("1: Show inspection for restaurant");
        System.out.println("2: Show restaurant info");
        System.out.println("3: Get restaurants in neighborhood");
        System.out.println("4: Search by neighborhood and cuisine");
        System.out.println("5: Best restaurants by cuisine in a neighborhood");
        System.out.println("6: Neighborhood report");
        System.out.println("7: Restaurants by price level");
        System.out.println("8: Top N restaurants by inspection grade and rating");
        System.out.println("9: Restaurants by cuisine");
        System.out.println("0: Exit");
    }

    public void start() {

        Scanner scanner = new Scanner(System.in);
        while (true){
            showMenu();
            System.out.println("Hello! Please select an option: ");

            // Updated for part 1.5: handle invalid inputs (wrap the parse int in a try/catch)
            try {
                int option = Integer.parseInt(scanner.nextLine().trim());
                if (option == 1){
                    doInspectionForRestaurant(scanner);
                } else if (option == 2){
                    doRestaurantInfo(scanner);
                } else if (option == 3) {
                    doRestaurantsInNeighborhood(scanner);
                } else if (option == 4) {
                    doNeighborhoodAndCuisine(scanner);
                } else if (option == 5) {
                    doBestByCuisine(scanner);
                } else if (option == 6) {
                    doNeighborhoodReport(scanner);
                } else if (option == 7) {
                    doRestaurantsByPriceLevel(scanner);
                } else if (option == 8) {
                    doTopNRestaurants(scanner);
                }else if (option ==9){
                    doRestaurantsByCuisine(scanner);
                }else if (option == 0) {
                    break;
                } else {
                    System.out.println("Invalid selection");
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid selection");
            }
        }

    }
    //Phase 2 Part 2.1 Feature 5
    public void doTopNRestaurants(Scanner scanner) {
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();

        if (neighborhood.isBlank()) {
            System.out.println("No restaurants found");
            return;
        }

        // Get minimum review rating
        float minRating;
        while (true) {
            System.out.println("Enter a minimum review rating (0-5): ");

            try {
                minRating = Float.parseFloat(scanner.nextLine().trim());

                if (Float.isFinite(minRating) && minRating >= 0 && minRating <= 5) {
                    break;
                }
            } catch (NumberFormatException e) {
                // Invalid numerical input
            }

            System.out.println("Invalid selection");
        }

        // Get minimum inspection grade
        String minGrade;
        while (true) {
            System.out.println("Enter a minimum inspection grade (A, B, or C): ");
            minGrade = scanner.nextLine().trim().toUpperCase(Locale.ROOT);

            if (minGrade.equals("A") || minGrade.equals("B") || minGrade.equals("C")) {
                break;
            }

            System.out.println("Invalid selection");
        }

        // Get number of restaurants
        int n;
        while (true) {
            System.out.println("Enter the number of restaurants to display: ");

            try {
                n = Integer.parseInt(scanner.nextLine().trim());

                if (n > 0) {
                    break;
                }
            } catch (NumberFormatException e) {
                // Invalid integer input
            }

            System.out.println("Invalid selection");
        }

        // Retrieve matching restaurants
        List<RestaurantSummary> matches =
                processor.getTopNRestaurants(neighborhood, minRating, minGrade, n);

        // Display results
        if (matches.isEmpty()) {
            System.out.println("No restaurants found");
        } else {
            matches.forEach(r -> System.out.println(r));
        }
    }


    //Phase 2 Part 2.1 Feature 6
    public void doRestaurantsByCuisine(Scanner scanner) {
        System.out.println("Enter a cuisine type: ");
        String cuisine = scanner.nextLine().trim();

        //handle blank cuisine input
        if (cuisine.isBlank()) {
            System.out.println("No restaurants found");
            return;
        }

        //retrieve matching restaurants
        Map<String, List<RestaurantSummary>> matches =
                processor.getRestaurantsByCuisine(cuisine);

        //display results
        if (matches.isEmpty()) {
            System.out.println("No restaurants found");
        } else {
            for (String neighborhood : matches.keySet()) {
                System.out.println(neighborhood + ":");

                for (RestaurantSummary place : matches.get(neighborhood)) {
                    System.out.println(place);
                }
            }
        }
    }


}

