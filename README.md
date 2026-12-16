# What's this?
Part of the game "SimCity BuildIt" for Android and iOS consists of creating small objects. These objects depend on each other, creating a kind of tree. I found this was a good use case for a graph database and decided to import game data into Neo4j. In this repository, you will find the script needed to import game data into the database, along with some queries below to explore the data.

You can find the game here https://play.google.com/store/apps/details?id=com.ea.game.simcitymobile_row for Android or here https://itunes.apple.com/us/app/simcity-buildit/id913292932?mt=8 for iOS.

# More details
The objects mentioned above are in fact "ingredients". These ingredients are built in different "buildings". There are basic ingredients (ingredients without any dependencies), which are all built in the "Factory" building, and many other "advanced" ingredients that depend on basic ingredients or on other advanced ingredients.

The examples below use the ingredient "Fruit and Berries". This ingredient is interesting because it depends on one basic ingredient and one advanced ingredient that itself depends on another advanced ingredient. Moreover, it is also required to create other, more advanced ingredients.

Here are the direct dependencies of "Fruit and berries":
* 2 Seeds (basic ingredient)
* 1 Tree Saplings from "Gardening Supplies"

Second-degree dependencies, for "Tree Saplings":
* 2 Seeds (basic ingredient)
* 1 Shovel from "Hardware Store"

Third-degree dependencies, for "Shovel":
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

Finally, sum all quantities per ingredient:
```
MATCH (:Ingredient {name: "Fruit and Berries"})-[r:NEED*]->(i:Ingredient)
WHERE NOT (i)-[:NEED]->()
RETURN i.name as Ingredient, SUM(REDUCE(quantities = 1, x IN r | quantities * x.quantity)) as Quantity;
```

### Dependencies with buildings
Now, building nodes can be used to show where ingredients are built.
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

By default, the Neo4j database is saved in `simcity/neo4j` under the system temporary directory (`db.path` in `src/main/resources/config.properties`, where `${java.io.tmpdir}` is replaced by that directory). The operating system may delete it at any time. To keep the database elsewhere, set `DB_PATH` to another directory (use an empty directory for a new database):
```sh
export DB_PATH="/path/to/neo4j/database"
```
A non-blank `DB_PATH` overrides `db.path` in `src/main/resources/config.properties`. If it is unset or blank, the file value is used instead.

Use the following command to launch the server:
```
mvn jetty:run
```
At startup, an empty database is initialized automatically with the game data.

To reset an existing database to the game data, stop the server and run:
```
mvn compile exec:java -Dexec.mainClass="name.matco.simcity.InitDatabase"
```

## Development

### VS Code

Install the recommended Java Extension Pack and Chrome, and ensure Maven uses JDK 25+.

1. In **Run and Debug**, select **Application (backend + frontend)** and press **F5**. On the first run, the empty development database is initialized automatically.
2. Jetty starts at `http://localhost:8080`, the Java debugger attaches on port `5005`, and Chrome opens with frontend debugging enabled. Stopping either debug session stops both and shuts down Jetty.
3. To reset the development database, stop the application and choose **Terminal → Run Task → Initialize sample database (resets local data)**.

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
