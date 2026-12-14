# What's this?
A part of the game "SimCity BuildIt" for Android and iOS consists in the creation of small objects. These objects depend on each other, creating a kind of a tree. I found it was a good use case for a graph database and decided to import game data in Neo4j. You will find in this repository the script needed to import game data in the database, and below some queries to play with these data.

You can find the game here https://play.google.com/store/apps/details?id=com.ea.game.simcitymobile_row for Android or here https://itunes.apple.com/us/app/simcity-buildit/id913292932?mt=8 for iOS.

# More details
These objects mentioned above are in fact "ingredients". These ingredients are built in different "buildings". There are basic ingredients (ingredients without any dependency) which are all built in building "Factory" and a lot of other "advanced" ingredients that depend on basic ingredients or on other advanced ingredients.

Examples below use ingredient "Fruit and berries". This ingredient is interesting because it depends on one basic ingredient and one advanced ingredient which it self depends on an other advanced ingredient. Moreover, it is also required for the creation of other more advanced ingredients.

Here are the direct dependencies of "Fruit and berries":
* 2 Seeds (basic ingredient)
* 1 Tree Saplings from "Gardening Supplies"

Second degree dependencies, for "Tree Saplings":
* 2 Seeds (basic ingredient)
* 1 Shovel from "Hardware Store"

Third degree dependencies, for "Shovel":
* 1 Metal (basic ingredient)
* 1 Wood (basic ingredient)
* 1 Plastic (basic ingredient)

After aggregation, here are the required basic ingredients for "Fruit and berries":
* 1 Plastic
* 1 Wood
* 1 Metal
* 4 Seeds

On the way up, here are the ingredients that need "Fruit and berries":
* Green Smoothie (1)
* Cherry Cheesecake (1)
* Frozen Yogurt (1)
* Lemonade Bottle (1)

# Neo4j queries
If you would like to try Neo4j by yourself, here is what you need:
* Install Neo4j (sample queries have been tested with Neo4j v2.3.1).
* Execute queries from file "src/main/resources/neo4j/data.txt" to load all ingredients.

If you need to reset the database:
* Execute queries from file "src/main/resources/neo4j/reset.txt"

## Queries
### Dependencies
Retrieve all ingredients that require "Fruit and berries", with the required quantity:
```
MATCH (i:Ingredient)-[r:NEED]->(:Ingredient {name:"Fruit and Berries"})
RETURN i.name as Ingredient, r.quantity as Quantity;
```

Retrieve all required ingredients and quantities to make "Fruit and berries":
```
MATCH (:Ingredient {name:"Fruit and Berries"})-[r:NEED]->(i:Ingredient)
RETURN i.name as Ingredient, r.quantity as Quantity;
```

Retrieve all basic ingredients required to build ingredient "Fruit and Berries":
```
MATCH (:Ingredient {name: "Fruit and Berries"})-[NEED*]->(i:Ingredient)
WHERE NOT (i)-[:NEED]->()
RETURN DISTINCT(i.name) as Ingredient;
```

Retrieving quantities of basic ingredients is a bit trickier. First retrieve all basic ingredients with their associated relations:
```
MATCH (:Ingredient {name: "Fruit and Berries"})-[r:NEED*]->(i:Ingredient)
WHERE NOT (i)-[:NEED]->()
RETURN i.name as Ingredient, r as Relations;
```

Then, aggregate quantities:
```
MATCH (:Ingredient {name: "Fruit and Berries"})-[r:NEED*]->(i:Ingredient)
WHERE NOT (i)-[:NEED]->()
RETURN i.name as Ingredient, REDUCE(quantities = 1, x IN r | quantities * x.quantity) as Quantity;
```

Finally sum all quantities per ingredient:
```
MATCH (:Ingredient {name: "Fruit and Berries"})-[r:NEED*]->(i:Ingredient)
WHERE NOT (i)-[:NEED]->()
RETURN i.name as Ingredient, SUM(REDUCE(quantities = 1, x IN r | quantities * x.quantity)) as Quantity;
```

### Dependencies with buildings
Now, buildings nodes can be used to show where ingredients are built.
Retrieve all ingredients that require "Fruit and berries", with the required quantity:
```
MATCH (b:Building)-[:BUILD]->(i:Ingredient)-[r:NEED]->(:Ingredient {name:"Fruit and Berries"})
RETURN b.name as Building, i.name as Ingredient, r.quantity as Quantity;
```

Retrieve all required ingredients and quantities to make "Fruit and berries":
```
MATCH (:Ingredient {name:"Fruit and Berries"})-[r:NEED]->(i:Ingredient)<-[:BUILD]-(b:Building)
RETURN i.name as Ingredient, r.quantity as Quantity, b.name as Building;
```

Retrieve all basic ingredients and quantities required to build ingredient "Fruit and Berries" (useless, as basic ingredients are all built in building "Factory"):
```
MATCH (:Ingredient {name: "Fruit and Berries"})-[r:NEED*]->(i:Ingredient)<-[:BUILD]-(b:Building)
WHERE NOT (i)-[:NEED]->()
RETURN b.name as Building, i.name as Ingredient, SUM(REDUCE(quantities = 1, x IN r | quantities * x.quantity)) as Quantity;
```

# Web application
For those who just want to try the web application, here is what you need:
* JDK 25 or later (set `JAVA_HOME` to this JDK)
* Maven 3.9.0 or later

First, set `DB_PATH` to the directory where the Neo4j database will be saved (use an empty directory for a new database):
```sh
export DB_PATH="/path/to/neo4j/database"
```
A non-blank `DB_PATH` overrides `db.path` in `src/main/resources/config.properties`. If it is unset or blank, the file value is used instead. No repository changes or rebuild are needed when setting the environment variable.

You can then initialize the database:
```
mvn compile exec:java -Dexec.mainClass="name.matco.simcity.InitDatabase"
```

Finally, use the following command to launch the server:
```
mvn jetty:run
```

## Development

### VS Code

Install the recommended Java Extension Pack, ensure Maven uses JDK 25+, and have Chrome installed.

1. For the first run, choose **Terminal → Run Task → Initialize sample database (resets local data)**. Stop the application before running this task again: it resets the development database.
2. In **Run and Debug**, select **Application (backend + frontend)** and press **F5**.
3. Jetty starts at `http://localhost:8080`, the Java debugger attaches on port `5005`, and Chrome opens with frontend debugging enabled. Stopping either debug session stops both and shuts down Jetty.

These tasks use `.local/neo4j` as `DB_PATH`, so your database stays outside Git and survives `mvn clean`. They reserve ports `8080`, `5005`, and `8099` (Jetty shutdown). No separate frontend server or npm install is needed. Restart the debug session after backend changes; refresh Chrome after frontend changes.

### Tests

Run backend regression tests with `mvn test`, or build the WAR and run those tests with `mvn clean package`.
Frontend regression tests require Node.js 22 or later and run without npm dependencies:
```
npm test
```

## Deployment

When deploying the WAR to an external servlet container, use Jakarta Servlet 6.1 and start its JVM with `--enable-native-access=ALL-UNNAMED` for Neo4j's native libraries. The Maven commands already configure this flag.

When deploying the WAR, set `DB_PATH` in the servlet container's environment (for example, in its service or container configuration). The variable must be available to the Java process; a shell export only applies to processes started from that shell.
