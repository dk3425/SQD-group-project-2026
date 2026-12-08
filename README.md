# NYC Restaurants

COMS 3107 group project. The app reads three files about New York City restaurants
(`inspections.csv`, `ratings.csv`, `nyc-zip-codes.csv`) and lets you look up
inspections, ratings and neighborhoods. It has a graphical interface (`AppGUI`) and
the original console interface (`Main`). Both offer the same nine features.

## Requirements

- A Java JDK, version 11 or newer. Nothing else needs to be installed.
- Run every command below from the project root, the folder that holds the three
  `.csv` files. The app looks for them in the folder it is started from.

## Run the graphical app

Compile, then start `AppGUI`:

```
javac -d target/classes -sourcepath main/java main/java/restaurant/Main.java main/java/restaurant/ui/AppGUI.java
java -cp target/classes restaurant.ui.AppGUI
```

The first command compiles both interfaces and every class they use. The commands
contain nothing specific to one operating system.

From an IDE (VS Code or IntelliJ), open `main/java/restaurant/ui/AppGUI.java` and run
its `main` method. Keep the working directory set to the project root.

If a dialog says "The restaurant data could not be loaded", the app was started from
the wrong folder. Start it again from the project root.

## Run the console app

After compiling as above:

```
java -cp target/classes restaurant.Main
```

## Using the graphical app

- The sidebar lists every feature. "Original features" are the three from Phase 1.
  "New features" 1 to 6 are numbered as in the project description.
- Type into the fields, then press the button or the Enter key.
- Names, neighborhoods, cuisines and grades are not case-sensitive.
- A bad number or grade shows "Invalid selection" in red under that field and
  puts the cursor back in it. Fix the entry and run the search again.
- A search with no matches shows "No data found" (original features) or
  "No restaurants found" (new features).
- In a table of restaurants, the rating shows as stars beside its number and the
  price level shows as dollar signs: `$$` is price level 2.
- A restaurant's inspection grade is stamped onto its card when the result
  appears. A grade C card wobbles after it lands.

## Demo walkthrough

Go down the sidebar from top to bottom. Each row gives one normal case and one
error case.

| Sidebar entry | Type this | You should see | Then try | You should see |
|---|---|---|---|---|
| Inspection for restaurant | `shake shack` | Grade A card for SHAKE SHACK, score 13 | `zzzz` | No data found |
| Restaurant info | `Shake Shack` | Hamburgers, rating 3.2, price level 2 | leave it blank | No data found |
| Restaurants in neighborhood | `CENTRAL HARLEM` | 193 restaurants, A to Z | `Nowhere` | No data found |
| 1 Search by neighborhood and cuisine | `central harlem` and `pizza` | 8 restaurants, A to Z | cuisine `Klingon` | No restaurants found |
| 2 Best restaurants by cuisine in neighborhood | `Central Harlem` | 39 cuisines; American lists two tied at 4.8 | `Nowhere` | No restaurants found |
| 3 Neighborhood report | `Central Harlem` | 193 restaurants, averages 3.95 / 13.77 / 2.05, most common cuisine American | `Nowhere` | No restaurants found |
| 4 Restaurants by price level | `Central Harlem` and `2` | 146 restaurants, `$$` (level 2) first, then `$` (level 1) | price level `abc`, then `5` | Invalid selection |
| 5 Top N restaurants by inspection grade and rating | `Central Harlem`, `4.5`, `b`, `5` | 5 restaurants, each rated 4.5 or higher with grade A or B | `nope`, `Q`, `0` | Invalid selection under all three fields |
| 6 Restaurants by cuisine | `pizza` | 43 neighborhoods, 1,095 restaurants, grouped by neighborhood | `Klingon` | No restaurants found |

One more case for feature 5: `Central Harlem`, `5.0`, `A`, `3` gives
"No restaurants found", because no restaurant there has a 5.0 rating and an A grade.

To show the grade C wobble, look up `bklyn pizza` under "Inspection for restaurant".

## Project layout

```
main/java/restaurant/            Main (starts the console app)
main/java/restaurant/ui/         UI (console) and AppGUI (graphical)
main/java/restaurant/processor/  RestaurantProcessor: all nine features
main/java/restaurant/data/       readers for the three .csv files
main/java/restaurant/common/     data classes shared between the tiers
test/java/                       JUnit tests
```
