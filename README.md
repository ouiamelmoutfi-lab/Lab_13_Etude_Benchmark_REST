# Lab 13 · Benchmark de services REST

Le catalogue compare Jersey, Spring MVC avec `@RestController` et Spring Data REST. Les trois projets utilisent les mêmes entités JPA, le même PostgreSQL et le même jeu initial de **2 000 catégories et 100 000 articles**.

## Préparer le jeu de données

La [composition locale](observabilite/compose.yaml) lance PostgreSQL, Prometheus, InfluxDB et Grafana. Définir `BENCH_DB_PASSWORD`, `INFLUX_PASSWORD` et `INFLUX_TOKEN`, puis démarrer la composition avec Podman Compose. PostgreSQL initialise `donnees/schema.sql` au premier lancement. Appliquer `donnees/jeu.sql` pour charger les données, ou laisser le script de campagne le faire. Le second script réinitialise les deux tables du benchmark. Les index portent sur la catégorie et la date de mise à jour des articles.

Dans IntelliJ, ouvrir le POM racine avec Java 21. Lancer une seule classe d’application pour comparer les variantes dans les mêmes conditions.

| Variante | Classe Run | Exposition |
| --- | --- | --- |
| A | `JerseyApplication` | Ressources JAX-RS |
| C | `MvcApplication` | Contrôleurs MVC |
| D | `DataRestApplication` | Repositories et liens HAL |

En local, la base écoute sur 55432 et l’API sur 8093. Renseigner `BENCH_DB_PASSWORD`. On peut adapter l’adresse avec `BENCH_DB_URL` et l’utilisateur avec `BENCH_DB_USER`. Le script de campagne démarre la variante et place Actuator sur 8193 pour que Prometheus puisse l’interroger séparément.

## Vérifier l’API et lancer JMeter

Le contrôle préalable teste les lectures paginées, le filtre par catégorie, la relation catégories–articles et les écritures sur un article temporaire. La variante D route le filtre `categoryId` vers la recherche du repository Spring Data REST.

Les quatre plans JMeter sont dans `mesures/`. Les identifiants proviennent du CSV généré pour le jeu PostgreSQL. [Exemples de charges JSON](mesures/charges-exemples.csv) MIXED et HEAVY-body construisent les corps demandés à partir des identifiants disponibles. Le listener transmet les séries à InfluxDB et les résultats JMeter restent aussi dans les fichiers JTL et CSV.

| Plan | Paliers du sujet | Répartition |
| --- | --- | --- |
| READ-heavy | 50, 100, 200 | Listes, filtre et relation |
| JOIN-filter | 60, 120 | Filtre par catégorie et article par ID |
| MIXED | 50, 100 | Lectures et écritures sur les deux entités |
| HEAVY-body | 30, 60 | Créations et mises à jour avec 5 Kio |

Renseigner `JMETER` et `INFLUX_TOKEN`. `python mesures/campagne.py nom --paliers-locaux` utilise un palier de 8 secondes après 3 secondes de montée en charge. L’option `--complet` conserve les durées du sujet, avec 60 secondes de montée puis 8 ou 10 minutes par palier. Le script de relance utilise le conteneur PostgreSQL de test nommé `mliaedu-etudes-postgres`.

## Résultats locaux

La vérification initiale utilise 10 threads et mesure 10 secondes. Le tableau ci-dessous indique le débit et le p95, calculés sur la partie mesurée de la campagne.

| Variante | Scénario | Requêtes/s | p95 (ms) | Erreurs (%) |
| --- | --- | --- | --- | --- |
| A | read-heavy | 315.3 | 55 | 0.0 |
| A | join-filter | 919.0 | 17 | 0.0 |
| A | mixed | 445.1 | 35 | 0.0 |
| A | heavy-body | 891.7 | 15 | 0.0 |
| C | read-heavy | 246.6 | 64 | 0.0 |
| C | join-filter | 945.0 | 17 | 0.0 |
| C | mixed | 388.0 | 41 | 0.0 |
| C | heavy-body | 913.2 | 14 | 0.0 |
| D | read-heavy | 190.1 | 85 | 0.0 |
| D | join-filter | 446.2 | 36 | 0.0 |
| D | mixed | 299.8 | 54 | 0.0 |
| D | heavy-body | 566.5 | 25 | 0.0 |

[Tableaux T0 à T7 des paliers locaux](mesures/resultats/bilan.md)

Les fichiers `synthese.csv` détaillent aussi p50, p99, erreurs et statuts par opération. Dans la validation à 10 threads, Jersey donne le meilleur débit sur READ-heavy et MIXED. Spring MVC mène sur JOIN-filter et HEAVY-body. Spring Data REST ajoute la représentation HAL et ses liens. La différence observée dépend aussi du chemin de requête et de la taille des réponses. Une campagne courte ne permet pas de conclure sur la stabilité à long terme.

![Rapport JMeter du scénario READ-heavy sous Jersey](captures/01-jmeter-read-heavy.png)

![Métriques JVM et échantillons JMeter dans Grafana](captures/02-grafana-benchmark.png)

Le dossier `observabilite/` contient la configuration Prometheus et le tableau Grafana JVM/JMeter. Le tableau suit le CPU du processus, le tas, le GC, les threads, les connexions Hikari et les échantillons JMeter. Les exports Prometheus sont des instantanés en fin d’essai. [CSV de la validation](mesures/resultats/validation-local/synthese.csv)
